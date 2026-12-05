package com.example.data.remote

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.preferences.AiChatTurn
import com.example.util.AiVoiceCatalog
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.FunctionCallPart
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveAudioConversationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private const val LIVE_TAG = "GeminiLiveSession"
private const val GEMINI_LIVE_MODEL = "gemini-3.1-flash-live-preview"

enum class GeminiLiveStatus {
    IDLE,
    CONNECTING,
    CONNECTED,
    ERROR
}

data class GeminiLiveUiState(
    val status: GeminiLiveStatus = GeminiLiveStatus.IDLE,
    val isAiSpeakingLive: Boolean = false,
    val liveUserTranscript: String = "",
    val liveAiTranscript: String = "",
    val activeVoiceId: String = AiVoiceCatalog.voices.first().id,
    val activeVoiceNameBn: String = AiVoiceCatalog.voices.first().displayNameBn,
    val errorMessage: String? = null,
    val modelLabel: String = "Gemini Live API"
) {
    val isConnecting: Boolean get() = status == GeminiLiveStatus.CONNECTING
    val isConnected: Boolean get() = status == GeminiLiveStatus.CONNECTED
    val isActive: Boolean get() = status == GeminiLiveStatus.CONNECTING || status == GeminiLiveStatus.CONNECTED
}

data class GeminiLiveContextSnapshot(
    val voiceId: String,
    val todayDate: String,
    val currencySymbol: String,
    val currencyCode: String,
    val categories: List<CategoryEntity>,
    val expenses: List<ExpenseEntity>,
    val budgets: List<BudgetEntity>,
    val history: List<AiChatTurn>,
    val learnedFacts: List<String>
)

