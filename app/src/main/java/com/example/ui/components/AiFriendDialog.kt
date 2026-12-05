package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.preferences.AiChatTurn
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.TealSecondary
import com.example.ui.viewmodel.AiFriendUiState
import com.example.util.AiVoiceCatalog
import com.example.util.VoiceGender
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiFriendDialog(
    isOpen: Boolean,
    uiState: AiFriendUiState,
    isAiSpeaking: Boolean,
    isAiSynthesizing: Boolean,
    aiSpeechLevel: Float,
    aiVoiceError: String?,
    voiceFeedbackEnabled: Boolean,
    selectedVoiceId: String,
    isApiConnected: Boolean,
    onClose: () -> Unit,
    onSendMessage: (String) -> Unit,
    onListeningChanged: (Boolean) -> Unit,
    onLiveTranscriptChanged: (String) -> Unit,
    onStopVoice: () -> Unit,
    onReplayMessage: (text: String, emotion: String) -> Unit,
    onToggleVoiceFeedback: (Boolean) -> Unit,
    onSelectVoice: (String) -> Unit,
    onPreviewVoice: (String) -> Unit,
    onRemoveMemoryFact: (String) -> Unit,
    onClearMemory: () -> Unit,
    onDismissError: () -> Unit,
    onOpenManualAddExpense: () -> Unit
) {
    if (!isOpen) return

    val context = LocalContext.current
    val activeVoice = remember(selectedVoiceId) { AiVoiceCatalog.findById(selectedVoiceId) }
    var textInput by remember { mutableStateOf("") }
    var showVoicePicker by remember { mutableStateOf(false) }
    var showMemories by remember { mutableStateOf(false) }
    var micNotice by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    fun startSpeechCapture() {
        micNotice = null
        onStopVoice()
        val recognizer = speechRecognizer
        if (recognizer == null) {
            micNotice = "এই ফোনে স্পিচ রিকগনিশন পাওয়া যায়নি — নিচে টাইপ করে কথা বলুন বস।"
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1600L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1300L)
        }
        try {
            recognizer.cancel()
            onLiveTranscriptChanged("")
            onListeningChanged(true)
            recognizer.startListening(intent)
        } catch (e: Exception) {
            onListeningChanged(false)
            micNotice = "মাইক চালু করা যায়নি — আবার মাইকে চাপুন বস।"
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startSpeechCapture()
        } else {
            onListeningChanged(false)
            micNotice = "বাংলায় কথা বলার জন্য মাইক্রোফোন পারমিশন দিন বস।"
        }
    }

    fun requestMicAndListen() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startSpeechCapture()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                onListeningChanged(true)
            }

            override fun onBeginningOfSpeech() {
                onListeningChanged(true)
            }

            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() {
                onListeningChanged(false)
            }

            override fun onError(error: Int) {
                onListeningChanged(false)
                val partial = uiState.liveUserTranscript.trim()
                if (partial.isNotEmpty()) {
                    onLiveTranscriptChanged("")
                    onSendMessage(partial)
                    return
                }
                micNotice = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "বস, কোনো কথা শোনা যায়নি — মাইকে ট্যাপ করে আবার বলুন।"
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "নেটওয়ার্ক দুর্বল — টাইপ করেও কথা বলতে পারেন বস।"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "মাইক্রোফোন পারমিশন প্রয়োজন বস।"
                    else -> null
                }
            }

            override fun onResults(results: Bundle?) {
                onListeningChanged(false)
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                onLiveTranscriptChanged("")
                if (spoken.isNotEmpty()) {
                    onSendMessage(spoken)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    onLiveTranscriptChanged(partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        onDispose {
            try {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            } catch (_: Exception) {
            }
            onListeningChanged(false)
        }
    }

    // Ensure SpeechRecognizer releases the mic and audio focus whenever AI starts synthesizing or speaking
    LaunchedEffect(isAiSpeaking, isAiSynthesizing) {
        if (isAiSpeaking || isAiSynthesizing) {
            try {
                speechRecognizer?.cancel()
            } catch (_: Exception) {
            }
            onListeningChanged(false)
        }
    }

    // Auto-start live listening whenever dialog opens or AI finishes speaking and keeps conversation going
    LaunchedEffect(uiState.autoListenNonce) {
        if (uiState.autoListenNonce > 0 && !uiState.isThinking && !isAiSpeaking && !isAiSynthesizing) {
            delay(380L)
            if (!uiState.isThinking && !isAiSpeaking && !isAiSynthesizing) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    startSpeechCapture()
                }
            }
        }
    }

    // Smooth auto-scroll to newest live message or partial transcript
    LaunchedEffect(uiState.conversationHistory.size, uiState.liveUserTranscript, uiState.isThinking) {
        val total = uiState.conversationHistory.size +
            (if (uiState.liveUserTranscript.isNotBlank()) 1 else 0) +
            (if (uiState.isThinking) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "ai_live_orb")
    val orbPulse by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_scale"
    )
    val dynamicOrbScale = when {
        isAiSpeaking -> 1f + (aiSpeechLevel * 0.16f)
        uiState.isListening -> orbPulse
        uiState.isThinking || isAiSynthesizing -> orbPulse
        else -> 1f
    }

    val emotionLabelBn = when (uiState.currentEmotion) {
        "happy" -> "হাসিখুশি"
        "excited" -> "উচ্ছ্বসিত"
        "caring" -> "যত্নশীল"
        "supportive" -> "পাশে আছি"
        "playful" -> "মজার মেজাজ"
        "calm" -> "শান্ত"
        else -> "আন্তরিক"
    }

    val statusText = when {
        uiState.isListening -> "শুনছি বস... লাইভ কথা বলুন"
        uiState.isThinking -> "বস, ভাবছি..."
        isAiSynthesizing -> "কণ্ঠ তৈরি হচ্ছে..."
        isAiSpeaking -> "${activeVoice.displayNameBn} কথা বলছে..."
        else -> "লাইভ বাংলা AI · আমাকে বলুন বস"
    }

    Dialog(
        onDismissRequest = {
            try {
                speechRecognizer?.cancel()
            } catch (_: Exception) {
            }
            onClose()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .fillMaxHeight(0.84f)
                    .border(
                        width = 1.25.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                MintPrimary.copy(alpha = 0.7f),
                                TealSecondary.copy(alpha = 0.45f),
                                Color(0xFF38BDF8).copy(alpha = 0.5f)
                            )
                        ),
                        shape = RoundedCornerShape(26.dp)
                    )
                    .testTag("ai_friend_dialog"),
                shape = RoundedCornerShape(26.dp),
                color = Color(0xFF0A1222),
                shadowElevation = 24.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Top Live Header
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF102038),
                                        Color(0xFF0B1528)
                                    )
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                // Animated Human-Voice Live Orb
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .scale(dynamicOrbScale)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                colors = if (uiState.isListening) {
                                                    listOf(Color(0xFF38BDF8), MintPrimary, Color(0xFF064E3B))
                                                } else if (isAiSpeaking) {
                                                    listOf(MintPrimary, Color(0xFF2DD4BF), Color(0xFF0F766E))
                                                } else {
                                                    listOf(MintPrimary.copy(alpha = 0.85f), TealSecondary, Color(0xFF0B2938))
                                                }
                                            )
                                        )
                                        .border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isAiSpeaking || uiState.isListening) Icons.Default.GraphicEq else Icons.Default.AutoAwesome,
                                        contentDescription = "AI Live Orb",
                                        tint = Color(0xFF062322),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "বসের AI · ${activeVoice.displayNameBn}",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (isApiConnected) MintPrimary else Color(0xFFF59E0B))
                                        )
                                    }
                                    Text(
                                        text = statusText,
                                        fontSize = 11.sp,
                                        color = if (uiState.isListening) Color(0xFF38BDF8) else MintPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = { onToggleVoiceFeedback(!voiceFeedbackEnabled) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("ai_voice_mute_btn")
                                ) {
                                    Icon(
                                        imageVector = if (voiceFeedbackEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                        contentDescription = "Toggle AI Voice",
                                        tint = if (voiceFeedbackEnabled) MintPrimary else Color(0xFF94A3B8),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        try {
                                            speechRecognizer?.cancel()
                                        } catch (_: Exception) {
                                        }
                                        onClose()
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("ai_dialog_close_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close AI",
                                        tint = Color(0xFFCBD5E1),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Compact Quick Action Chips (Emotion + Voice Switch + Memories + Manual Expense)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MiniPill(
                                text = emotionLabelBn,
                                active = true,
                                onClick = {}
                            )
                            MiniPill(
                                text = "${activeVoice.gender.labelBn.take(5)} · ${activeVoice.displayNameBn}",
                                icon = Icons.Default.RecordVoiceOver,
                                active = showVoicePicker,
                                onClick = {
                                    showVoicePicker = !showVoicePicker
                                    if (showVoicePicker) showMemories = false
                                }
                            )
                            MiniPill(
                                text = "স্মৃতি (${uiState.learnedFacts.size})",
                                icon = Icons.Default.Psychology,
                                active = showMemories,
                                onClick = {
                                    showMemories = !showMemories
                                    if (showMemories) showVoicePicker = false
                                }
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            MiniPill(
                                text = "+ খরচ",
                                icon = Icons.Default.Add,
                                active = false,
                                onClick = {
                                    onClose()
                                    onOpenManualAddExpense()
                                }
                            )
                        }

                        // Inline Quick Multi-Voice Switcher (Male & Female)
                        AnimatedVisibility(visible = showVoicePicker) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF0E1A30))
                                    .border(1.dp, MintPrimary.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "পুরুষ ও মহিলা বাংলা কণ্ঠ বাছুন (বস)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MintPrimary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AiVoiceCatalog.voices.forEach { v ->
                                        val selected = v.id.equals(activeVoice.id, ignoreCase = true)
                                        val genderTag = if (v.gender == VoiceGender.FEMALE) "♀" else "♂"
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (selected) MintPrimary else Color(0xFF17253D))
                                                .clickable {
                                                    onSelectVoice(v.id)
                                                    onPreviewVoice(v.id)
                                                }
                                                .padding(horizontal = 9.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "$genderTag ${v.displayNameBn}",
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) Color(0xFF062322) else Color(0xFFE2E8F0)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Inline Learned Memory Viewer
                        AnimatedVisibility(visible = showMemories) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF0E1A30))
                                    .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "বস সম্পর্কে যা মনে রেখেছি",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF38BDF8)
                                    )
                                    if (uiState.learnedFacts.isNotEmpty() || uiState.conversationHistory.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onClearMemory() }
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteSweep,
                                                contentDescription = "Clear memory",
                                                tint = RoseExpense,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "সব মুছুন",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = RoseExpense
                                            )
                                        }
                                    }
                                }
                                if (uiState.learnedFacts.isEmpty()) {
                                    Text(
                                        text = "বস, আমার সাথে কথা বললেই আমি আপনার পছন্দ, অভ্যাস আর হিসাবের ধরন নিজে থেকেই শিখে মনে রাখব!",
                                        fontSize = 11.sp,
                                        color = Color(0xFF94A3B8)
                                    )
                                } else {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        uiState.learnedFacts.forEach { fact ->
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0xFF17253D))
                                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = fact,
                                                    fontSize = 11.sp,
                                                    color = Color(0xFFE2E8F0)
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove fact",
                                                    tint = Color(0xFF94A3B8),
                                                    modifier = Modifier
                                                        .size(13.dp)
                                                        .clickable { onRemoveMemoryFact(fact) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Error / Mic Notice Banner
                    val activeBanner = uiState.errorMessage ?: aiVoiceError ?: micNotice
                    if (!activeBanner.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(RoseExpense.copy(alpha = 0.14f))
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = activeBanner,
                                fontSize = 11.5.sp,
                                color = Color(0xFFFCA5A5),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    micNotice = null
                                    onDismissError()
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss error",
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    // Live Scrollable Conversation Transcript
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (uiState.conversationHistory.isEmpty() && uiState.liveUserTranscript.isBlank()) {
                            item {
                                WelcomeBossCard(
                                    voiceName = activeVoice.displayNameBn,
                                    onQuickPrompt = { prompt ->
                                        try {
                                            speechRecognizer?.cancel()
                                        } catch (_: Exception) {
                                        }
                                        onListeningChanged(false)
                                        onSendMessage(prompt)
                                    }
                                )
                            }
                        }

                        items(uiState.conversationHistory) { turn ->
                            LiveChatBubble(
                                turn = turn,
                                isAiSpeaking = isAiSpeaking,
                                onReplay = {
                                    try {
                                        speechRecognizer?.cancel()
                                    } catch (_: Exception) {
                                    }
                                    onListeningChanged(false)
                                    onReplayMessage(turn.text, turn.emotion)
                                },
                                onStopVoice = onStopVoice
                            )
                        }

                        // Real-time live transcript bubble as Boss is speaking
                        if (uiState.liveUserTranscript.isNotBlank()) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .widthIn(max = 280.dp)
                                            .clip(RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp))
                                            .background(Color(0xFF0EA5E9).copy(alpha = 0.24f))
                                            .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.6f), RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp))
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                    ) {
                                        Text(
                                            text = "লাইভ শুনছি...",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF38BDF8)
                                        )
                                        Text(
                                            text = uiState.liveUserTranscript,
                                            fontSize = 13.5.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.isThinking) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF132038))
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(15.dp),
                                        strokeWidth = 2.dp,
                                        color = MintPrimary
                                    )
                                    Text(
                                        text = "${activeVoice.displayNameBn} উত্তর ভাবছে বস...",
                                        fontSize = 12.sp,
                                        color = MintPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Live Mic + Text Input Dock
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0E182B))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Live Bengali Mic Button
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (uiState.isListening) RoseExpense
                                        else if (isAiSpeaking) Color(0xFFF59E0B)
                                        else MintPrimary
                                    )
                                    .clickable {
                                        when {
                                            uiState.isListening -> {
                                                try {
                                                    speechRecognizer?.stopListening()
                                                } catch (_: Exception) {
                                                }
                                                onListeningChanged(false)
                                            }
                                            isAiSpeaking -> {
                                                onStopVoice()
                                            }
                                            else -> {
                                                requestMicAndListen()
                                            }
                                        }
                                    }
                                    .testTag("ai_live_mic_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (uiState.isListening || isAiSpeaking) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = if (uiState.isListening) "Stop listening" else "Speak in Bengali",
                                    tint = if (uiState.isListening) Color.White else Color(0xFF062322),
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            OutlinedTextField(
                                value = textInput,
                                onValueChange = { textInput = it },
                                placeholder = {
                                    Text(
                                        text = "বস, বাংলায় লিখুন বা মাইকে বলুন...",
                                        fontSize = 12.5.sp,
                                        color = Color(0xFF64748B)
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        val msg = textInput.trim()
                                        if (msg.isNotEmpty()) {
                                            try {
                                                speechRecognizer?.cancel()
                                            } catch (_: Exception) {
                                            }
                                            onListeningChanged(false)
                                            textInput = ""
                                            onSendMessage(msg)
                                        }
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MintPrimary,
                                    unfocusedBorderColor = Color(0xFF1E293B),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    cursorColor = MintPrimary,
                                    focusedContainerColor = Color(0xFF09101E),
                                    unfocusedContainerColor = Color(0xFF09101E)
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_chat_text_input")
                            )

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (textInput.isNotBlank()) MintPrimary else Color(0xFF1E293B)
                                    )
                                    .clickable(enabled = textInput.isNotBlank() && !uiState.isThinking) {
                                        val msg = textInput.trim()
                                        if (msg.isNotEmpty()) {
                                            try {
                                                speechRecognizer?.cancel()
                                            } catch (_: Exception) {
                                            }
                                            onListeningChanged(false)
                                            textInput = ""
                                            onSendMessage(msg)
                                        }
                                    }
                                    .testTag("ai_chat_send_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send message",
                                    tint = if (textInput.isNotBlank()) Color(0xFF062322) else Color(0xFF64748B),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    active: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (active) MintPrimary.copy(alpha = 0.22f) else Color(0xFF152238))
            .border(
                1.dp,
                if (active) MintPrimary.copy(alpha = 0.55f) else Color(0xFF1E3252),
                RoundedCornerShape(9.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) MintPrimary else Color(0xFF94A3B8),
                modifier = Modifier.size(12.dp)
            )
        }
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) MintPrimary else Color(0xFFCBD5E1),
            maxLines = 1
        )
    }
}

