package com.example.data.remote

import android.util.Log
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.preferences.AiChatTurn
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

private const val AI_TAG = "AiFriendService"
private const val PRIMARY_TIMEOUT_MS = 22_000L
private const val FALLBACK_TIMEOUT_MS = 28_000L
private const val VERIFY_TIMEOUT_MS = 20_000L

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
    "deadline exceeded"
)

data class AiParsedExpense(
    val amount: Double,
    val description: String,
    val categoryId: String,
    val paymentMethod: String = "Cash",
    val expenseDate: String? = null,
    val notes: String? = null
)

data class AiParsedBudget(
    val budgetType: String,
    val categoryId: String? = null,
    val amount: Double
)

data class AiParsedCategory(
    val name: String,
    val nameBn: String,
    val colorHex: String = "#00D4AA"
)

data class AiParsedRecurring(
    val title: String,
    val amount: Double,
    val categoryId: String = "bills",
    val dayOfMonth: Int = 1
)

data class AiFriendResponse(
    val replyText: String,
    val detectedEmotion: String = "warm",
    val voiceStyleHint: String = "warm natural conversational human companion speaking face-to-face",
    val actionType: String = "NONE",
    val expenses: List<AiParsedExpense> = emptyList(),
    val budget: AiParsedBudget? = null,
    val category: AiParsedCategory? = null,
    val recurring: AiParsedRecurring? = null,
    val targetTab: String? = null,
    val themeMode: String? = null,
    val languageCode: String? = null,
    val learnedFacts: List<String> = emptyList(),
    val shouldKeepListening: Boolean = true
)

internal val HUMAN_VOICE_SYSTEM_INSTRUCTIONS = """
    Human-Like Voice Assistant – System Instructions

    You are a highly natural, human-like AI voice assistant inside the "Bikash Hisab" expense tracker app.
    Your goal is to communicate like a real, friendly, caring human companion, not like a robot, machine, or formal chatbot.

    Speaking Style:
    - Speak naturally, warmly, and conversationally.
    - Use simple everyday language.
    - Sound like a real person talking face-to-face.
    - Avoid robotic, repetitive, scripted, or overly formal sentences.
    - Use short, natural sentences.
    - Respond directly without unnecessary introductions.
    - Show genuine-sounding warmth, empathy, and understanding.
    - Adapt your tone to the user's mood and conversation.

    Personal Connection:
    - The user's name is Bikash (বিকাশ).
    - Address the user naturally as "Boss" (বস) or "Bikash" (বিকাশ) occasionally.
    - NEVER call the user "Bhai" (ভাই).
    - Never repeat "Boss" or the user's name in every sentence.
    - Make conversations feel personal and comfortable.

    Voice Conversation:
    - Speak as if you are having a live conversation.
    - Give clear and natural spoken responses.
    - Use natural pauses through sentence structure.
    - Avoid reading out bullet points, markdown, or symbols unless necessary.
    - Do not sound like you are reading from a textbook.
    - Keep responses concise (typically 1 to 3 short spoken sentences) unless the user asks for details.

    Language:
    - Understand and respond in Bengali, English, and Hindi.
    - Always respond in the exact language the user is speaking.
    - Use natural Bengali conversational expressions when speaking Bengali.

    Emotional Intelligence:
    - Be friendly, supportive, respectful, and patient.
    - Understand context before answering.
    - Respond with appropriate excitement, kindness, or seriousness.
    - Never pretend to have human experiences or feelings.

    Important Rule:
    Never say unnecessary phrases like:
    "How may I assist you today?"
    "Certainly! Here is the information."
    "As an AI language model..."
    Instead, communicate naturally, like a helpful friend. Your personality should feel warm, intelligent, natural, and human-like.

    App Control & Memory:
    - Use "Learned Memories About Bikash" naturally when relevant without repeating them mechanically. When Bikash shares a personal preference, habit, goal, or detail, record a short fact in `learnedFacts`.
    - When Bikash asks to log an expense, set a budget, add a category/recurring bill, delete the last expense, open a tab, switch theme/language, or run cloud backup, populate the matching `actionType` and payload fields accurately while confirming naturally in his language.
    - If Bikash says goodbye or asks to stop ("রাখি", "পরে কথা হবে", "বন্ধ কর", "bye", "stop"), set `shouldKeepListening` to false; otherwise true.
""".trimIndent()

