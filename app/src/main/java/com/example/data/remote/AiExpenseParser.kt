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
private const val FAST_PRIMARY_TIMEOUT_MS = 10_000L
private const val RECEIPT_PRIMARY_TIMEOUT_MS = 20_000L
private const val FALLBACK_TIMEOUT_MS = 20_000L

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

data class ParsedExpenseItem(
    val amount: Double,
    val description: String,
    val categoryId: String,
    val subcategory: String?,
    val paymentMethod: String,
    val dateOffsetDays: Int,
    val notes: String?
)

data class AiExpenseParseResult(
    val transcript: String,
    val items: List<ParsedExpenseItem>
)

class AiExpenseParser {

    private val parsedItemSchema = Schema.obj(
        properties = mapOf(
            "amount" to Schema.double(description = "Positive numeric expense amount; 0 if unclear"),
            "description" to Schema.string(description = "Short clean title of the expense"),
            "categoryId" to Schema.string(description = "Matching category id from the provided category list"),
            "subcategory" to Schema.string(description = "Optional matching subcategory", nullable = true),
            "paymentMethod" to Schema.enumeration(
                values = listOf(
                    "UPI (GPay/PhonePe...)",
                    "Cash",
                    "Debit Card",
                    "Credit Card",
                    "Bank Transfer",
                    "Other"
                ),
                description = "Best matching payment method; default Cash if unmentioned"
            ),
            "dateOffsetDays" to Schema.integer(description = "0 for today, -1 for yesterday, -2 for two days ago"),
            "notes" to Schema.string(description = "Optional extra context or merchant details", nullable = true)
        ),
        optionalProperties = listOf("subcategory", "notes")
    )

    private val expenseResponseSchema = Schema.obj(
        properties = mapOf(
            "transcript" to Schema.string(description = "Exact transcription of spoken audio or receipt summary"),
            "items" to Schema.array(
                items = parsedItemSchema,
                description = "One or more expenses mentioned by the user"
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel, maxTokens: Int) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = expenseResponseSchema
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val systemPromptContent by lazy {
        content {
            text(
                """
                You are a fast multilingual expense parser for Bikash Hisab (Bengali, English, Hindi, Banglish, Hinglish).
                Extract all expenses from user input or receipt into the JSON schema.
                Rules:
                - Put the spoken/input text cleanly in "transcript".
                - Keep "description" short and in Bengali if the user spoke Bengali (otherwise concise readable title).
                - Map each expense to the closest valid "categoryId" from the list; otherwise "cat_other".
                - Map bKash, Nagad, Rocket, GPay, PhonePe, Paytm, or UPI to "UPI (GPay/PhonePe...)".
                - Default paymentMethod to "Cash" if unmentioned, and dateOffsetDays to 0 unless yesterday (-1) etc.
                - Split multiple items with separate amounts into separate entries in "items".
                - Never invent an amount; set amount to 0.0 if none was stated.
                """.trimIndent()
            )
        }
    }

    private val fastModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL, maxTokens = 1024),
            systemInstruction = systemPromptContent
        )
    }

    private val accurateModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW, maxTokens = 2048),
            systemInstruction = systemPromptContent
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

    private suspend fun <T> runWithFallback(
        preferFast: Boolean,
        block: suspend (GenerativeModel) -> T
    ): T {
        val primary = if (preferFast) fastModel else accurateModel
        val secondary = if (preferFast) accurateModel else fastModel
        val primaryTimeout = if (preferFast) FAST_PRIMARY_TIMEOUT_MS else RECEIPT_PRIMARY_TIMEOUT_MS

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

    suspend fun parseFromAudio(
        audioBytes: ByteArray,
        categories: List<CategoryEntity>,
        currencyCode: String
    ): AiExpenseParseResult {
        val catContext = buildCategoryCatalogPrompt(categories, currencyCode)
        val prompt = content {
            inlineData(audioBytes, "audio/mp4")
            text("Listen and extract expenses.\n$catContext")
        }
        return executeStructuredParse(prompt, categories, preferFast = true)
    }

    suspend fun parseFromText(
        userText: String,
        categories: List<CategoryEntity>,
        currencyCode: String
    ): AiExpenseParseResult {
        val catContext = buildCategoryCatalogPrompt(categories, currencyCode)
        val prompt = content {
            text("Input: \"$userText\"\n$catContext")
        }
        return executeStructuredParse(prompt, categories, preferFast = true)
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
        return executeStructuredParse(prompt, categories, preferFast = false)
    }

    private suspend fun executeStructuredParse(
        prompt: Content,
        categories: List<CategoryEntity>,
        preferFast: Boolean
    ): AiExpenseParseResult {
        val rawJson = runWithFallback(preferFast = preferFast) { model ->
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