@OptIn(PublicPreviewAPI::class)
class GeminiLiveSessionManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sessionMutex = Mutex()
    private val transcriptLock = Any()

    private val _uiState = MutableStateFlow(GeminiLiveUiState())
    val uiState: StateFlow<GeminiLiveUiState> = _uiState.asStateFlow()

    private var activeSession: LiveSession? = null
    private var connectJob: Job? = null
    private var aiTurnFlushJob: Job? = null
    private var sessionMonitorJob: Job? = null

    private val userTranscriptBuffer = StringBuilder()
    private val aiTranscriptBuffer = StringBuilder()

    private var onUserTurnCompletedCallback: ((String) -> Unit)? = null
    private var onAiTurnCompletedCallback: ((String) -> Unit)? = null

    private val liveTools: List<Tool> by lazy {
        listOf(
            Tool.functionDeclarations(
                listOf(
                    FunctionDeclaration(
                        name = "add_expense",
                        description = "Record a new expense in Bikash Hisab whenever Bikash mentions spending money.",
                        parameters = mapOf(
                            "amount" to Schema.double(description = "Positive numeric expense amount"),
                            "description" to Schema.string(description = "Short natural description of the expense in Bengali or English"),
                            "categoryId" to Schema.string(description = "Matching category id from available categories, e.g. food, transport, shopping, bills, health, other"),
                            "paymentMethod" to Schema.string(description = "Cash, UPI, Card, or Bank Transfer"),
                            "expenseDate" to Schema.string(description = "YYYY-MM-DD date if mentioned, otherwise omit")
                        ),
                        optionalParameters = listOf("categoryId", "paymentMethod", "expenseDate")
                    ),
                    FunctionDeclaration(
                        name = "add_budget",
                        description = "Set a monthly or category budget in Bikash Hisab when Bikash asks to set a budget limit.",
                        parameters = mapOf(
                            "amount" to Schema.double(description = "Positive numeric budget amount"),
                            "budgetType" to Schema.enumeration(
                                values = listOf("monthly", "category"),
                                description = "monthly for overall budget or category for a specific category"
                            ),
                            "categoryId" to Schema.string(description = "Category id when budgetType is category")
                        ),
                        optionalParameters = listOf("budgetType", "categoryId")
                    ),
                    FunctionDeclaration(
                        name = "delete_last_expense",
                        description = "Delete the most recently recorded expense when Bikash asks to undo or delete the last entry.",
                        parameters = emptyMap(),
                        optionalParameters = emptyList()
                    ),
                    FunctionDeclaration(
                        name = "navigate_tab",
                        description = "Open a specific screen tab inside Bikash Hisab.",
                        parameters = mapOf(
                            "tab" to Schema.enumeration(
                                values = listOf("dashboard", "transactions", "reports", "budgets", "categories", "recurring", "settings"),
                                description = "Target app tab to open"
                            )
                        ),
                        optionalParameters = emptyList()
                    )
                )
            )
        )
    }

    @SuppressLint("MissingPermission")
    fun startLiveSession(
        snapshot: GeminiLiveContextSnapshot,
        onToolCall: (FunctionCallPart) -> FunctionResponsePart,
        onUserTurnCompleted: (String) -> Unit,
        onAiTurnCompleted: (String) -> Unit,
        onConnected: () -> Unit = {}
    ) {
        val voice = AiVoiceCatalog.findById(snapshot.voiceId)
        val hasMicPermission = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasMicPermission) {
            _uiState.value = GeminiLiveUiState(
                status = GeminiLiveStatus.ERROR,
                activeVoiceId = voice.id,
                activeVoiceNameBn = voice.displayNameBn,
                errorMessage = "Gemini Live কল চালু করতে মাইক্রোফোন পারমিশন দিন।"
            )
            return
        }

        connectJob?.cancel()
        connectJob = scope.launch {
            sessionMutex.withLock {
                stopInternalLocked(resetState = false)

                onUserTurnCompletedCallback = onUserTurnCompleted
                onAiTurnCompletedCallback = onAiTurnCompleted

                _uiState.value = GeminiLiveUiState(
                    status = GeminiLiveStatus.CONNECTING,
                    activeVoiceId = voice.id,
                    activeVoiceNameBn = voice.displayNameBn,
                    errorMessage = null
                )

                try {
                    val liveConfig = liveGenerationConfig {
                        responseModality = ResponseModality.AUDIO
                        speechConfig = SpeechConfig(voice = Voice(voice.id))
                        inputAudioTranscription = AudioTranscriptionConfig()
                        outputAudioTranscription = AudioTranscriptionConfig()
                        temperature = 0.85f
                    }

                    val systemInstructionContent = content {
                        text(buildLiveSystemPrompt(snapshot, voice.displayNameBn, voice.gender.key))
                    }

                    val liveModel = Firebase.ai.liveModel(
                        modelName = GEMINI_LIVE_MODEL,
                        generationConfig = liveConfig,
                        tools = liveTools,
                        systemInstruction = systemInstructionContent
                    )

                    val session = connectWithAppCheckRecovery(liveModel)
                    activeSession = session

                    val audioConfig = liveAudioConversationConfig {
                        enableInterruptions = true
                        functionCallHandler = { call ->
                            try {
                                onToolCall(call)
                            } catch (e: Exception) {
                                Log.e(LIVE_TAG, "Tool execution error for ${call.name}", e)
                                FunctionResponsePart(
                                    name = call.name,
                                    response = buildJsonObject {
                                        put("status", "error")
                                        put("message", e.localizedMessage ?: "Tool execution failed")
                                    },
                                    id = call.id
                                )
                            }
                        }
                        transcriptHandler = { inputTranscription, outputTranscription ->
                            handleTranscriptionUpdate(
                                inputText = inputTranscription?.text,
                                outputText = outputTranscription?.text
                            )
                        }
                        goAwayHandler = { goAway ->
                            Log.w(LIVE_TAG, "Gemini Live server requested goAway: $goAway")
                            scope.launch {
                                sessionMutex.withLock {
                                    flushPendingTranscripts()
                                    stopInternalLocked(resetState = false)
                                    _uiState.value = _uiState.value.copy(
                                        status = GeminiLiveStatus.IDLE,
                                        isAiSpeakingLive = false,
                                        liveUserTranscript = "",
                                        liveAiTranscript = "",
                                        errorMessage = "লাইভ সেশন সময় শেষ হয়েছে — আবার কল শুরু করতে ট্যাপ করুন।"
                                    )
                                }
                            }
                        }
                    }

                    session.startAudioConversation(audioConfig)

                    _uiState.value = GeminiLiveUiState(
                        status = GeminiLiveStatus.CONNECTED,
                        isAiSpeakingLive = false,
                        liveUserTranscript = "",
                        liveAiTranscript = "",
                        activeVoiceId = voice.id,
                        activeVoiceNameBn = voice.displayNameBn,
                        errorMessage = null
                    )
                    startSessionMonitor(session)
                    withContext(Dispatchers.Main) {
                        onConnected()
                    }
                } catch (e: CancellationException) {
                    stopInternalLocked(resetState = true)
                    throw e
                } catch (e: Exception) {
                    Log.e(LIVE_TAG, "Failed to start Gemini Live API session", e)
                    stopInternalLocked(resetState = false)
                    val friendly = mapLiveErrorToBengali(e)
                    _uiState.value = GeminiLiveUiState(
                        status = GeminiLiveStatus.ERROR,
                        activeVoiceId = voice.id,
                        activeVoiceNameBn = voice.displayNameBn,
                        errorMessage = friendly
                    )
                }
            }
        }
    }

    private suspend fun connectWithAppCheckRecovery(
        liveModel: com.google.firebase.ai.LiveGenerativeModel
    ): LiveSession {
        return try {
            liveModel.connect()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isAppCheckErrorMessage(e.message)) {
                Log.w(LIVE_TAG, "Gemini Live hit App Check error, refreshing token and retrying once")
                recoverAppCheckOnInvalidToken(appContext)
                fetchAppCheckToken(forceRefresh = true)
                liveModel.connect()
            } else {
                throw e
            }
        }
    }

    private fun startSessionMonitor(session: LiveSession) {
        sessionMonitorJob?.cancel()
        sessionMonitorJob = scope.launch {
            while (true) {
                delay(1_200L)
                if (activeSession !== session) break
                if (session.isClosed()) {
                    sessionMutex.withLock {
                        if (activeSession === session) {
                            flushPendingTranscripts()
                            stopInternalLocked(resetState = false)
                            _uiState.value = _uiState.value.copy(
                                status = GeminiLiveStatus.IDLE,
                                isAiSpeakingLive = false,
                                liveUserTranscript = "",
                                liveAiTranscript = ""
                            )
                        }
                    }
                    break
                }
            }
        }
    }

    private fun handleTranscriptionUpdate(inputText: String?, outputText: String?) {
        val cleanInput = inputText?.trim().orEmpty()
        val cleanOutput = outputText?.trim().orEmpty()

        var completedAiTurn: String? = null
        var completedUserTurn: String? = null
        var nextUserPreview: String? = null
        var nextAiPreview: String? = null

        synchronized(transcriptLock) {
            if (cleanInput.isNotEmpty()) {
                if (aiTranscriptBuffer.isNotEmpty()) {
                    completedAiTurn = aiTranscriptBuffer.toString().trim()
                    aiTranscriptBuffer.clear()
                }
                appendTranscriptChunk(userTranscriptBuffer, cleanInput)
                nextUserPreview = userTranscriptBuffer.toString().trim()
                nextAiPreview = ""
            }

            if (cleanOutput.isNotEmpty()) {
                if (userTranscriptBuffer.isNotEmpty()) {
                    completedUserTurn = userTranscriptBuffer.toString().trim()
                    userTranscriptBuffer.clear()
                }
                appendTranscriptChunk(aiTranscriptBuffer, cleanOutput)
                nextAiPreview = aiTranscriptBuffer.toString().trim()
                nextUserPreview = ""
            }
        }

        completedUserTurn?.takeIf { it.isNotBlank() }?.let { text ->
            scope.launch(Dispatchers.Main) {
                onUserTurnCompletedCallback?.invoke(text)
            }
        }
        completedAiTurn?.takeIf { it.isNotBlank() }?.let { text ->
            scope.launch(Dispatchers.Main) {
                onAiTurnCompletedCallback?.invoke(text)
            }
        }

        if (cleanInput.isNotEmpty()) {
            aiTurnFlushJob?.cancel()
            _uiState.value = _uiState.value.copy(
                isAiSpeakingLive = false,
                liveUserTranscript = nextUserPreview.orEmpty(),
                liveAiTranscript = ""
            )
        }

        if (cleanOutput.isNotEmpty()) {
            _uiState.value = _uiState.value.copy(
                isAiSpeakingLive = true,
                liveUserTranscript = "",
                liveAiTranscript = nextAiPreview.orEmpty()
            )
            scheduleAiSpeakingCompletion()
        }
    }

    private fun scheduleAiSpeakingCompletion() {
        aiTurnFlushJob?.cancel()
        aiTurnFlushJob = scope.launch {
            delay(1_800L)
            var finalizedAiText: String? = null
            synchronized(transcriptLock) {
                if (aiTranscriptBuffer.isNotEmpty()) {
                    finalizedAiText = aiTranscriptBuffer.toString().trim()
                    aiTranscriptBuffer.clear()
                }
            }
            _uiState.value = _uiState.value.copy(
                isAiSpeakingLive = false,
                liveAiTranscript = ""
            )
            finalizedAiText?.takeIf { it.isNotBlank() }?.let { text ->
                withContext(Dispatchers.Main) {
                    onAiTurnCompletedCallback?.invoke(text)
                }
            }
        }
    }

    private fun flushPendingTranscripts() {
        var pendingUser: String? = null
        var pendingAi: String? = null
        synchronized(transcriptLock) {
            if (userTranscriptBuffer.isNotEmpty()) {
                pendingUser = userTranscriptBuffer.toString().trim()
                userTranscriptBuffer.clear()
            }
            if (aiTranscriptBuffer.isNotEmpty()) {
                pendingAi = aiTranscriptBuffer.toString().trim()
                aiTranscriptBuffer.clear()
            }
        }
        pendingUser?.takeIf { it.isNotBlank() }?.let { text ->
            scope.launch(Dispatchers.Main) {
                onUserTurnCompletedCallback?.invoke(text)
            }
        }
        pendingAi?.takeIf { it.isNotBlank() }?.let { text ->
            scope.launch(Dispatchers.Main) {
                onAiTurnCompletedCallback?.invoke(text)
            }
        }
    }

    private fun appendTranscriptChunk(buffer: StringBuilder, chunk: String) {
        if (chunk.isBlank()) return
        if (buffer.isEmpty()) {
            buffer.append(chunk)
            return
        }
        val current = buffer.toString()
        if (chunk.startsWith(current)) {
            buffer.clear()
            buffer.append(chunk)
            return
        }
        val lastChar = buffer[buffer.length - 1]
        val firstChar = chunk[0]
        val needsSpace = !lastChar.isWhitespace() &&
            !firstChar.isWhitespace() &&
            firstChar !in setOf('.', ',', '!', '?', '।', ';', ':', '’', '\'')
        if (needsSpace) {
            buffer.append(' ')
        }
        buffer.append(chunk)
    }

    fun sendTextIntoLiveSession(text: String): Boolean {
        val session = activeSession ?: return false
        if (session.isClosed() || _uiState.value.status != GeminiLiveStatus.CONNECTED) return false
        val clean = text.trim()
        if (clean.isEmpty()) return false
        scope.launch {
            try {
                session.sendTextRealtime(clean)
            } catch (e: Exception) {
                Log.w(LIVE_TAG, "Failed to send realtime text to LiveSession: ${e.message}")
            }
        }
        return true
    }

    fun clearError() {
        if (_uiState.value.status == GeminiLiveStatus.ERROR) {
            _uiState.value = _uiState.value.copy(
                status = GeminiLiveStatus.IDLE,
                errorMessage = null
            )
        } else {
            _uiState.value = _uiState.value.copy(errorMessage = null)
        }
    }

    fun stop() {
        connectJob?.cancel()
        connectJob = null
        scope.launch {
            sessionMutex.withLock {
                flushPendingTranscripts()
                stopInternalLocked(resetState = true)
            }
        }
    }

    fun shutdown() {
        connectJob?.cancel()
        aiTurnFlushJob?.cancel()
        sessionMonitorJob?.cancel()
        val session = activeSession
        activeSession = null
        try {
            session?.stopAudioConversation()
        } catch (_: Exception) {
        }
        scope.launch {
            try {
                session?.close()
            } catch (_: Exception) {
            }
            scope.cancel()
        }
    }

    private suspend fun stopInternalLocked(resetState: Boolean) {
        aiTurnFlushJob?.cancel()
        aiTurnFlushJob = null
        sessionMonitorJob?.cancel()
        sessionMonitorJob = null

        val session = activeSession
        activeSession = null
        if (session != null) {
            try {
                session.stopAudioConversation()
            } catch (e: Exception) {
                Log.w(LIVE_TAG, "stopAudioConversation warning: ${e.message}")
            }
            try {
                session.close()
            } catch (e: Exception) {
                Log.w(LIVE_TAG, "LiveSession close warning: ${e.message}")
            }
        }

        synchronized(transcriptLock) {
            userTranscriptBuffer.clear()
            aiTranscriptBuffer.clear()
        }

        if (resetState) {
            val prev = _uiState.value
            _uiState.value = GeminiLiveUiState(
                status = GeminiLiveStatus.IDLE,
                isAiSpeakingLive = false,
                liveUserTranscript = "",
                liveAiTranscript = "",
                activeVoiceId = prev.activeVoiceId,
                activeVoiceNameBn = prev.activeVoiceNameBn,
                errorMessage = null
            )
        }
    }

    private fun buildLiveSystemPrompt(
        snapshot: GeminiLiveContextSnapshot,
        voiceNameBn: String,
        voiceGenderKey: String
    ): String {
        val monthPrefix = snapshot.todayDate.take(7)
        val todayTotal = snapshot.expenses.filter { it.expenseDate == snapshot.todayDate }.sumOf { it.amount }
        val monthTotal = snapshot.expenses.filter { it.expenseDate.startsWith(monthPrefix) }.sumOf { it.amount }
        val categoriesText = snapshot.categories
            .filter { !it.isArchived }
            .joinToString(", ") { "${it.id}(${it.name}/${it.nameBn})" }
        val budgetsText = snapshot.budgets.take(6).joinToString("; ") {
            "${it.budgetType}(${it.categoryId ?: "all"}): ${snapshot.currencySymbol}${it.amount.toInt()}"
        }.ifBlank { "None" }
        val recentExpensesText = snapshot.expenses.take(8).joinToString("; ") {
            "${it.expenseDate}: ${it.description} (${snapshot.currencySymbol}${it.amount.toInt()}, cat=${it.categoryId})"
        }.ifBlank { "No expenses recorded yet" }
        val factsText = snapshot.learnedFacts.joinToString(" | ").ifBlank { "None yet" }
        val recentHistoryText = snapshot.history.takeLast(6).joinToString("\n") { turn ->
            val speaker = if (turn.isUser) "Bikash" else "Assistant"
            "$speaker: ${turn.text}"
        }.ifBlank { "Starting a fresh live voice call" }

        return buildString {
            appendLine(HUMAN_VOICE_SYSTEM_INSTRUCTIONS)
            appendLine()
            appendLine("Live Voice Call Context:")
            appendLine("- You are currently on a real-time bidirectional live voice call with Bikash (address him naturally as \"Boss\" / \"বস\" or \"Bikash\" occasionally — NEVER call him \"Bhai\" / \"ভাই\") via Gemini Live API.")
            appendLine("- Voice Persona: $voiceNameBn (gender=$voiceGenderKey).")
            appendLine("- Today's Date: ${snapshot.todayDate} | Currency: ${snapshot.currencyCode} (${snapshot.currencySymbol}).")
            appendLine("- Today's Spend: ${snapshot.currencySymbol}${todayTotal.toInt()} | This Month's Spend: ${snapshot.currencySymbol}${monthTotal.toInt()}.")
            appendLine("- Available Categories: $categoriesText")
            appendLine("- Active Budgets: $budgetsText")
            appendLine("- Recent Expenses: $recentExpensesText")
            appendLine("- Learned Memories About Bikash: $factsText")
            appendLine("- Recent Conversation Summary:")
            appendLine(recentHistoryText)
            appendLine()
            appendLine("Live Call Tool Rules:")
            appendLine("- Whenever Bikash mentions an expense to log, immediately invoke `add_expense` with the right amount, description, and categoryId, then confirm warmly in his language.")
            appendLine("- Whenever Bikash asks to set a budget, invoke `add_budget`; to delete the last entry, invoke `delete_last_expense`; to open a tab, invoke `navigate_tab`.")
            appendLine("- Keep spoken replies crisp, human, warm, and conversational (1-3 short sentences) so the live call feels effortless.")
        }
    }

    private fun mapLiveErrorToBengali(e: Exception): String {
        val raw = e.localizedMessage.orEmpty()
        val lower = raw.lowercase()
        return when {
            "permission" in lower || "record_audio" in lower ->
                "Gemini Live কলের জন্য মাইক্রোফোন পারমিশন দিন।"
            isAppCheckErrorMessage(raw) ->
                "App Check ভেরিফিকেশন সম্পন্ন হয়নি — নেটওয়ার্ক চেক করে আবার চেষ্টা করুন।"
            "unable to resolve host" in lower || "network" in lower || "timeout" in lower ->
                "ইন্টারনেট সংযোগ দুর্বল — নেটওয়ার্ক চেক করে আবার লাইভ কল চেষ্টা করুন।"
            else ->
                "Gemini Live কানেক্ট করা যায়নি: ${raw.take(120).ifBlank { "আবার চেষ্টা করুন" }}"
        }
    }
}
