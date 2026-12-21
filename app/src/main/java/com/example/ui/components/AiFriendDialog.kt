package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.preferences.AiChatTurn
import com.example.data.remote.GeminiLiveUiState
import com.example.ui.theme.AppSilkEase
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.TealSecondary
import com.example.ui.theme.appExpandPanelEnter
import com.example.ui.theme.appExpandPanelExit
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassCard
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassInset
import com.example.ui.theme.liquidGlassPill
import com.example.ui.theme.liquidGlassTextFieldColors
import com.example.ui.viewmodel.AiFriendUiState
import com.example.util.AiVoiceCatalog
import com.example.util.VoiceGender
import kotlinx.coroutines.launch

private val AiDialogShape28 = RoundedCornerShape(28.dp)
private val AiInsetShape16 = RoundedCornerShape(16.dp)
private val AiChipShape11 = RoundedCornerShape(11.dp)
private val AiQuickPrompts = listOf(
    "আজ চা-নাস্তায় ৮০ টাকা খরচ হলো",
    "এই মাসে আমার মোট কত খরচ হয়েছে?",
    "আজ একটু ক্লান্ত লাগছে, একটু গল্প করি"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiFriendDialog(
    isOpen: Boolean,
    isMinimized: Boolean = false,
    isDarkMode: Boolean = true,
    uiState: AiFriendUiState,
    geminiLiveState: GeminiLiveUiState,
    isAiSpeaking: Boolean,
    isAiSynthesizing: Boolean,
    aiSpeechLevel: Float,
    aiVoiceError: String?,
    selectedVoiceId: String,
    aiLanguageMode: String = "bn_hi",
    onMinimize: () -> Unit = {},
    onClose: () -> Unit,
    onSendMessage: (String) -> Unit,
    onStartLiveCall: () -> Unit,
    onStartListeningNow: () -> Unit = onStartLiveCall,
    onStopLiveCall: () -> Unit,
    onListeningChanged: (Boolean) -> Unit,
    onLiveTranscriptChanged: (String) -> Unit,
    onMicLevelChanged: (Float) -> Unit = {},
    onStopVoice: () -> Unit,
    onReplayMessage: (text: String) -> Unit,
    onSelectVoice: (String) -> Unit,
    onSelectAiLanguage: (String) -> Unit = {},
    onPreviewVoice: (String) -> Unit,
    onRemoveMemoryFact: (String) -> Unit,
    onClearMemory: () -> Unit,
    onDismissError: () -> Unit,
    onOpenManualAddExpense: () -> Unit
) {
    if (!isOpen) return

    val context = LocalContext.current
    val activeVoice = remember(selectedVoiceId) { AiVoiceCatalog.findById(selectedVoiceId) }
    val surfaceBg = if (isDarkMode) Color(0xFF040507) else Color.White
    val headerTop = if (isDarkMode) Color(0xFF0B111A) else Color(0xFFF8FAFC)
    val headerBottom = if (isDarkMode) Color(0xFF05070A) else Color.White
    val panelBg = if (isDarkMode) Color(0xFF0D1016) else Color(0xFFF1F5F9)
    val chipBg = if (isDarkMode) Color(0xFF141820) else Color(0xFFE2E8F0)
    val dockBg = if (isDarkMode) Color(0xFF080A0E) else Color(0xFFF8FAFC)
    val inputBg = if (isDarkMode) Color(0xFF0D1016) else Color.White
    val borderCol = if (isDarkMode) Color(0xFF1C212B) else Color(0xFFE2E8F0)
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textBody = if (isDarkMode) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val textChip = if (isDarkMode) Color(0xFFE2E8F0) else Color(0xFF1E293B)
    val accentMint = if (isDarkMode) MintPrimary else Color(0xFF047857)
    val skyAccent = if (isDarkMode) Color(0xFF38BDF8) else Color(0xFF0284C7)

    var textInput by remember { mutableStateOf("") }
    var showVoicePicker by remember { mutableStateOf(false) }
    var showMemories by remember { mutableStateOf(false) }
    var micNotice by remember { mutableStateOf<String?>(null) }
    var pendingListenOnlyAfterPerm by remember { mutableStateOf(false) }
    var askedBluetoothOnce by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnStopLiveCall by rememberUpdatedState(onStopLiveCall)

    // Release microphone cleanly whenever app goes to background (e.g. incoming phone call / home button)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                latestOnStopLiveCall()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micGranted = results[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        if (micGranted) {
            micNotice = null
            if (pendingListenOnlyAfterPerm) {
                pendingListenOnlyAfterPerm = false
                onStartListeningNow()
            } else {
                onStartLiveCall()
            }
        } else {
            pendingListenOnlyAfterPerm = false
            onListeningChanged(false)
            micNotice = "অফলাইন মাইক চালু করার জন্য মাইক্রোফোন পারমিশন দিন বস।"
        }
    }

    fun requestMicAndRun(listenImmediatelyWithoutGreeting: Boolean) {
        micNotice = null
        val hasRecordAudio = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val missing = mutableListOf<String>()
        if (!hasRecordAudio) {
            missing += Manifest.permission.RECORD_AUDIO
        }
        // Only ask BLUETOOTH_CONNECT once; never block the microphone if RECORD_AUDIO is already granted
        if (!askedBluetoothOnce &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            askedBluetoothOnce = true
            missing += Manifest.permission.BLUETOOTH_CONNECT
        }
        if (missing.isEmpty() || (hasRecordAudio && missing.none { it == Manifest.permission.RECORD_AUDIO })) {
            if (listenImmediatelyWithoutGreeting) {
                onStartListeningNow()
            } else {
                onStartLiveCall()
            }
        } else {
            pendingListenOnlyAfterPerm = listenImmediatelyWithoutGreeting
            micPermissionLauncher.launch(missing.toTypedArray())
        }
    }

    // Auto-start 100% Offline AI voice session & speak greeting immediately on open
    LaunchedEffect(Unit) {
        if (!geminiLiveState.isActive) {
            requestMicAndRun(listenImmediatelyWithoutGreeting = false)
        }
    }

    val activeLiveUserText = geminiLiveState.liveUserTranscript.ifBlank { uiState.liveUserTranscript }
    val activeLiveAiText = geminiLiveState.liveAiTranscript

    // Smooth auto-scroll to newest live message or streaming transcript
    LaunchedEffect(
        uiState.conversationHistory.size,
        activeLiveUserText,
        activeLiveAiText,
        uiState.isThinking
    ) {
        val total = uiState.conversationHistory.size +
            (if (activeLiveUserText.isNotBlank()) 1 else 0) +
            (if (activeLiveAiText.isNotBlank()) 1 else 0) +
            (if (uiState.isThinking) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    val needsLiveOrbPulse = geminiLiveState.isAiSpeakingLive ||
        geminiLiveState.isEchoFilterActive ||
        geminiLiveState.isConnected ||
        geminiLiveState.isConnecting ||
        uiState.isListening ||
        uiState.isThinking ||
        isAiSynthesizing
    val orbPulseState = if (needsLiveOrbPulse) {
        val pulseTransition = rememberInfiniteTransition(label = "ai_live_orb")
        pulseTransition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.09f,
            animationSpec = infiniteRepeatable(
                animation = tween(820, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orb_scale"
        )
    } else null
    val liveMicLevelLatest by rememberUpdatedState(geminiLiveState.liveMicLevel)
    val aiSpeechLevelLatest by rememberUpdatedState(aiSpeechLevel)
    val orbModeIsMicLevel = geminiLiveState.isConnected && geminiLiveState.liveMicLevel > 0.04f
    val orbModeIsSpeakingBoost = geminiLiveState.isAiSpeakingLive || geminiLiveState.isEchoFilterActive
    val orbModeIsPulse = geminiLiveState.isConnected ||
        geminiLiveState.isConnecting ||
        uiState.isListening ||
        uiState.isThinking ||
        isAiSynthesizing
    val orbModeIsSpeechLevel = isAiSpeaking

    val emotionLabelBn = when (uiState.currentEmotion) {
        "happy" -> "হাসিখুশি"
        "excited" -> "উচ্ছ্বসিত"
        "caring" -> "যত্নশীল"
        "supportive" -> "পাশে আছি"
        "playful" -> "মজার মেজাজ"
        "calm" -> "শান্ত"
        else -> "আন্তরিক"
    }

    val isUserVoiceActive = (geminiLiveState.isConnected &&
        (geminiLiveState.isUserSpeakingVad || geminiLiveState.liveMicLevel > 0.045f)) ||
        uiState.isListening
    val isAiVoiceActive = (geminiLiveState.isConnected &&
        (geminiLiveState.isAiSpeakingLive || geminiLiveState.isEchoFilterActive)) ||
        isAiSpeaking ||
        isAiSynthesizing
    val isVoiceConnecting = geminiLiveState.isConnecting || uiState.isThinking
    val activeVoiceLevel = when {
        isAiVoiceActive -> maxOf(geminiLiveState.aiOutputLevel, aiSpeechLevel, 0.52f)
        isUserVoiceActive -> maxOf(geminiLiveState.liveMicLevel, 0.52f)
        isVoiceConnecting -> 0.32f
        else -> 0f
    }

    if (isMinimized) return

    Dialog(
        onDismissRequest = { onClose() },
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .fillMaxHeight(0.84f)
                    .graphicsLayer()
                    .liquidGlassDialog(
                        isDarkMode = isDarkMode,
                        shape = AiDialogShape28,
                        accentTint = MintPrimary
                    )
                    .testTag("ai_friend_dialog")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Top Live Header
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        if (isDarkMode) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.65f),
                                        Color.Transparent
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
                                // Animated Offline Voice Orb (tap to toggle local voice mic)
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .graphicsLayer {
                                            val pulse = orbPulseState?.value ?: 1f
                                            val s = when {
                                                orbModeIsMicLevel -> 1f + (liveMicLevelLatest * 0.18f)
                                                orbModeIsSpeakingBoost -> pulse * 1.04f
                                                orbModeIsPulse -> pulse
                                                orbModeIsSpeechLevel -> 1f + (aiSpeechLevelLatest * 0.16f)
                                                else -> 1f
                                            }
                                            scaleX = s
                                            scaleY = s
                                        }
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                colors = when {
                                                    geminiLiveState.isConnected && geminiLiveState.isAiSpeakingLive ->
                                                        listOf(MintPrimary, Color(0xFF2DD4BF), Color(0xFF0F766E))
                                                    geminiLiveState.isConnected ->
                                                        listOf(Color(0xFF38BDF8), MintPrimary, Color(0xFF065F46))
                                                    geminiLiveState.isConnecting ->
                                                        listOf(Color(0xFFFBBF24), Color(0xFFF59E0B), Color(0xFF78350F))
                                                    uiState.isListening ->
                                                        listOf(Color(0xFF38BDF8), MintPrimary, Color(0xFF064E3B))
                                                    isAiSpeaking ->
                                                        listOf(MintPrimary, Color(0xFF2DD4BF), Color(0xFF0F766E))
                                                    else ->
                                                        listOf(MintPrimary.copy(alpha = 0.85f), TealSecondary, Color(0xFF0B2938))
                                                }
                                            )
                                        )
                                        .border(
                                            width = if (geminiLiveState.isConnected) 2.dp else 1.5.dp,
                                            color = if (geminiLiveState.isConnected) {
                                                MintPrimary
                                            } else if (isDarkMode) {
                                                Color.White.copy(alpha = 0.45f)
                                            } else {
                                                Color(0xFF94A3B8)
                                            },
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            if (uiState.isListening || isAiSpeaking) {
                                                onStopLiveCall()
                                            } else {
                                                requestMicAndRun(listenImmediatelyWithoutGreeting = true)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (geminiLiveState.isConnecting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = Color(0xFF062322)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (geminiLiveState.isConnected || isAiSpeaking || uiState.isListening) {
                                                Icons.Default.GraphicEq
                                            } else {
                                                Icons.Default.AutoAwesome
                                            },
                                            contentDescription = "Offline Voice Orb",
                                            tint = Color(0xFF062322),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "AI সঙ্গী · ${activeVoice.displayNameBn}",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (geminiLiveState.isConnected) {
                                            Box(
                                                modifier = Modifier
                                                    .liquidGlassPill(
                                                        isDarkMode = isDarkMode,
                                                        shape = RoundedCornerShape(8.dp),
                                                        isSelected = true,
                                                        accentColor = MintPrimary
                                                    )
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "OFFLINE",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = accentMint
                                                )
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(accentMint)
                                            )
                                        }
                                    }
                                    IphoneVoiceWaveIndicator(
                                        isActive = isUserVoiceActive || isAiVoiceActive || isVoiceConnecting,
                                        level = activeVoiceLevel,
                                        waveColor = when {
                                            isAiVoiceActive -> accentMint
                                            isUserVoiceActive -> skyAccent
                                            isVoiceConnecting -> Color(0xFFD97706)
                                            else -> textSecondary.copy(alpha = 0.45f)
                                        },
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .liquidGlassPill(isDarkMode, CircleShape)
                                        .clickable(onClick = onMinimize)
                                        .testTag("ai_dialog_minimize_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloseFullscreen,
                                        contentDescription = "Minimize AI",
                                        tint = skyAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .liquidGlassPill(isDarkMode, CircleShape)
                                        .clickable { onClose() }
                                        .testTag("ai_dialog_close_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close AI",
                                        tint = textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Compact Quick Action Chips (Voice + Language (বাংলা/हिंदी) + Memories + Manual Expense)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MiniPill(
                                text = emotionLabelBn,
                                active = true,
                                isDarkMode = isDarkMode,
                                onClick = {}
                            )
                            val aiLangLabel = when (aiLanguageMode) {
                                "bn" -> "বাংলা"
                                "hi" -> "हिंदी"
                                else -> "বাংলা · हिंदी"
                            }
                            MiniPill(
                                text = aiLangLabel,
                                icon = Icons.Default.Translate,
                                active = true,
                                isDarkMode = isDarkMode,
                                onClick = {
                                    val next = when (aiLanguageMode) {
                                        "bn_hi" -> "bn"
                                        "bn" -> "hi"
                                        else -> "bn_hi"
                                    }
                                    onSelectAiLanguage(next)
                                }
                            )
                            MiniPill(
                                text = "${activeVoice.gender.labelBn.take(5)} · ${activeVoice.displayNameBn}",
                                icon = Icons.Default.RecordVoiceOver,
                                active = showVoicePicker,
                                isDarkMode = isDarkMode,
                                onClick = {
                                    showVoicePicker = !showVoicePicker
                                    if (showVoicePicker) showMemories = false
                                }
                            )
                            MiniPill(
                                text = "স্মৃতি (${uiState.learnedFacts.size})",
                                icon = Icons.Default.Psychology,
                                active = showMemories,
                                isDarkMode = isDarkMode,
                                onClick = {
                                    showMemories = !showMemories
                                    if (showMemories) showVoicePicker = false
                                }
                            )
                            MiniPill(
                                text = "+ খরচ",
                                icon = Icons.Default.Add,
                                active = false,
                                isDarkMode = isDarkMode,
                                onClick = {
                                    onClose()
                                    onOpenManualAddExpense()
                                }
                            )
                        }

                        // Inline Quick Multi-Voice Switcher (Male & Female)
                        AnimatedVisibility(
                            visible = showVoicePicker,
                            enter = appExpandPanelEnter(),
                            exit = appExpandPanelExit(),
                            modifier = Modifier.graphicsLayer()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlassInset(isDarkMode, AiInsetShape16, accentTint = MintPrimary)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "মানুষের মতো HD বাংলা কণ্ঠ (${AiVoiceCatalog.voices.size}টি) বাছুন",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentMint
                                )
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 148.dp)
                                        .verticalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AiVoiceCatalog.voices.forEach { v ->
                                        val selected = v.id.equals(activeVoice.id, ignoreCase = true)
                                        val genderTag = if (v.gender == VoiceGender.FEMALE) "♀" else "♂"
                                        val starTag = if (v.isFeaturedHuman) "★ " else ""
                                        Box(
                                            modifier = Modifier
                                                .liquidGlassPill(
                                                    isDarkMode = isDarkMode,
                                                    shape = AiChipShape11,
                                                    isSelected = selected,
                                                    accentColor = MintPrimary
                                                )
                                                .clickable {
                                                    onSelectVoice(v.id)
                                                    onPreviewVoice(v.id)
                                                }
                                                .padding(horizontal = 9.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "$starTag$genderTag ${v.displayNameBn}",
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) accentMint else textChip
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Inline Learned Memory Viewer
                        AnimatedVisibility(
                            visible = showMemories,
                            enter = appExpandPanelEnter(),
                            exit = appExpandPanelExit(),
                            modifier = Modifier.graphicsLayer()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlassInset(isDarkMode, AiInsetShape16, accentTint = skyAccent)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "বিকাশ সম্পর্কে যা মনে রেখেছি",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = skyAccent
                                    )
                                    if (uiState.learnedFacts.isNotEmpty() || uiState.conversationHistory.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .liquidGlassPill(isDarkMode, RoundedCornerShape(9.dp), isSelected = true, accentColor = RoseExpense)
                                                .clickable { onClearMemory() }
                                                .padding(horizontal = 7.dp, vertical = 3.dp),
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
                                        text = "কথা বলতে বলতেই আমি তোমার পছন্দ, অভ্যাস আর হিসাবের ধরন নিজে থেকেই মনে রাখব।",
                                        fontSize = 11.sp,
                                        color = textSecondary
                                    )
                                } else {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        uiState.learnedFacts.forEach { fact ->
                                            Row(
                                                modifier = Modifier
                                                    .liquidGlassPill(isDarkMode, RoundedCornerShape(10.dp))
                                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = fact,
                                                    fontSize = 11.sp,
                                                    color = textChip
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove fact",
                                                    tint = textSecondary,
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
                    val activeBanner = geminiLiveState.errorMessage
                        ?: uiState.errorMessage
                        ?: aiVoiceError
                        ?: micNotice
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
                                color = if (isDarkMode) Color(0xFFFCA5A5) else Color(0xFFBE123C),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    micNotice = null
                                    onDismissError()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss error",
                                    tint = if (isDarkMode) Color(0xFFFCA5A5) else Color(0xFFBE123C),
                                    modifier = Modifier.size(16.dp)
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
                        if (uiState.conversationHistory.isEmpty() && activeLiveUserText.isBlank() && activeLiveAiText.isBlank()) {
                            item(key = "welcome_card", contentType = "ai_welcome") {
                                WelcomeBossCard(
                                    voiceName = activeVoice.displayNameBn,
                                    isDarkMode = isDarkMode,
                                    onQuickPrompt = { prompt ->
                                        onSendMessage(prompt)
                                    }
                                )
                            }
                        }

                        itemsIndexed(
                            items = uiState.conversationHistory,
                            key = { idx, turn -> "${idx}_${turn.timestampMillis}_${turn.isUser}" },
                            contentType = { _, turn -> if (turn.isUser) "user_turn" else "ai_turn" }
                        ) { _, turn ->
                            LiveChatBubble(
                                turn = turn,
                                isAiSpeaking = isAiSpeaking,
                                isDarkMode = isDarkMode,
                                onReplay = {
                                    onReplayMessage(turn.text)
                                },
                                onStopVoice = onStopVoice
                            )
                        }

                        // Real-time live user transcript bubble (on-device SpeechRecognizer)
                        if (activeLiveUserText.isNotBlank()) {
                            item(key = "live_user_bubble", contentType = "live_user") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .widthIn(max = 285.dp)
                                            .liquidGlassCard(
                                                isDarkMode = isDarkMode,
                                                shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
                                                accentTint = skyAccent,
                                                highlighted = true,
                                                elevation = 4.dp
                                            )
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                    ) {
                                        Text(
                                            text = "আপনি · অফলাইন শুনছি...",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = skyAccent
                                        )
                                        Text(
                                            text = activeLiveUserText,
                                            fontSize = 13.5.sp,
                                            color = textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        // Real-time live AI output transcript bubble
                        if (activeLiveAiText.isNotBlank()) {
                            item(key = "live_ai_bubble", contentType = "live_ai") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Start
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .widthIn(max = 300.dp)
                                            .liquidGlassCard(
                                                isDarkMode = isDarkMode,
                                                shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp),
                                                accentTint = MintPrimary,
                                                highlighted = true,
                                                elevation = 4.dp
                                            )
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                    ) {
                                        Text(
                                            text = "${activeVoice.displayNameBn} · অফলাইন",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentMint
                                        )
                                        Text(
                                            text = activeLiveAiText,
                                            fontSize = 13.5.sp,
                                            lineHeight = 19.sp,
                                            color = textBody
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.isThinking) {
                            item(key = "ai_thinking_row", contentType = "ai_thinking") {
                                Row(
                                    modifier = Modifier
                                        .liquidGlassPill(isDarkMode, RoundedCornerShape(14.dp), isSelected = true, accentColor = MintPrimary)
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(15.dp),
                                        strokeWidth = 2.dp,
                                        color = accentMint
                                    )
                                    Text(
                                        text = "${activeVoice.displayNameBn} উত্তর ভাবছে...",
                                        fontSize = 12.sp,
                                        color = accentMint
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Live Mic + Text Input Dock
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        if (isDarkMode) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.72f)
                                    )
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val micAccent = when {
                                uiState.isListening -> RoseExpense
                                isAiSpeaking -> Color(0xFFF59E0B)
                                else -> MintPrimary
                            }
                            val micSecondary = when {
                                uiState.isListening -> Color(0xFFBE123C)
                                isAiSpeaking -> Color(0xFFD97706)
                                else -> Color(0xFF059669)
                            }
                            // Offline Live Mic Button
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .liquidGlassButton(isDarkMode, CircleShape, micAccent, micSecondary)
                                    .clickable {
                                        if (uiState.isListening) {
                                            onStopLiveCall()
                                        } else {
                                            requestMicAndRun(listenImmediatelyWithoutGreeting = true)
                                        }
                                    }
                                    .testTag("ai_live_mic_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (uiState.isListening) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = if (uiState.isListening) "Stop listening" else "Start voice mic",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            OutlinedTextField(
                                value = textInput,
                                onValueChange = { textInput = it },
                                placeholder = {
                                    Text(
                                        text = "বাংলা বা हिंदी-তে লিখুন বা বলুন...",
                                        fontSize = 12.5.sp
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        val msg = textInput.trim()
                                        if (msg.isNotEmpty()) {
                                            textInput = ""
                                            onSendMessage(msg)
                                        }
                                    }
                                ),
                                colors = liquidGlassTextFieldColors(isDarkMode, accentMint),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_chat_text_input")
                            )

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .liquidGlassPill(
                                        isDarkMode = isDarkMode,
                                        shape = CircleShape,
                                        isSelected = textInput.isNotBlank(),
                                        accentColor = MintPrimary
                                    )
                                    .clickable(enabled = textInput.isNotBlank() && !uiState.isThinking) {
                                        val msg = textInput.trim()
                                        if (msg.isNotEmpty()) {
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
                                    tint = if (textInput.isNotBlank()) accentMint else textSecondary,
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
private fun IphoneVoiceWaveIndicator(
    isActive: Boolean,
    level: Float,
    waveColor: Color,
    modifier: Modifier = Modifier
) {
    val amplitudeFactorState = animateFloatAsState(
        targetValue = if (isActive) level.coerceIn(0.38f, 1f) else 0f,
        animationSpec = tween(durationMillis = 180, easing = AppSilkEase),
        label = "iphone_wave_amplitude"
    )
    val needsWaveTick = isActive || amplitudeFactorState.value > 0.02f
    val wavePhaseState = if (needsWaveTick) {
        val waveTransition = rememberInfiniteTransition(label = "iphone_voice_wave")
        waveTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 840, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "iphone_wave_phase"
        )
    } else null

    val bellEnvelope = remember { floatArrayOf(0.32f, 0.52f, 0.74f, 0.92f, 1.0f, 0.92f, 0.74f, 0.52f, 0.32f) }

    Canvas(
        modifier = modifier
            .width(42.dp)
            .height(16.dp)
            .testTag("ai_voice_wave")
    ) {
        val amplitudeFactor = amplitudeFactorState.value
        val wavePhase = wavePhaseState?.value ?: 0f
        val barCount = bellEnvelope.size
        val barWidthPx = 2.2.dp.toPx()
        val totalBarsWidth = barWidthPx * barCount
        val gapPx = ((size.width - totalBarsWidth) / (barCount - 1)).coerceAtLeast(1.5.dp.toPx())
        val minBarH = 2.4.dp.toPx()
        val maxBarH = size.height
        val centerY = size.height / 2f
        val corner = CornerRadius(barWidthPx / 2f, barWidthPx / 2f)

        for (i in 0 until barCount) {
            val dynamicHeight = if (amplitudeFactor > 0.02f) {
                val primary = abs(sin((wavePhase * 2f - i * 0.68f).toDouble())).toFloat()
                val secondary = 0.5f + 0.5f * sin((wavePhase + i * 1.15f).toDouble()).toFloat()
                val ripple = (0.28f + 0.72f * (primary * 0.72f + secondary * 0.28f)) * bellEnvelope[i]
                minBarH + (maxBarH - minBarH) * ripple * amplitudeFactor
            } else {
                minBarH
            }
            val barH = dynamicHeight.coerceIn(minBarH, maxBarH)
            val left = i * (barWidthPx + gapPx)
            val top = centerY - barH / 2f
            drawRoundRect(
                color = waveColor,
                topLeft = Offset(left, top),
                size = Size(barWidthPx, barH),
                cornerRadius = corner
            )
        }
    }
}

@Composable
private fun MiniPill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    active: Boolean,
    isDarkMode: Boolean = true,
    onClick: () -> Unit
) {
    val accentMint = if (isDarkMode) MintPrimary else Color(0xFF047857)
    val inactiveIcon = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val inactiveText = if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF334155)
    Row(
        modifier = Modifier
            .liquidGlassPill(
                isDarkMode = isDarkMode,
                shape = RoundedCornerShape(11.dp),
                isSelected = active,
                accentColor = MintPrimary
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) accentMint else inactiveIcon,
                modifier = Modifier.size(12.dp)
            )
        }
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) accentMint else inactiveText,
            maxLines = 1
        )
    }
}

@Composable
private fun WelcomeBossCard(
    voiceName: String,
    isDarkMode: Boolean = true,
    onQuickPrompt: (String) -> Unit
) {
    val titleCol = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val bodyCol = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentMint = if (isDarkMode) MintPrimary else Color(0xFF047857)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassCard(
                isDarkMode = isDarkMode,
                shape = RoundedCornerShape(20.dp),
                accentTint = MintPrimary,
                elevation = 6.dp
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "হ্যালো বিকাশ! আমি $voiceName।",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = titleCol
        )
        Text(
            text = "১০০% অফলাইনে সরাসরি বাংলা বা हिंदी-তে কথা বলো — কোনো ইন্টারনেট ছাড়াই বন্ধুর মতো উত্তর দেব আর তোমার হিসাব সামলে রাখব।",
            fontSize = 12.sp,
            color = bodyCol,
            lineHeight = 17.sp
        )
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            AiQuickPrompts.forEach { sample ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassPill(
                            isDarkMode = isDarkMode,
                            shape = RoundedCornerShape(12.dp),
                            isSelected = true,
                            accentColor = MintPrimary
                        )
                        .clickable { onQuickPrompt(sample) }
                        .padding(horizontal = 11.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = "“$sample”",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = accentMint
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
    isDarkMode: Boolean = true,
    onReplay: () -> Unit,
    onStopVoice: () -> Unit
) {
    val aiTextColor = if (isDarkMode) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val accentMint = if (isDarkMode) MintPrimary else Color(0xFF047857)
    val bubbleShape = if (turn.isUser) {
        RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
    } else {
        RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (turn.isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .then(
                    if (turn.isUser) {
                        Modifier.liquidGlassButton(isDarkMode, bubbleShape, MintPrimary)
                    } else {
                        Modifier.liquidGlassCard(isDarkMode, bubbleShape, elevation = 4.dp)
                    }
                )
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = turn.text,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                fontWeight = if (turn.isUser) FontWeight.SemiBold else FontWeight.Normal,
                color = if (turn.isUser) Color.White else aiTextColor
            )

            if (!turn.actionBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .liquidGlassPill(
                            isDarkMode = isDarkMode,
                            shape = RoundedCornerShape(9.dp),
                            isSelected = true,
                            accentColor = MintPrimary
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = turn.actionBadge,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentMint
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
                            .liquidGlassPill(
                                isDarkMode = isDarkMode,
                                shape = RoundedCornerShape(9.dp),
                                isSelected = true,
                                accentColor = MintPrimary
                            )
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
                            tint = accentMint,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isAiSpeaking) "থামান" else "শুনুন",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentMint
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AiMinimizedSidePill(
    geminiLiveState: GeminiLiveUiState,
    isAiSpeaking: Boolean,
    selectedVoiceId: String,
    isDarkMode: Boolean = true,
    onExpand: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeVoice = remember(selectedVoiceId) { AiVoiceCatalog.findById(selectedVoiceId) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val isLive = geminiLiveState.isConnected
    val isConnecting = geminiLiveState.isConnecting
    val needsPillPulse = isLive || isConnecting || isAiSpeaking
    val pulseScaleState = if (needsPillPulse) {
        val pulseTransition = rememberInfiniteTransition(label = "minimized_ai_pulse")
        pulseTransition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.09f,
            animationSpec = infiniteRepeatable(
                animation = tween(760, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "minimized_orb_pulse"
        )
    } else null

    val accentMint = if (isDarkMode) MintPrimary else Color(0xFF047857)
    val idleText = if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF334155)

    Box(
        modifier = modifier
            .offset { IntOffset(0, dragOffsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    dragOffsetY = (dragOffsetY + dragAmount.y).coerceIn(-520f, 360f)
                }
            }
            .liquidGlassDialog(
                isDarkMode = isDarkMode,
                shape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp),
                accentTint = MintPrimary
            )
            .testTag("ai_minimized_side_pill")
    ) {
        Column(
            modifier = Modifier
                .clickable(onClick = onExpand)
                .padding(horizontal = 7.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Animated compact Live Orb
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .graphicsLayer {
                        val s = if (needsPillPulse) (pulseScaleState?.value ?: 1f) else 1f
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = when {
                                isLive && geminiLiveState.isAiSpeakingLive ->
                                    listOf(MintPrimary, Color(0xFF2DD4BF), Color(0xFF0F766E))
                                isLive ->
                                    listOf(Color(0xFF38BDF8), MintPrimary, Color(0xFF065F46))
                                isConnecting ->
                                    listOf(Color(0xFFFBBF24), Color(0xFFF59E0B), Color(0xFF78350F))
                                else ->
                                    listOf(MintPrimary.copy(alpha = 0.85f), TealSecondary, Color(0xFF0B2938))
                            }
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isConnecting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 1.8.dp,
                        color = Color(0xFF062322)
                    )
                } else {
                    Icon(
                        imageVector = if (isLive || isAiSpeaking) Icons.Default.GraphicEq else Icons.Default.AutoAwesome,
                        contentDescription = "Expand ${activeVoice.displayNameBn}",
                        tint = Color(0xFF062322),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Text(
                text = if (isLive) "LIVE" else if (isConnecting) "..." else "AI",
                fontSize = 8.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isLive) accentMint else if (isConnecting) Color(0xFFD97706) else idleText
            )

            // Expand button
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .liquidGlassPill(isDarkMode, CircleShape, isSelected = true, accentColor = MintPrimary)
                    .clickable(onClick = onExpand)
                    .testTag("ai_dialog_expand_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.OpenInFull,
                    contentDescription = "Expand AI",
                    tint = accentMint,
                    modifier = Modifier.size(14.dp)
                )
            }

            // Close / End call button
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .liquidGlassPill(isDarkMode, CircleShape, isSelected = true, accentColor = RoseExpense)
                    .clickable(onClick = onClose)
                    .testTag("ai_minimized_close_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close AI",
                    tint = RoseExpense,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

