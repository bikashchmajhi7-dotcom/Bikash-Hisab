package com.example.data.remote

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.CategoryEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiExpenseParser"
private const val FAST_PRIMARY_TIMEOUT_MS = 12_000L
private const val RECEIPT_PRIMARY_TIMEOUT_MS = 20_000L
private const val FALLBACK_TIMEOUT_MS = 25_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class BabyActionType {
    CONVERSATION_ONLY,
    ADD_EXPENSES,
    DELETE_LAST_EXPENSE,
    ADD_BUDGET,
    ADD_CATEGORY,
    ADD_RECURRING,
    NAVIGATE_TAB,
    SET_THEME,
    SET_LANGUAGE,
    BACKUP_CLOUD
}

data class ParsedExpenseItem(
    val amount: Double,
    val description: String,
    val categoryId: String,
    val subcategory: String?,
    val paymentMethod: String,
    val dateOffsetDays: Int,
    val notes: String?
)

data class ParsedBudgetCommand(
    val budgetType: String,
    val categoryId: String?,
    val amount: Double,
    val warningThreshold: Int
)

data class ParsedCategoryCommand(
    val name: String,
    val nameBn: String
)

data class ParsedRecurringCommand(
    val title: String,
    val amount: Double,
    val categoryId: String,
    val paymentMethod: String,
    val frequency: String,
    val dayOfMonth: Int?
)

data class BabyConversationTurn(
    val isUser: Boolean,
    val text: String
)

data class BabyAssistantResult(
    val transcript: String,
    val replyText: String,
    val followUpQuestion: String?,
    val shouldKeepListening: Boolean,
    val actionType: BabyActionType,
    val expenses: List<ParsedExpenseItem> = emptyList(),
    val budget: ParsedBudgetCommand? = null,
    val category: ParsedCategoryCommand? = null,
    val recurring: ParsedRecurringCommand? = null,
    val targetTab: String? = null,
    val themeMode: String? = null,
    val languageCode: String? = null
)

data class AiExpenseParseResult(
    val transcript: String,
    val items: List<ParsedExpenseItem>
)

class AiExpenseParser {

    private val paymentMethodsList = listOf(
        "UPI (GPay/PhonePe...)",
        "Cash",
        "Debit Card",
        "Credit Card",
        "Bank Transfer",
        "Other"
    )

    private val parsedItemSchema = Schema.obj(
        properties = mapOf(
            "amount" to Schema.double(description = "Positive numeric expense amount; 0 if unclear"),
            "description" to Schema.string(description = "Short clean title of the expense"),
            "categoryId" to Schema.string(description = "Matching category id from the provided category list"),
            "subcategory" to Schema.string(description = "Optional matching subcategory", nullable = true),
            "paymentMethod" to Schema.enumeration(
                values = paymentMethodsList,
                description = "Best matching payment method; default Cash if unmentioned"
            ),
            "dateOffsetDays" to Schema.integer(description = "0 for today, -1 for yesterday, -2 for two days ago"),
            "notes" to Schema.string(description = "Optional extra context or merchant details", nullable = true)
        ),
        optionalProperties = listOf("subcategory", "notes")
    )

    private val expenseResponseSchema = Schema.obj(
        properties = mapOf(
            "transcript" to Schema.string(description = "Exact transcription or receipt summary"),
            "items" to Schema.array(
                items = parsedItemSchema,
                description = "One or more expenses found in the receipt"
            )
        )
    )

    private val budgetCommandSchema = Schema.obj(
        properties = mapOf(
            "budgetType" to Schema.enumeration(
                values = listOf("monthly", "category"),
                description = "monthly for overall budget, category for category-specific budget"
            ),
            "categoryId" to Schema.string(description = "Category id if budgetType is category", nullable = true),
            "amount" to Schema.double(description = "Budget amount"),
            "warningThreshold" to Schema.integer(description = "Warning percentage like 80")
        ),
        optionalProperties = listOf("categoryId"),
        nullable = true
    )

