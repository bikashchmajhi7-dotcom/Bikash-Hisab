package com.example.data.remote

import com.example.util.AiVoiceCatalog

enum class GeminiLiveStatus {
    IDLE,
    CONNECTING,
    CONNECTED,
    ERROR
}

data class GeminiLiveUiState(
    val status: GeminiLiveStatus = GeminiLiveStatus.IDLE,
    val isReconnecting: Boolean = false,
    val isAiSpeakingLive: Boolean = false,
    val isEchoFilterActive: Boolean = false,
    val isAecActive: Boolean = false,
    val isNsActive: Boolean = false,
    val isUserSpeakingVad: Boolean = false,
    val liveMicLevel: Float = 0f,
    val aiOutputLevel: Float = 0f,
    val liveUserTranscript: String = "",
    val liveAiTranscript: String = "",
    val activeVoiceId: String = AiVoiceCatalog.voices.first().id,
    val activeVoiceNameBn: String = AiVoiceCatalog.voices.first().displayNameBn,
    val errorMessage: String? = null,
    val modelLabel: String = "Offline AI"
) {
    val isConnecting: Boolean get() = status == GeminiLiveStatus.CONNECTING || isReconnecting
    val isConnected: Boolean get() = status == GeminiLiveStatus.CONNECTED
    val isActive: Boolean get() = isConnecting || isConnected
}