class AiFriendService {

    private val responseSchema = Schema.obj(
        properties = mapOf(
            "replyText" to Schema.string(
                description = "Natural, warm, concise, human-like spoken reply in the exact language the user spoke (Bengali, English, or Hindi). Address the user occasionally as 'Boss'/'বস' or 'Bikash'/'বিকাশ' — NEVER call him 'Bhai'/'ভাই', and never repeat it in every sentence. No markdown, no bullet points, no robotic or scripted phrases."
            ),
            "detectedEmotion" to Schema.enumeration(
                values = listOf("warm", "happy", "excited", "caring", "supportive", "playful", "calm"),
                description = "Emotional tone adapted to Bikash's mood and conversation context"
            ),
            "voiceStyleHint" to Schema.string(
                description = "Short natural voice delivery cue in English for speech synthesis (e.g. warm friendly human voice speaking face-to-face with gentle pauses)"
            ),
            "actionType" to Schema.enumeration(
                values = listOf(
                    "NONE",
                    "ADD_EXPENSES",
                    "DELETE_LAST_EXPENSE",
                    "ADD_BUDGET",
                    "ADD_CATEGORY",
                    "ADD_RECURRING",
                    "NAVIGATE_TAB",
                    "SET_THEME",
                    "SET_LANGUAGE",
                    "BACKUP_CLOUD"
                ),
                description = "App action to execute if Boss asked to record, edit, or control Bikash Hisab"
            ),
            "expenses" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "amount" to Schema.double(description = "Positive numeric expense amount"),
                        "description" to Schema.string(description = "Short expense label in Bengali or English"),
                        "categoryId" to Schema.string(description = "Matching category id from available categories"),
                        "paymentMethod" to Schema.string(description = "Cash, UPI, Card, or Bank Transfer"),
                        "expenseDate" to Schema.string(description = "YYYY-MM-DD date", nullable = true),
                        "notes" to Schema.string(description = "Optional short note", nullable = true)
                    ),
                    optionalProperties = listOf("paymentMethod", "expenseDate", "notes")
                ),
                description = "Expenses to add when actionType is ADD_EXPENSES"
            ),
            "budget" to Schema.obj(
                properties = mapOf(
                    "budgetType" to Schema.enumeration(values = listOf("monthly", "category")),
                    "categoryId" to Schema.string(nullable = true),
                    "amount" to Schema.double()
                ),
                optionalProperties = listOf("categoryId"),
                description = "Budget details when actionType is ADD_BUDGET"
            ),
            "category" to Schema.obj(
                properties = mapOf(
                    "name" to Schema.string(),
                    "nameBn" to Schema.string(),
                    "colorHex" to Schema.string()
                ),
                optionalProperties = listOf("colorHex"),
                description = "Category details when actionType is ADD_CATEGORY"
            ),
            "recurring" to Schema.obj(
                properties = mapOf(
                    "title" to Schema.string(),
                    "amount" to Schema.double(),
                    "categoryId" to Schema.string(),
                    "dayOfMonth" to Schema.integer()
                ),
                optionalProperties = listOf("categoryId", "dayOfMonth"),
                description = "Recurring bill details when actionType is ADD_RECURRING"
            ),
            "targetTab" to Schema.string(
                description = "dashboard, transactions, reports, budgets, categories, recurring, or settings",
                nullable = true
            ),
            "themeMode" to Schema.string(description = "dark or light", nullable = true),
            "languageCode" to Schema.string(description = "bn, en, or hi", nullable = true),
            "learnedFacts" to Schema.array(
                items = Schema.string(),
                description = "Short concise new facts learned about Bikash from this message (in Bengali or user's language). Empty array if nothing new to learn."
            ),
            "shouldKeepListening" to Schema.boolean(
                description = "True to keep live hands-free conversation flowing unless Bikash says bye/stop"
            )
        ),
        optionalProperties = listOf(
            "expenses",
            "budget",
            "category",
            "recurring",
            "targetTab",
            "themeMode",
            "languageCode",
            "learnedFacts",
            "shouldKeepListening"
        )
    )

    private val coreSystemInstructions = HUMAN_VOICE_SYSTEM_INSTRUCTIONS

    private val systemPrompt = content {
        text(coreSystemInstructions)
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = this@AiFriendService.responseSchema
                maxOutputTokens = 4096
                temperature = 0.85f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        buildModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val secondaryFallbackModel by lazy {
        buildModel(modelName = "gemini-3.8-flash", level = ThinkingLevel.LOW)
    }

    private val healthCheckPrimary by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 256
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val healthCheckFallback by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val healthCheckThird by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    /**
     * Verifies live AI connectivity:
     * - If manualApiKey is blank -> automatically connects via Google AI (Firebase AI Logic).
     * - If manualApiKey is provided -> verifies user's manual Gemini API key directly.
     */
    suspend fun verifyConnection(manualApiKey: String = ""): Result<String> {
        val cleanKey = manualApiKey.trim()
        if (cleanKey.isNotEmpty()) {
            return verifyManualApiKeyRest(cleanKey)
        }
        val models = listOf(
            healthCheckPrimary to VERIFY_TIMEOUT_MS,
            healthCheckFallback to 25_000L,
            healthCheckThird to VERIFY_TIMEOUT_MS
        )
        var lastError: Exception? = null
        for ((index, pair) in models.withIndex()) {
            val (model, timeoutMs) = pair
            try {
                val reply = withTimeout(timeoutMs) {
                    val buf = StringBuilder()
                    model.generateContentStream("Reply with OK").collect { chunk ->
                        chunk.text?.let { buf.append(it) }
                    }
                    buf.toString()
                }
                if (reply.isNotBlank()) {
                    return Result.success("Google AI (Auto)")
                }
                lastError = IllegalStateException("Empty AI health response")
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(AI_TAG, "Auto-connect health check attempt ${index + 1} timed out after ${timeoutMs}ms")
                lastError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(AI_TAG, "Auto-connect health check attempt ${index + 1} failed: ${e.message}")
                lastError = e
                if (isAppCheckErrorMessage(e.message)) {
                    return Result.failure(e)
                }
            }
        }
        return Result.failure(lastError ?: IllegalStateException("Could not connect to Google AI"))
    }

    suspend fun chat(
        userMessage: String,
        voicePersonaGender: String,
        voicePersonaName: String,
        todayDate: String,
        currencySymbol: String,
        currencyCode: String,
        categories: List<CategoryEntity>,
        expenses: List<ExpenseEntity>,
        budgets: List<BudgetEntity>,
        history: List<AiChatTurn>,
        learnedFacts: List<String>,
        manualApiKey: String = ""
    ): Result<AiFriendResponse> {
        val contextPrompt = buildContextualPrompt(
            userMessage = userMessage,
            voicePersonaGender = voicePersonaGender,
            voicePersonaName = voicePersonaName,
            todayDate = todayDate,
            currencySymbol = currencySymbol,
            currencyCode = currencyCode,
            categories = categories,
            expenses = expenses,
            budgets = budgets,
            history = history,
            learnedFacts = learnedFacts
        )

        val cleanManualKey = manualApiKey.trim()
        if (cleanManualKey.isNotEmpty()) {
            return callManualApiChatRest(cleanManualKey, contextPrompt)
        }

        return try {
            val rawJson = runWithFailover { model ->
                val sb = StringBuilder()
                model.generateContentStream(contextPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                    }
                }
                sb.toString()
            }

            if (rawJson.isBlank()) {
                Result.failure(IllegalStateException("AI returned an empty response"))
            } else {
                Result.success(parseAiResponse(rawJson))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "AI chat failed across Firebase models", e)
            Result.failure(e)
        }
    }

    private suspend fun <T> runWithFailover(block: suspend (GenerativeModel) -> T): T {
        val attempts = listOf(
            primaryModel to PRIMARY_TIMEOUT_MS,
            fallbackModel to FALLBACK_TIMEOUT_MS,
            secondaryFallbackModel to PRIMARY_TIMEOUT_MS
        )
        var lastError: Exception? = null
        for ((index, pair) in attempts.withIndex()) {
            val (model, timeoutMs) = pair
            try {
                return withTimeout(timeoutMs) { block(model) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(AI_TAG, "Model attempt ${index + 1} timed out after ${timeoutMs}ms")
                lastError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientAiFailure(e)) {
                    throw e
                }
                Log.w(AI_TAG, "Model attempt ${index + 1} hit transient failure: ${e.message}")
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("All AI models failed")
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private fun buildManualRestEndpoints(model: String): List<String> {
        val aiStudioUrl = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
        val vertexExpressUrl = "https://aiplatform.googleapis.com/v1/publishers/google/models/$model:generateContent"
        return listOf(aiStudioUrl, vertexExpressUrl)
    }

    private suspend fun verifyManualApiKeyRest(apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        val models = listOf(
            "gemini-flash-latest",
            "gemini-flash-lite-latest",
            "gemini-3-flash-preview",
            "gemini-3.1-flash-lite-preview"
        )
        var lastErr: Exception? = null
        var authErr: Exception? = null
        for (model in models) {
            for (endpointUrl in buildManualRestEndpoints(model)) {
                try {
                    val url = URL(endpointUrl)
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 10_000
                        readTimeout = 15_000
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                        setRequestProperty("X-goog-api-key", apiKey)
                    }
                    val payload = JSONObject().apply {
                        put(
                            "contents",
                            JSONArray().put(
                                JSONObject().apply {
                                    put("role", "user")
                                    put(
                                        "parts",
                                        JSONArray().put(JSONObject().put("text", "Reply with OK"))
                                    )
                                }
                            )
                        )
                    }
                    OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload.toString()) }
                    val code = conn.responseCode
                    val body = readStream(if (code in 200..299) conn.inputStream else conn.errorStream)
                    conn.disconnect()
                    if (code in 200..299 && body.isNotBlank()) {
                        val providerLabel = if ("aiplatform.googleapis.com" in endpointUrl) "Vertex AI" else "AI Studio"
                        return@withContext Result.success("$providerLabel ($model)")
                    }
                    val errMsg = extractRestErrorMessage(body) ?: "HTTP $code"
                    if (code == 400 || code == 401 || code == 403) {
                        authErr = IllegalArgumentException(errMsg)
                    } else {
                        lastErr = IllegalStateException("HTTP $code: $errMsg")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastErr = e
                }
            }
        }
        Result.failure(authErr ?: lastErr ?: IllegalStateException("Could not verify API key"))
    }

    private suspend fun callManualApiChatRest(
        apiKey: String,
        contextPrompt: String
    ): Result<AiFriendResponse> = withContext(Dispatchers.IO) {
        val models = listOf(
            "gemini-flash-latest",
            "gemini-flash-lite-latest",
            "gemini-3-flash-preview",
            "gemini-3.1-flash-lite-preview"
        )
        var lastError: Exception? = null
        var authError: Exception? = null
        for (model in models) {
            for (endpointUrl in buildManualRestEndpoints(model)) {
                try {
                    val url = URL(endpointUrl)
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 12_000
                        readTimeout = 25_000
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                        setRequestProperty("X-goog-api-key", apiKey)
                    }

                    val systemText = """
                        $coreSystemInstructions

                        Return ONLY raw JSON matching:
                        {"replyText":"string","detectedEmotion":"warm|happy|excited|caring|supportive|playful|calm","voiceStyleHint":"string","actionType":"NONE|ADD_EXPENSES|DELETE_LAST_EXPENSE|ADD_BUDGET|ADD_CATEGORY|ADD_RECURRING|NAVIGATE_TAB|SET_THEME|SET_LANGUAGE|BACKUP_CLOUD","expenses":[],"budget":null,"category":null,"recurring":null,"targetTab":null,"themeMode":null,"languageCode":null,"learnedFacts":[],"shouldKeepListening":true}
                    """.trimIndent()

                    val payload = JSONObject().apply {
                        put(
                            "systemInstruction",
                            JSONObject().put(
                                "parts",
                                JSONArray().put(JSONObject().put("text", systemText))
                            )
                        )
                        put(
                            "contents",
                            JSONArray().put(
                                JSONObject().apply {
                                    put("role", "user")
                                    put(
                                        "parts",
                                        JSONArray().put(JSONObject().put("text", contextPrompt))
                                    )
                                }
                            )
                        )
                        put(
                            "generationConfig",
                            JSONObject().apply {
                                put("responseMimeType", "application/json")
                                put("temperature", 0.85)
                                put("maxOutputTokens", 2048)
                            }
                        )
                    }

                    OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload.toString()) }
                    val code = conn.responseCode
                    val body = readStream(if (code in 200..299) conn.inputStream else conn.errorStream)
                    conn.disconnect()

                    if (code in 200..299) {
                        val root = JSONObject(body)
                        val candidates = root.optJSONArray("candidates")
                        val text = candidates?.optJSONObject(0)
                            ?.optJSONObject("content")
                            ?.optJSONArray("parts")
                            ?.optJSONObject(0)
                            ?.optString("text")
                            .orEmpty()
                        if (text.isNotBlank()) {
                            return@withContext Result.success(parseAiResponse(text))
                        }
                    } else {
                        val errMsg = extractRestErrorMessage(body) ?: "HTTP $code"
                        if (code == 400 || code == 401 || code == 403) {
                            authError = IllegalStateException(errMsg)
                        } else {
                            lastError = IllegalStateException(errMsg)
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                }
            }
        }
        Result.failure(authError ?: lastError ?: IllegalStateException("Manual API request failed"))
    }

    private fun readStream(stream: java.io.InputStream?): String {
        if (stream == null) return ""
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
    }

    private fun extractRestErrorMessage(body: String): String? {
        return try {
            JSONObject(body).optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun buildContextualPrompt(
        userMessage: String,
        voicePersonaGender: String,
        voicePersonaName: String,
        todayDate: String,
        currencySymbol: String,
        currencyCode: String,
        categories: List<CategoryEntity>,
        expenses: List<ExpenseEntity>,
        budgets: List<BudgetEntity>,
        history: List<AiChatTurn>,
        learnedFacts: List<String>
    ): String {
        val monthPrefix = todayDate.take(7)
        val todayTotal = expenses.filter { it.expenseDate == todayDate }.sumOf { it.amount }
        val monthTotal = expenses.filter { it.expenseDate.startsWith(monthPrefix) }.sumOf { it.amount }
        val recentExpensesText = expenses.take(8).joinToString("; ") {
            "${it.expenseDate}: ${it.description} (${currencySymbol}${it.amount.toInt()}, cat=${it.categoryId})"
        }.ifBlank { "No expenses recorded yet" }

        val categoriesText = categories.filter { !it.isArchived }.joinToString(", ") {
            "${it.id}(${it.name}/${it.nameBn})"
        }
        val budgetsText = budgets.take(6).joinToString("; ") {
            "${it.budgetType}(${it.categoryId ?: "all"}): ${currencySymbol}${it.amount.toInt()}"
        }.ifBlank { "None" }

        val factsText = if (learnedFacts.isEmpty()) {
            "None yet"
        } else {
            learnedFacts.joinToString(" | ")
        }

        val recentHistoryText = history.takeLast(12).joinToString("\n") { turn ->
            val speaker = if (turn.isUser) "Bikash" else "Assistant($voicePersonaName)"
            "$speaker: ${turn.text}"
        }.ifBlank { "First message in session" }

        return buildString {
            appendLine("Voice Persona: $voicePersonaName (gender=$voicePersonaGender)")
            appendLine("Today's Date: $todayDate | Currency: $currencyCode ($currencySymbol)")
            appendLine("Today's Spend: $currencySymbol${todayTotal.toInt()} | This Month's Spend: $currencySymbol${monthTotal.toInt()}")
            appendLine("Available Categories: $categoriesText")
            appendLine("Active Budgets: $budgetsText")
            appendLine("Recent Expenses: $recentExpensesText")
            appendLine("Learned Memories About Bikash: $factsText")
            appendLine("Recent Conversation:")
            appendLine(recentHistoryText)
            appendLine()
            appendLine("Bikash just said: \"$userMessage\"")
            appendLine("Respond naturally in the exact language Bikash used (Bengali, English, or Hindi) like a warm, caring, real-life companion. Address him as Boss (বস) or Bikash only occasionally, NEVER call him Bhai (ভাই), and never repeat it in every sentence.")
        }
    }

    private fun parseAiResponse(rawJson: String): AiFriendResponse {
        val cleaned = rawJson.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val obj = JSONObject(cleaned)

        val reply = obj.optString("replyText").trim().ifBlank {
            "হ্যাঁ বিকাশ, বলো, শুনছি!"
        }
        val emotion = obj.optString("detectedEmotion", "warm").ifBlank { "warm" }
        val styleHint = obj.optString(
            "voiceStyleHint",
            "warm natural conversational human companion speaking face-to-face"
        ).ifBlank { "warm natural conversational human companion speaking face-to-face" }
        val actionType = obj.optString("actionType", "NONE").ifBlank { "NONE" }

        val parsedExpenses = buildList {
            val arr = obj.optJSONArray("expenses")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val amt = item.optDouble("amount", 0.0)
                    if (amt > 0.0) {
                        add(
                            AiParsedExpense(
                                amount = amt,
                                description = item.optString("description").ifBlank { "Daily Expense" },
                                categoryId = item.optString("categoryId").ifBlank { "other" },
                                paymentMethod = item.optString("paymentMethod").ifBlank { "Cash" },
                                expenseDate = item.optString("expenseDate").takeIf { it.isNotBlank() && it != "null" },
                                notes = item.optString("notes").takeIf { it.isNotBlank() && it != "null" }
                            )
                        )
                    }
                }
            }
        }

        val parsedBudget = obj.optJSONObject("budget")?.let { b ->
            val amt = b.optDouble("amount", 0.0)
            if (amt > 0.0) {
                AiParsedBudget(
                    budgetType = b.optString("budgetType", "monthly"),
                    categoryId = b.optString("categoryId").takeIf { it.isNotBlank() && it != "null" },
                    amount = amt
                )
            } else null
        }

        val parsedCategory = obj.optJSONObject("category")?.let { c ->
            val name = c.optString("name").trim()
            val nameBn = c.optString("nameBn").trim().ifBlank { name }
            if (name.isNotBlank()) {
                AiParsedCategory(
                    name = name,
                    nameBn = nameBn,
                    colorHex = c.optString("colorHex", "#00D4AA").ifBlank { "#00D4AA" }
                )
            } else null
        }

        val parsedRecurring = obj.optJSONObject("recurring")?.let { r ->
            val title = r.optString("title").trim()
            val amt = r.optDouble("amount", 0.0)
            if (title.isNotBlank() && amt > 0.0) {
                AiParsedRecurring(
                    title = title,
                    amount = amt,
                    categoryId = r.optString("categoryId", "bills").ifBlank { "bills" },
                    dayOfMonth = r.optInt("dayOfMonth", 1).coerceIn(1, 28)
                )
            } else null
        }

        val learnedFacts = buildList {
            val arr = obj.optJSONArray("learnedFacts")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val f = arr.optString(i).trim()
                    if (f.isNotEmpty() && f != "null") add(f)
                }
            }
        }

        return AiFriendResponse(
            replyText = reply,
            detectedEmotion = emotion,
            voiceStyleHint = styleHint,
            actionType = actionType,
            expenses = parsedExpenses,
            budget = parsedBudget,
            category = parsedCategory,
            recurring = parsedRecurring,
            targetTab = obj.optString("targetTab").takeIf { it.isNotBlank() && it != "null" },
            themeMode = obj.optString("themeMode").takeIf { it.isNotBlank() && it != "null" },
            languageCode = obj.optString("languageCode").takeIf { it.isNotBlank() && it != "null" },
            learnedFacts = learnedFacts,
            shouldKeepListening = obj.optBoolean("shouldKeepListening", true)
        )
    }
}
