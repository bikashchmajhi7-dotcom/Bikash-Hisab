package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.viewmodel.AiVoiceUiState
import com.example.util.AppFormatters
import kotlinx.coroutines.delay
import java.io.File

private const val VOICE_TAG = "AiVoiceDialog"

@Composable
fun AiVoiceExpenseDialog(
    isOpen: Boolean,
    uiState: AiVoiceUiState,
    categories: List<CategoryEntity>,
    currencySymbol: String,
    language: String,
    onClose: () -> Unit,
    onSubmitAudio: (ByteArray) -> Unit,
    onSubmitText: (String) -> Unit,
    onUndoExpense: (Long) -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onResetState: () -> Unit
) {
    if (!isOpen) return

    val context = LocalContext.current
    val isBn = language == "bn"
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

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
        isRecording = false
    }

    fun startRecordingInternal() {
        if (isRecording) return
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
            releaseRecorderOnly()
            micErrorText = if (isBn) {
                "মাইক্রোফোন চালু করা যায়নি। নিচে লিখে পাঠান বা আবার চেষ্টা করুন।"
            } else {
                "Microphone unavailable on this device. You can type your expense below."
            }
        }
    }

    fun stopAndProcessAudio() {
        val currentFile = audioFile
        val currentRecorder = recorder
        isRecording = false
        recorder = null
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
            onSubmitAudio(bytes)
        } else {
            micErrorText = if (isBn) {
                "কোনো ভয়েস পাওয়া যায়নি। আবার মাইকে চাপ দিয়ে বলুন।"
            } else {
                "No audio captured. Tap the mic and speak clearly."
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

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(1000L)
            elapsedSeconds += 1
            if (elapsedSeconds >= 45) {
                stopAndProcessAudio()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            releaseRecorderOnly()
            try {
                audioFile?.delete()
            } catch (_: Exception) {
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "ai_mic_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Dialog(
        onDismissRequest = {
            releaseRecorderOnly()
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
                                text = if (isBn) "AI ভয়েস খরচ যোগ" else "AI Voice Expense",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = if (isBn) "যেকোনো খরচের কথা বললেই অটো যোগ হবে"
                                else "Speak naturally — auto-extracts & adds expense",
                                fontSize = 11.5.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            releaseRecorderOnly()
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

                Spacer(modifier = Modifier.height(18.dp))

                when (uiState) {
                    is AiVoiceUiState.Processing -> {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF062522))
                                .border(2.dp, MintPrimary.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = MintPrimary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (isBn) "AI আপনার কথা বিশ্লেষণ করে যোগ করছে..."
                            else "Analyzing & adding your expense...",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MintPrimary,
                            textAlign = TextAlign.Center
                        )
                    }

                    is AiVoiceUiState.Success -> {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF064E3B)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Added",
                                tint = MintPrimary,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = if (isBn) "${uiState.addedExpenses.size}টি খরচ অটো যোগ হয়েছে!"
                            else "${uiState.addedExpenses.size} Expense(s) Added!",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        if (uiState.transcript.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "\"${uiState.transcript}\"",
                                fontSize = 12.sp,
                                color = Color(0xFF94A3B8),
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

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
                        // Animated Mic Button
                        Box(
                            modifier = Modifier
                                .size(110.dp)
                                .scale(if (isRecording) pulseScale else 1f)
                                .clip(CircleShape)
                                .background(
                                    if (isRecording) RoseExpense.copy(alpha = 0.18f)
                                    else MintPrimary.copy(alpha = 0.15f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(78.dp)
                                    .clip(CircleShape)
                                    .background(if (isRecording) RoseExpense else MintPrimary)
                                    .clickable {
                                        if (isRecording) {
                                            stopAndProcessAudio()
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

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = if (isRecording) {
                                val min = elapsedSeconds / 60
                                val sec = elapsedSeconds % 60
                                val timer = "%02d:%02d".format(min, sec)
                                if (isBn) "শুনছি ($timer) — বলা শেষে স্টপ চাপুন"
                                else "Listening ($timer) — Tap Stop when done"
                            } else {
                                if (isBn) "মাইকে চাপ দিয়ে বলুন: \"দুপুরের খাবার ১৫০ টাকা\""
                                else "Tap mic & say: \"Lunch 150 via UPI\""
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isRecording) Color.White else Color(0xFFCBD5E1),
                            textAlign = TextAlign.Center
                        )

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
                                onClick = { stopAndProcessAudio() },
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

                // Always offer quick text-to-AI fallback so emulators/typing users can also use AI seamlessly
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
                                    releaseRecorderOnly()
                                    val text = typedInput.trim()
                                    typedInput = ""
                                    onSubmitText(text)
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
