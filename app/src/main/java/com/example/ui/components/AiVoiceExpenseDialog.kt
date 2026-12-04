package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.remote.BabyConversationTurn
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.viewmodel.AiVoiceUiState
import com.example.util.AppFormatters
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private const val VOICE_TAG = "AiVoiceDialog"

@Composable
fun AiVoiceExpenseDialog(
    isOpen: Boolean,
    uiState: AiVoiceUiState,
    categories: List<CategoryEntity>,
    currencySymbol: String,
    language: String,
    conversationHistory: List<BabyConversationTurn> = emptyList(),
    autoListenTrigger: Int = 0,
    isBabySpeaking: Boolean = false,
    onStopSpeaking: () -> Unit = {},
    onClose: () -> Unit,
    onSubmitAudio: (ByteArray) -> Unit,
    onSubmitText: (String) -> Unit,
    onUndoExpense: (Long) -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onResetState: () -> Unit,
    onReplayVoice: (String) -> Unit = {}
) {
    if (!isOpen) return

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isBn = language == "bn"
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    var handsFreeAutoListen by remember { mutableStateOf(true) }

    val currentOnSubmitText by rememberUpdatedState(onSubmitText)
    val currentOnSubmitAudio by rememberUpdatedState(onSubmitAudio)

    val speechAvailable = remember(context) {
        try {
            SpeechRecognizer.isRecognitionAvailable(context)
        } catch (_: Exception) {
            false
        }
    }

    var useLegacyAudioFallback by remember(speechAvailable) { mutableStateOf(!speechAvailable) }
    var speechLangTag by remember { mutableStateOf("bn-BD") }
    var liveTranscript by remember { mutableStateOf("") }
    var speechRms by remember { mutableFloatStateOf(0f) }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var speechSubmitted by remember { mutableStateOf(false) }
    var pendingStopJob by remember { mutableStateOf<Job?>(null) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var isRecording by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var micErrorText by remember { mutableStateOf<String?>(null) }
    var typedInput by remember { mutableStateOf("") }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var audioFile by remember { mutableStateOf<File?>(null) }

    fun destroySpeechRecognizerOnly() {
        pendingStopJob?.cancel()
        pendingStopJob = null
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        speechRms = 0f
    }

    fun releaseRecorderOnly() {
        try {
            recorder?.apply {
                try {
                    stop()
                } catch (_: Exception) {
                }
                release()
            }
        } catch (_: Exception) {
        }
        recorder = null
        speechRms = 0f
    }

    fun releaseAllAudio() {
        destroySpeechRecognizerOnly()
        releaseRecorderOnly()
        isRecording = false
    }

    fun startLegacyRecorderInternal() {
        if (isRecording) return
        destroySpeechRecognizerOnly()
        micErrorText = null
        try {
            val outFile = File(context.cacheDir, "ai_voice_${System.currentTimeMillis()}.m4a")
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(16000)
                setAudioEncodingBitRate(64000)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            audioFile = outFile
            recorder = mediaRecorder
            elapsedSeconds = 0
            isRecording = true
        } catch (e: Exception) {
            Log.e(VOICE_TAG, "Unable to start MediaRecorder", e)
            releaseAllAudio()
            micErrorText = if (isBn) {
                "মাইক্রোফোন চালু করা যায়নি। নিচে লিখে পাঠান বা আবার চেষ্টা করুন।"
            } else {
                "Microphone unavailable on this device. You can type your expense below."
            }
        }
    }

    fun startLiveSpeechListening(langOverride: String = speechLangTag) {
        onStopSpeaking()
        if (!speechAvailable || useLegacyAudioFallback) {
            startLegacyRecorderInternal()
            return
        }
        destroySpeechRecognizerOnly()
        releaseRecorderOnly()
        micErrorText = null
        liveTranscript = ""
        speechSubmitted = false
        elapsedSeconds = 0

        try {
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isRecording = true
                }

                override fun onBeginningOfSpeech() {
                    isRecording = true
                }

                override fun onRmsChanged(rmsdB: Float) {
                    speechRms = ((rmsdB + 2f).coerceIn(0f, 12f) / 12f)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    speechRms = 0f
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                    if (!partial.isNullOrBlank()) {
                        liveTranscript = partial
                    }
                }

                override fun onResults(results: Bundle?) {
                    val recognized = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                        .ifBlank { liveTranscript.trim() }

                    if (recognized.isNotBlank()) {
                        liveTranscript = recognized
                    }
                    isRecording = false
                    destroySpeechRecognizerOnly()

                    if (recognized.isNotBlank() && !speechSubmitted) {
                        speechSubmitted = true
                        currentOnSubmitText(recognized)
                    } else if (!speechSubmitted) {
                        micErrorText = if (isBn) {
                            "কোনো কথা বোঝা যায়নি। আবার মাইকে চাপ দিয়ে বলুন বা নিচে টাইপ করুন।"
                        } else {
                            "No speech detected. Tap the mic to speak again or type below."
                        }
                    }
                }

                override fun onError(error: Int) {
                    if (speechSubmitted) {
                        isRecording = false
                        destroySpeechRecognizerOnly()
                        return
                    }
                    isRecording = false
                    val capturedSoFar = liveTranscript.trim()
                    destroySpeechRecognizerOnly()

                    if (capturedSoFar.isNotBlank() &&
                        (error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                            error == SpeechRecognizer.ERROR_NO_MATCH ||
                            error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY)
                    ) {
                        speechSubmitted = true
                        currentOnSubmitText(capturedSoFar)
                        return
                    }

                    when (error) {
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            hasMicPermission = false
                            micErrorText = if (isBn) {
                                "মাইক্রোফোন অনুমতি প্রয়োজন।"
                            } else {
                                "Microphone permission required."
                            }
                        }
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                            micErrorText = if (isBn) {
                                "কিছু শোনা যায়নি। আবার মাইকে চাপ দিয়ে বলুন বা নিচে টাইপ করুন।"
                            } else {
                                "Didn't catch any speech. Tap the mic to try again or type below."
                            }
                        }
                        else -> {
                            Log.w(VOICE_TAG, "Live SpeechRecognizer error=$error; switching to audio fallback")
                            useLegacyAudioFallback = true
                            startLegacyRecorderInternal()
                        }
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langOverride)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langOverride)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            }
            speechRecognizer = sr
            isRecording = true
            sr.startListening(intent)
        } catch (e: Exception) {
            Log.e(VOICE_TAG, "Unable to launch SpeechRecognizer; falling back to MediaRecorder", e)
            destroySpeechRecognizerOnly()
            useLegacyAudioFallback = true
            startLegacyRecorderInternal()
        }
    }

    fun startRecordingInternal() {
        if (!speechAvailable || useLegacyAudioFallback) {
            startLegacyRecorderInternal()
        } else {
            startLiveSpeechListening()
        }
    }

    fun stopLegacyAndProcessAudio() {
        val currentFile = audioFile
        val currentRecorder = recorder
        isRecording = false
        recorder = null
        speechRms = 0f
        try {
            currentRecorder?.apply {
                stop()
                release()
            }
        } catch (e: Exception) {
            Log.e(VOICE_TAG, "Error stopping MediaRecorder", e)
            try {
                currentRecorder?.release()
            } catch (_: Exception) {
            }
        }

        val bytes = try {
            if (currentFile != null && currentFile.exists() && currentFile.length() > 0L) {
                currentFile.readBytes()
            } else null
        } catch (_: Exception) {
            null
        } finally {
            try {
                currentFile?.delete()
            } catch (_: Exception) {
            }
            audioFile = null
        }

        if (bytes != null && bytes.isNotEmpty()) {
            currentOnSubmitAudio(bytes)
        } else {
            micErrorText = if (isBn) {
                "কোনো ভয়েস পাওয়া যায়নি। আবার মাইকে চাপ দিয়ে বলুন।"
            } else {
                "No audio captured. Tap the mic and speak clearly."
            }
        }
    }

    fun stopAndProcessVoice() {
        if (recorder != null || !speechAvailable || useLegacyAudioFallback) {
            stopLegacyAndProcessAudio()
            return
        }

        isRecording = false
        speechRms = 0f
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }

        pendingStopJob?.cancel()
        pendingStopJob = scope.launch {
            delay(400L)
            if (!speechSubmitted) {
                val captured = liveTranscript.trim()
                destroySpeechRecognizerOnly()
                if (captured.isNotBlank()) {
                    speechSubmitted = true
                    currentOnSubmitText(captured)
                } else {
                    micErrorText = if (isBn) {
                        "কোনো কথা বোঝা যায়নি। আবার মাইকে চাপ দিয়ে বলুন।"
                    } else {
                        "No speech captured. Tap the mic and speak clearly."
                    }
                }
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            startRecordingInternal()
        } else {
            micErrorText = if (isBn) {
                "ভয়েস রেকর্ড করতে মাইক্রোফোন অনুমতি দিন অথবা নিচে টাইপ করুন।"
            } else {
                "Microphone permission denied. Grant permission or type your expense below."
            }
        }
    }

    // Auto-start listening when the AI dialog opens and is idle
    LaunchedEffect(isOpen) {
        if (isOpen && uiState is AiVoiceUiState.Idle) {
            if (hasMicPermission) {
                startRecordingInternal()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    // Hands-free follow-up: when Baby finishes talking and asked a question or expects a reply, auto-open mic
    LaunchedEffect(autoListenTrigger) {
        if (autoListenTrigger > 0 && isOpen && handsFreeAutoListen && hasMicPermission && !isRecording) {
            delay(250L)
            if (isOpen && !isRecording && !isBabySpeaking) {
                onResetState()
                startRecordingInternal()
            }
        }
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(1000L)
            elapsedSeconds += 1
            if (elapsedSeconds >= 45) {
                stopAndProcessVoice()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            releaseAllAudio()
            try {
                audioFile?.delete()
            } catch (_: Exception) {
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "ai_mic_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val animatedRms by animateFloatAsState(
        targetValue = speechRms,
        animationSpec = tween(120),
        label = "rms_scale"
    )

    Dialog(
        onDismissRequest = {
            releaseAllAudio()
            onClose()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(24.dp))
                .testTag("ai_voice_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0C1322))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(MintPrimary, Color(0xFF06B6D4))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AI Assistant",
                                tint = Color(0xFF062322),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = if (isBn) "বেবী AI অ্যাসিস্ট্যান্ট" else "Baby AI Assistant",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = if (isBn) "মানুষের মতো কথা বলুন • যা বলবেন তাই করবে"
                                else "Talk naturally like a friend • Full app control",
                                fontSize = 11.5.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (handsFreeAutoListen) MintPrimary.copy(alpha = 0.16f) else Color(0xFF10192A))
                                .border(
                                    1.dp,
                                    if (handsFreeAutoListen) MintPrimary else Color(0xFF1E293B),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { handsFreeAutoListen = !handsFreeAutoListen }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                .testTag("ai_voice_handsfree_toggle")
                        ) {
                            Text(
                                text = if (handsFreeAutoListen) "অটো শুনুন ON" else "অটো OFF",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (handsFreeAutoListen) MintPrimary else Color(0xFF94A3B8)
                            )
                        }

                        IconButton(
                            onClick = {
                                releaseAllAudio()
                                onStopSpeaking()
                                onClose()
                            },
                            modifier = Modifier.testTag("ai_voice_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color(0xFF94A3B8)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                when (uiState) {
                    is AiVoiceUiState.Processing -> {
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF062522))
                                .border(2.dp, MintPrimary.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = MintPrimary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(42.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (isBn) "AI দ্রুত খরচ যোগ করছে..."
                            else "Adding expense with AI...",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MintPrimary,
                            textAlign = TextAlign.Center
                        )
                        val processingTranscript = uiState.transcript?.takeIf { it.isNotBlank() }
                            ?: liveTranscript.takeIf { it.isNotBlank() }
                        if (processingTranscript != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "\"$processingTranscript\"",
                                fontSize = 13.sp,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF10192A))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    is AiVoiceUiState.Success -> {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(if (isBabySpeaking) Color(0xFF082F49) else Color(0xFF064E3B))
                                .border(
                                    1.5.dp,
                                    if (isBabySpeaking) Color(0xFF06B6D4) else MintPrimary,
                                    CircleShape
                                )
                                .clickable {
                                    if (isBabySpeaking) {
                                        onStopSpeaking()
                                    } else if (!uiState.spokenConfirmation.isNullOrBlank()) {
                                        onReplayVoice(uiState.spokenConfirmation)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isBabySpeaking) Icons.AutoMirrored.Filled.VolumeUp else Icons.Default.CheckCircle,
                                contentDescription = if (isBabySpeaking) "Baby speaking" else "Done",
                                tint = if (isBabySpeaking) Color(0xFF38BDF8) else MintPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (!uiState.actionBadge.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MintPrimary.copy(alpha = 0.16f))
                                    .border(1.dp, MintPrimary.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = uiState.actionBadge,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MintPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        // Compact human-like chat conversation log
                        val displayTurns = conversationHistory.takeLast(4)
                        if (displayTurns.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF070D18))
                                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(16.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                displayTurns.forEach { turn ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = if (turn.isUser) Arrangement.End else Arrangement.Start
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth(0.88f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (turn.isUser) Color(0xFF162032) else Color(0xFF062522)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (turn.isUser) Color(0xFF283548) else MintPrimary.copy(alpha = 0.35f),
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .clickable(enabled = !turn.isUser) {
                                                    onReplayVoice(turn.text)
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            if (!turn.isUser) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = "Replay Baby voice",
                                                    tint = MintPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(
                                                text = if (turn.isUser) turn.text else "বেবী: ${turn.text}",
                                                fontSize = 12.5.sp,
                                                fontWeight = if (turn.isUser) FontWeight.Normal else FontWeight.Medium,
                                                color = if (turn.isUser) Color(0xFFCBD5E1) else Color(0xFFA7F3D0),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (!uiState.spokenConfirmation.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF062522))
                                    .border(1.dp, MintPrimary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                    .clickable { onReplayVoice(uiState.spokenConfirmation) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                                    .testTag("ai_voice_spoken_reply_card"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Replay voice",
                                    tint = MintPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = uiState.spokenConfirmation,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFA7F3D0),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (isBabySpeaking) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "বেবী কথা বলছে... বলার জন্য নিচে ট্যাপ করুন",
                                fontSize = 11.sp,
                                color = Color(0xFF38BDF8),
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        uiState.addedExpenses.forEach { exp ->
                            val catName = categoryMap[exp.categoryId]?.name ?: "Other"
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(14.dp)),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF10192A))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = exp.description,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$catName • ${exp.paymentMethod}",
                                            fontSize = 11.5.sp,
                                            color = Color(0xFF94A3B8),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = AppFormatters.formatAmount(exp.amount, currencySymbol, showDecimals = false),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Black,
                                            color = MintPrimary
                                        )
                                        IconButton(
                                            onClick = { onEditExpense(exp) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit",
                                                tint = Color(0xFF94A3B8),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onUndoExpense(exp.id) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Undo",
                                                tint = RoseExpense,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onResetState()
                                    if (hasMicPermission) {
                                        startRecordingInternal()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Mic, contentDescription = null, tint = MintPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isBn) "আবার বলুন" else "Speak More", color = MintPrimary, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onClose,
                                colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = Color(0xFF062322)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(if (isBn) "সম্পন্ন" else "Done", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    is AiVoiceUiState.Error -> {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(RoseExpense.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = "Error",
                                tint = RoseExpense,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = uiState.message,
                            fontSize = 13.sp,
                            color = RoseExpense,
                            textAlign = TextAlign.Center
                        )
                        if (!uiState.transcript.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "\"${uiState.transcript}\"",
                                fontSize = 12.sp,
                                color = Color(0xFF94A3B8),
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                onResetState()
                                if (hasMicPermission) {
                                    startRecordingInternal()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = Color(0xFF062322)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isBn) "আবার চেষ্টা করুন" else "Try Again", fontWeight = FontWeight.Bold)
                        }
                    }

                    is AiVoiceUiState.Idle -> {
                        // Speech Language Switcher (Bengali / English)
                        if (speechAvailable && !useLegacyAudioFallback) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf("bn-BD" to "বাংলা", "en-IN" to "English").forEach { (tag, label) ->
                                    val selected = speechLangTag == tag
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(if (selected) MintPrimary.copy(alpha = 0.2f) else Color(0xFF10192A))
                                            .border(
                                                1.dp,
                                                if (selected) MintPrimary else Color(0xFF1E293B),
                                                RoundedCornerShape(20.dp)
                                            )
                                            .clickable {
                                                if (speechLangTag != tag) {
                                                    speechLangTag = tag
                                                    if (isRecording && hasMicPermission) {
                                                        startLiveSpeechListening(langOverride = tag)
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) MintPrimary else Color(0xFF94A3B8)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        // Animated Mic Button (reacts live to voice volume)
                        val combinedScale = if (isRecording) {
                            pulseScale + animatedRms * 0.14f
                        } else {
                            1f
                        }
                        Box(
                            modifier = Modifier
                                .size(104.dp)
                                .scale(combinedScale)
                                .clip(CircleShape)
                                .background(
                                    if (isRecording) RoseExpense.copy(alpha = 0.18f)
                                    else MintPrimary.copy(alpha = 0.15f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .background(if (isRecording) RoseExpense else MintPrimary)
                                    .clickable {
                                        if (isRecording) {
                                            stopAndProcessVoice()
                                        } else if (hasMicPermission) {
                                            startRecordingInternal()
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                    .testTag("ai_voice_mic_orb"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = if (isRecording) "Stop and Add" else "Start Speaking",
                                    tint = if (isRecording) Color.White else Color(0xFF062322),
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val useBnVoice = speechLangTag == "bn-BD" || isBn
                        Text(
                            text = if (isRecording) {
                                val min = elapsedSeconds / 60
                                val sec = elapsedSeconds % 60
                                val timer = "%02d:%02d".format(min, sec)
                                if (useBnVoice) "শুনছি ($timer) — বলতে থাকুন"
                                else "Listening ($timer) — Speak now"
                            } else {
                                if (useBnVoice) "মাইকে বাংলায় বলুন: \"দুপুরের খাবার ১৫০ টাকা\""
                                else "Tap mic & say: \"Lunch 150 via UPI\""
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isRecording) Color.White else Color(0xFFCBD5E1),
                            textAlign = TextAlign.Center
                        )

                        // Live Spoken Text Display Box
                        if ((speechAvailable && !useLegacyAudioFallback) && (isRecording || liveTranscript.isNotBlank())) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF070D18))
                                    .border(
                                        1.dp,
                                        if (isRecording) MintPrimary.copy(alpha = 0.55f) else Color(0xFF1E293B),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("ai_voice_live_transcript")
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (isRecording) RoseExpense else MintPrimary)
                                        )
                                        Text(
                                            text = if (useBnVoice) "লাইভ কথা" else "LIVE SPEECH",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isRecording) MintPrimary else Color(0xFF94A3B8),
                                            letterSpacing = 0.6.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = liveTranscript.ifBlank {
                                            if (useBnVoice) "বলুন... আপনার কথা এখানে লাইভ দেখা যাবে"
                                            else "Start speaking... your words appear here live"
                                        },
                                        fontSize = 14.5.sp,
                                        fontWeight = if (liveTranscript.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (liveTranscript.isNotBlank()) Color.White else Color(0xFF64748B)
                                    )
                                }
                            }
                        }

                        if (micErrorText != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = micErrorText!!,
                                fontSize = 12.sp,
                                color = Color(0xFFF59E0B),
                                textAlign = TextAlign.Center
                            )
                        }

                        if (isRecording) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { stopAndProcessVoice() },
                                colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = Color(0xFF062322)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("ai_voice_stop_and_add_btn")
                            ) {
                                Text(
                                    text = if (isBn) "বলা শেষ • অটো অ্যাড করুন" else "Done Speaking • Auto Add",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Quick text-to-AI fallback so emulators/typing users can also use AI seamlessly
                if (uiState !is AiVoiceUiState.Processing) {
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Color(0xFF1E293B))
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (isBn) "অথবা লিখে AI দিয়ে যোগ করুন:" else "Or type naturally for AI:",
                        fontSize = 11.5.sp,
                        color = Color(0xFF94A3B8),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = typedInput,
                            onValueChange = { typedInput = it },
                            placeholder = {
                                Text(
                                    text = if (isBn) "যেমন: চা ৩০ টাকা ক্যাশ" else "e.g. Coffee 80 UPI, Petrol 500",
                                    fontSize = 12.5.sp,
                                    color = Color(0xFF64748B)
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedContainerColor = Color(0xFF070D18),
                                unfocusedContainerColor = Color(0xFF070D18),
                                focusedBorderColor = MintPrimary,
                                unfocusedBorderColor = Color(0xFF1E293B)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_voice_text_input")
                        )

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (typedInput.isNotBlank()) MintPrimary else Color(0xFF162032)
                                )
                                .clickable(enabled = typedInput.isNotBlank()) {
                                    releaseAllAudio()
                                    val text = typedInput.trim()
                                    typedInput = ""
                                    currentOnSubmitText(text)
                                }
                                .testTag("ai_voice_text_send_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send to AI",
                                tint = if (typedInput.isNotBlank()) Color(0xFF062322) else Color(0xFF64748B),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