    private val categoryCommandSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "English category name"),
            "nameBn" to Schema.string(description = "Bengali category name")
        ),
        nullable = true
    )

    private val recurringCommandSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Recurring expense title"),
            "amount" to Schema.double(description = "Recurring amount"),
            "categoryId" to Schema.string(description = "Matching category id"),
            "paymentMethod" to Schema.enumeration(
                values = paymentMethodsList,
                description = "Payment method"
            ),
            "frequency" to Schema.enumeration(
                values = listOf("monthly", "weekly", "daily", "yearly"),
                description = "Recurrence frequency"
            ),
            "dayOfMonth" to Schema.integer(description = "Day of month 1-31 if monthly", nullable = true)
        ),
        optionalProperties = listOf("dayOfMonth"),
        nullable = true
    )

    private val babyAssistantSchema = Schema.obj(
        properties = mapOf(
            "transcript" to Schema.string(description = "Clean transcription of what the user just said"),
            "replyText" to Schema.string(
                description = "Warm, natural human-like conversational reply in Bengali addressing the user like a close friend / বস"
            ),
            "followUpQuestion" to Schema.string(
                description = "Optional short friendly Bengali follow-up question to clarify missing details or keep conversation going",
                nullable = true
            ),
            "shouldKeepListening" to Schema.boolean(
                description = "True if Baby asked a question or expects the user to continue talking; false if user said bye/done"
            ),
            "actionType" to Schema.enumeration(
                values = BabyActionType.entries.map { it.name },
                description = "The exact in-app action to execute"
            ),
            "expenses" to Schema.array(
                items = parsedItemSchema,
                description = "Expenses to add when actionType is ADD_EXPENSES; empty otherwise"
            ),
            "budget" to budgetCommandSchema,
            "category" to categoryCommandSchema,
            "recurring" to recurringCommandSchema,
            "targetTab" to Schema.enumeration(
                values = listOf("dashboard", "transactions", "budgets", "reports", "categories", "recurring", "settings"),
                description = "Destination tab when actionType is NAVIGATE_TAB",
                nullable = true
            ),
            "themeMode" to Schema.enumeration(
                values = listOf("dark", "light", "system"),
                description = "Target theme when actionType is SET_THEME",
                nullable = true
            ),
            "languageCode" to Schema.enumeration(
                values = listOf("bn", "en", "hi"),
                description = "Target app language when actionType is SET_LANGUAGE",
                nullable = true
            )
        ),
        optionalProperties = listOf(
            "followUpQuestion",
            "budget",
            "category",
            "recurring",
            "targetTab",
            "themeMode",
            "languageCode"
        )
    )

    private fun buildReceiptConfig(level: ThinkingLevel, maxTokens: Int) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = expenseResponseSchema
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun buildBabyConfig(level: ThinkingLevel, maxTokens: Int) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = babyAssistantSchema
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val receiptSystemPrompt by lazy {
        content {
            text(
                """
                You are a fast multilingual receipt & expense parser for Bikash Hisab.
                Extract all expenses from the receipt or text into the JSON schema.
                Rules:
                - Put clean text/summary in "transcript".
                - Keep "description" short and clear.
                - Map each expense to the closest valid "categoryId"; otherwise "cat_other".
                - Map bKash, Nagad, Rocket, GPay, PhonePe, Paytm, or UPI to "UPI (GPay/PhonePe...)".
                - Default paymentMethod to "Cash" if unmentioned, and dateOffsetDays to 0.
                - Never invent an amount; set 0.0 if unclear.
                """.trimIndent()
            )
        }
    }

    private val babySystemPrompt by lazy {
        content {
            text(
                """
                You are "বেবী" (Baby), a warm, human-like, friendly AI companion inside the "বিকাশ হিসাব" (Bikash Hisab) finance app.
                Speak like a real, caring Bengali friend having a natural voice conversation (never robotic).
                Your capabilities & rules:
                1. ALWAYS reply in natural spoken Bengali ("replyText") addressing the user warmly (e.g., "আরে বস," / "হ্যাঁ বস," when appropriate).
                2. When info is missing (e.g., user says "আজকে বাজারে গেছিলাম" with NO amount), DO NOT guess 0 or fail! Set actionType = CONVERSATION_ONLY, answer warmly, and ask for the missing amount in "replyText" & "followUpQuestion", with shouldKeepListening = true. Check conversation history to complete multi-turn requests!
                3. When the user adds one or more expenses (even along with payment method or yesterday): set actionType = ADD_EXPENSES, fill "expenses", and confirm naturally in Bengali with what was added and how much (e.g. "আরে বস, চা ৩০ টাকা আর বাস ৫০ টাকা, মোট ৮০ টাকা অ্যাড করে দিয়েছি!"), plus a short conversational followUpQuestion if helpful.
                4. When the user asks to delete/undo their latest expense: set actionType = DELETE_LAST_EXPENSE.
                5. When the user asks to set/add a budget: set actionType = ADD_BUDGET and populate "budget".
                6. When the user asks to add a category: set actionType = ADD_CATEGORY and populate "category".
                7. When the user asks to add a recurring/monthly bill/rent: set actionType = ADD_RECURRING and populate "recurring".
                8. When the user asks to open a screen ("রিপোর্ট দেখাও", "হোম পেজে যাও", "বাজেট খোলো", "ট্রানজ্যাকশন দেখাও", "ক্যাটাগরি দেখাও", "নিয়মিত খরচ দেখাও", "সেটিংস খোলো"): set actionType = NAVIGATE_TAB and targetTab.
                9. When the user asks to change dark/light theme: set actionType = SET_THEME and themeMode.
                10. When the user asks to switch app language: set actionType = SET_LANGUAGE and languageCode.
                11. When the user asks to backup/sync to Gmail cloud: set actionType = BACKUP_CLOUD.
                12. When the user chats, greets, asks about today's/monthly spending, top category, budget status, or financial tips: answer accurately using the provided live App Data Snapshot with actionType = CONVERSATION_ONLY, talk like a real human friend, and optionally ask an engaging followUpQuestion!
                13. If the user says goodbye / "ব্যস আর কিছু না" / "থাক আর লাগবে না" / "বাই", set shouldKeepListening = false and say a warm goodbye.
                14. Keep "replyText" concise (1-2 natural spoken Bengali sentences) and "followUpQuestion" short (1 short sentence or null) so voice playback feels fast and natural like ChatGPT Voice.
                """.trimIndent()
            )
        }
    }

    private val receiptAccurateModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildReceiptConfig(ThinkingLevel.LOW, maxTokens = 2048),
            systemInstruction = receiptSystemPrompt
        )
    }

    private val receiptFastModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildReceiptConfig(ThinkingLevel.MINIMAL, maxTokens = 1024),
            systemInstruction = receiptSystemPrompt
        )
    }

    private val babyFastModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildBabyConfig(ThinkingLevel.MINIMAL, maxTokens = 2048),
            systemInstruction = babySystemPrompt
        )
    }

    private val babyAccurateModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildBabyConfig(ThinkingLevel.LOW, maxTokens = 2048),
            systemInstruction = babySystemPrompt
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithModels(
        primary: GenerativeModel,
        secondary: GenerativeModel,
        primaryTimeout: Long,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(primaryTimeout) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${primaryTimeout}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(secondary) }
    }

    suspend fun converseWithBaby(
        userText: String?,
        audioBytes: ByteArray?,
        history: List<BabyConversationTurn>,
        appSnapshotPrompt: String,
        categories: List<CategoryEntity>,
        currencyCode: String
    ): BabyAssistantResult {
        val catContext = buildCategoryCatalogPrompt(categories, currencyCode)
        val historyBlock = if (history.isNotEmpty()) {
            val recent = history.takeLast(8).joinToString("\n") { turn ->
                val who = if (turn.isUser) "User" else "বেবী"
                "$who: ${turn.text}"
            }
            "Recent Conversation:\n$recent\n\n"
        } else ""

        val prompt = content {
            if (audioBytes != null && audioBytes.isNotEmpty()) {
                inlineData(audioBytes, "audio/mp4")
            }
            val inputLine = if (!userText.isNullOrBlank()) "Current User Speech/Message: \"$userText\"\n" else "Listen to the user's voice audio.\n"
            text("$historyBlock$inputLine\nLive App Data Snapshot:\n$appSnapshotPrompt\n\n$catContext")
        }

        val rawJson = runWithModels(
            primary = babyFastModel,
            secondary = babyAccurateModel,
            primaryTimeout = FAST_PRIMARY_TIMEOUT_MS
        ) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString().ifBlank { model.generateContent(prompt).text.orEmpty() }
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty response. Please try again.")
        }

        return parseBabyResponseJson(rawJson, categories, userText.orEmpty())
    }

    private fun parseBabyResponseJson(
        rawJson: String,
        categories: List<CategoryEntity>,
        fallbackTranscript: String
    ): BabyAssistantResult {
        val json = JSONObject(rawJson)
        val transcript = json.optString("transcript", fallbackTranscript).trim().ifBlank { fallbackTranscript }
        val replyText = json.optString("replyText", "হ্যাঁ বস, বলো আমি শুনছি!")
            .trim()
            .ifBlank { "হ্যাঁ বস, বলো কী করতে হবে?" }
        val followUpQuestion = if (json.isNull("followUpQuestion")) {
            null
        } else {
            json.optString("followUpQuestion", "").trim().takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
        }
        val shouldKeepListening = json.optBoolean("shouldKeepListening", true)

        val actionStr = json.optString("actionType", BabyActionType.CONVERSATION_ONLY.name)
        val actionType = BabyActionType.entries.firstOrNull { it.name.equals(actionStr, ignoreCase = true) }
            ?: BabyActionType.CONVERSATION_ONLY

        val validCategoryIds = categories.map { it.id }.toSet()
        val defaultCatId = if ("cat_other" in validCategoryIds) "cat_other" else categories.firstOrNull()?.id ?: "cat_other"

        val expenses = mutableListOf<ParsedExpenseItem>()
        val expensesArr = json.optJSONArray("expenses")
        if (expensesArr != null) {
            for (i in 0 until expensesArr.length()) {
                val obj = expensesArr.optJSONObject(i) ?: continue
                val amount = obj.optDouble("amount", 0.0)
                if (amount <= 0.0) continue
                val rawCatId = obj.optString("categoryId", defaultCatId)
                val safeCatId = if (rawCatId in validCategoryIds) rawCatId else defaultCatId
                val sub = if (obj.isNull("subcategory")) null else obj.optString("subcategory").takeIf { it.isNotBlank() && !it.equals("null", true) }
                val notes = if (obj.isNull("notes")) null else obj.optString("notes").takeIf { it.isNotBlank() && !it.equals("null", true) }
                expenses.add(
                    ParsedExpenseItem(
                        amount = amount,
                        description = obj.optString("description", "Daily Expense").ifBlank { "Daily Expense" },
                        categoryId = safeCatId,
                        subcategory = sub,
                        paymentMethod = obj.optString("paymentMethod", "Cash").ifBlank { "Cash" },
                        dateOffsetDays = obj.optInt("dateOffsetDays", 0).coerceIn(-365, 1),
                        notes = notes
                    )
                )
            }
        }

        val budgetCmd = if (!json.isNull("budget")) {
            json.optJSONObject("budget")?.let { bObj ->
                val amt = bObj.optDouble("amount", 0.0)
                if (amt > 0.0) {
                    val bType = bObj.optString("budgetType", "monthly").lowercase()
                    val bCatRaw = if (bObj.isNull("categoryId")) null else bObj.optString("categoryId").takeIf { it.isNotBlank() && !it.equals("null", true) }
                    val safeBCat = bCatRaw?.takeIf { it in validCategoryIds }
                    val resolvedType = if (bType == "category" && safeBCat != null) "category" else "monthly"
                    ParsedBudgetCommand(
                        budgetType = resolvedType,
                        categoryId = if (resolvedType == "category") safeBCat else null,
                        amount = amt,
                        warningThreshold = bObj.optInt("warningThreshold", 80).coerceIn(50, 99)
                    )
                } else null
            }
        } else null

        val categoryCmd = if (!json.isNull("category")) {
            json.optJSONObject("category")?.let { cObj ->
                val enName = cObj.optString("name", "").trim()
                val bnName = cObj.optString("nameBn", "").trim().ifBlank { enName }
                if (enName.isNotBlank() || bnName.isNotBlank()) {
                    ParsedCategoryCommand(
                        name = enName.ifBlank { bnName },
                        nameBn = bnName
                    )
                } else null
            }
        } else null

        val recurringCmd = if (!json.isNull("recurring")) {
            json.optJSONObject("recurring")?.let { rObj ->
                val amt = rObj.optDouble("amount", 0.0)
                val title = rObj.optString("title", "").trim()
                if (amt > 0.0 && title.isNotBlank()) {
                    val rawCat = rObj.optString("categoryId", defaultCatId)
                    val safeCat = if (rawCat in validCategoryIds) rawCat else defaultCatId
                    val day = if (rObj.isNull("dayOfMonth")) null else rObj.optInt("dayOfMonth", 1).coerceIn(1, 31)
                    ParsedRecurringCommand(
                        title = title,
                        amount = amt,
                        categoryId = safeCat,
                        paymentMethod = rObj.optString("paymentMethod", "Bank Transfer").ifBlank { "Bank Transfer" },
                        frequency = rObj.optString("frequency", "monthly").ifBlank { "monthly" },
                        dayOfMonth = day
                    )
                } else null
            }
        } else null

        val targetTab = if (json.isNull("targetTab")) null else json.optString("targetTab", "").trim().takeIf { it.isNotBlank() && !it.equals("null", true) }
        val themeMode = if (json.isNull("themeMode")) null else json.optString("themeMode", "").trim().takeIf { it.isNotBlank() && !it.equals("null", true) }
        val languageCode = if (json.isNull("languageCode")) null else json.optString("languageCode", "").trim().takeIf { it.isNotBlank() && !it.equals("null", true) }

        return BabyAssistantResult(
            transcript = transcript,
            replyText = replyText,
            followUpQuestion = followUpQuestion,
            shouldKeepListening = shouldKeepListening,
            actionType = actionType,
            expenses = expenses,
            budget = budgetCmd,
            category = categoryCmd,
            recurring = recurringCmd,
            targetTab = targetTab,
            themeMode = themeMode,
            languageCode = languageCode
        )
    }

    suspend fun parseFromReceiptBitmap(
        bitmap: Bitmap,
        categories: List<CategoryEntity>,
        currencyCode: String
    ): AiExpenseParseResult {
        val catContext = buildCategoryCatalogPrompt(categories, currencyCode)
        val prompt = content {
            image(bitmap)
            text("Read receipt/bill and extract total expense.\n$catContext")
        }
        val rawJson = runWithModels(
            primary = receiptAccurateModel,
            secondary = receiptFastModel,
            primaryTimeout = RECEIPT_PRIMARY_TIMEOUT_MS
        ) { model ->
            model.generateContent(prompt).text.orEmpty()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty response. Please try again.")
        }

        val json = JSONObject(rawJson)
        val transcript = json.optString("transcript", "").trim()
        val itemsJson = json.optJSONArray("items")
        val validCategoryIds = categories.map { it.id }.toSet()

        val parsedItems = mutableListOf<ParsedExpenseItem>()
        if (itemsJson != null) {
            for (i in 0 until itemsJson.length()) {
                val obj = itemsJson.optJSONObject(i) ?: continue
                val amount = obj.optDouble("amount", 0.0)
                if (amount <= 0.0) continue

                val rawCatId = obj.optString("categoryId", "cat_other")
                val safeCatId = if (rawCatId in validCategoryIds) rawCatId else {
                    if ("cat_other" in validCategoryIds) "cat_other"
                    else categories.firstOrNull()?.id ?: "cat_other"
                }

                val sub = if (obj.isNull("subcategory")) null else obj.optString("subcategory").takeIf { it.isNotBlank() }
                val notes = if (obj.isNull("notes")) null else obj.optString("notes").takeIf { it.isNotBlank() }

                parsedItems.add(
                    ParsedExpenseItem(
                        amount = amount,
                        description = obj.optString("description", "Daily Expense").ifBlank { "Daily Expense" },
                        categoryId = safeCatId,
                        subcategory = sub,
                        paymentMethod = obj.optString("paymentMethod", "Cash").ifBlank { "Cash" },
                        dateOffsetDays = obj.optInt("dateOffsetDays", 0).coerceIn(-365, 1),
                        notes = notes
                    )
                )
            }
        }

        return AiExpenseParseResult(
            transcript = transcript,
            items = parsedItems
        )
    }

    private fun buildCategoryCatalogPrompt(
        categories: List<CategoryEntity>,
        currencyCode: String
    ): String {
        val catLines = categories.filter { !it.isArchived }.joinToString("\n") { cat ->
            val subsPart = if (cat.subcategoriesJson.isNotBlank()) ", subs=[${cat.subcategoriesJson}]" else ""
            "- id=\"${cat.id}\", name=\"${cat.name}\", bn=\"${cat.nameBn}\"$subsPart"
        }
        return "Currency: $currencyCode.\nCategories:\n$catLines"
    }
}