@Composable
private fun WelcomeBossCard(
    voiceName: String,
    onQuickPrompt: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF111E34))
            .border(1.dp, MintPrimary.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "হ্যালো বস! আমি $voiceName বলছি।",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = "মাইকে ট্যাপ করে মনের কথা বলুন বা আজকের খরচ বলুন — আমি মানুষের মতো বাংলায় উত্তর দেব আর আপনার সব কথা মনে রাখব!",
            fontSize = 12.sp,
            color = Color(0xFF94A3B8),
            lineHeight = 17.sp
        )
        val quickPrompts = listOf(
            "আজ চা-নাস্তায় ৮০ টাকা খরচ হলো",
            "এই মাসে আমার মোট কত খরচ হয়েছে?",
            "মনটা আজ একটু ক্লান্ত বস, একটু গল্প করো"
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            quickPrompts.forEach { sample ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFF172742))
                        .clickable { onQuickPrompt(sample) }
                        .padding(horizontal = 11.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "“$sample”",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MintPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveChatBubble(
    turn: AiChatTurn,
    isAiSpeaking: Boolean,
    onReplay: () -> Unit,
    onStopVoice: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (turn.isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(
                    if (turn.isUser) RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
                    else RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
                )
                .background(
                    if (turn.isUser) MintPrimary
                    else Color(0xFF13223A)
                )
                .border(
                    width = if (turn.isUser) 0.dp else 1.dp,
                    color = if (turn.isUser) Color.Transparent else Color(0xFF1F3456),
                    shape = if (turn.isUser) RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
                    else RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
                )
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = turn.text,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                fontWeight = if (turn.isUser) FontWeight.SemiBold else FontWeight.Normal,
                color = if (turn.isUser) Color(0xFF062322) else Color(0xFFF1F5F9)
            )

            if (!turn.actionBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MintPrimary.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = turn.actionBadge,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MintPrimary
                    )
                }
            }

            if (!turn.isUser) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MintPrimary.copy(alpha = 0.14f))
                            .clickable {
                                if (isAiSpeaking) onStopVoice() else onReplay()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (isAiSpeaking) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = "Replay voice",
                            tint = MintPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isAiSpeaking) "থামান" else "শুনুন",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MintPrimary
                        )
                    }
                }
            }
        }
    }
}
