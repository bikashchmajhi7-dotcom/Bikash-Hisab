package com.example.data.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val currencyCode: String = "INR",
    val currencySymbol: String = "₹",
    val language: String = "en", // default English, configurable in Settings
    val isDarkMode: Boolean = true,
    val isSystemTheme: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val budgetAlertsEnabled: Boolean = true,
    val dailyReminderEnabled: Boolean = false,
    val reminderHour: Int = 21,
    val reminderMinute: Int = 0,
    val voiceFeedbackEnabled: Boolean = true,
    val aiVoiceName: String = "Sulafat",
    val manualAiApiKey: String = "",
    val appHeaderTitle: String = "Bikash Hisab"
)

class UserPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("bikash_hisab_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun loadSettings(): AppSettings {
        return AppSettings(
            currencyCode = prefs.getString("currency_code", "INR") ?: "INR",
            currencySymbol = prefs.getString("currency_symbol", "₹") ?: "₹",
            language = prefs.getString("app_language", "en") ?: "en",
            isDarkMode = prefs.getBoolean("is_dark_mode", true),
            isSystemTheme = prefs.getBoolean("is_system_theme", false),
            notificationsEnabled = prefs.getBoolean("notifications_enabled", true),
            budgetAlertsEnabled = prefs.getBoolean("budget_alerts_enabled", true),
            dailyReminderEnabled = prefs.getBoolean("daily_reminder_enabled", false),
            reminderHour = prefs.getInt("reminder_hour", 21),
            reminderMinute = prefs.getInt("reminder_minute", 0),
            voiceFeedbackEnabled = prefs.getBoolean("voice_feedback_enabled", true),
            aiVoiceName = prefs.getString("ai_voice_name", "Sulafat") ?: "Sulafat",
            manualAiApiKey = prefs.getString("manual_ai_api_key", "") ?: "",
            appHeaderTitle = prefs.getString("app_header_title", "Bikash Hisab")
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: "Bikash Hisab"
        )
    }

    fun updateCurrency(code: String, symbol: String) {
        prefs.edit().putString("currency_code", code).putString("currency_symbol", symbol).apply()
        _settings.value = _settings.value.copy(currencyCode = code, currencySymbol = symbol)
    }

    fun updateLanguage(lang: String) {
        prefs.edit().putString("app_language", lang).apply()
        _settings.value = _settings.value.copy(language = lang)
    }

    fun updateTheme(isDark: Boolean, isSystem: Boolean) {
        prefs.edit().putBoolean("is_dark_mode", isDark).putBoolean("is_system_theme", isSystem).apply()
        _settings.value = _settings.value.copy(isDarkMode = isDark, isSystemTheme = isSystem)
    }

    fun toggleTheme() {
        val nextDark = !_settings.value.isDarkMode
        prefs.edit().putBoolean("is_dark_mode", nextDark).putBoolean("is_system_theme", false).apply()
        _settings.value = _settings.value.copy(isDarkMode = nextDark, isSystemTheme = false)
    }

    fun updateNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("notifications_enabled", enabled).apply()
        _settings.value = _settings.value.copy(notificationsEnabled = enabled)
    }

    fun updateBudgetAlertsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("budget_alerts_enabled", enabled).apply()
        _settings.value = _settings.value.copy(budgetAlertsEnabled = enabled)
    }

    fun updateDailyReminder(enabled: Boolean, hour: Int = _settings.value.reminderHour, minute: Int = _settings.value.reminderMinute) {
        prefs.edit()
            .putBoolean("daily_reminder_enabled", enabled)
            .putInt("reminder_hour", hour)
            .putInt("reminder_minute", minute)
            .apply()
        _settings.value = _settings.value.copy(
            dailyReminderEnabled = enabled,
            reminderHour = hour,
            reminderMinute = minute
        )
    }

    fun updateVoiceFeedbackEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("voice_feedback_enabled", enabled).apply()
        _settings.value = _settings.value.copy(voiceFeedbackEnabled = enabled)
    }

    fun updateAiVoiceName(voiceName: String) {
        prefs.edit().putString("ai_voice_name", voiceName).apply()
        _settings.value = _settings.value.copy(aiVoiceName = voiceName)
    }

    fun updateManualAiApiKey(apiKey: String) {
        val clean = apiKey.trim()
        prefs.edit().putString("manual_ai_api_key", clean).apply()
        _settings.value = _settings.value.copy(manualAiApiKey = clean)
    }

    fun updateAppHeaderTitle(newTitle: String) {
        val clean = newTitle.trim().take(30).ifBlank { "Bikash Hisab" }
        prefs.edit().putString("app_header_title", clean).apply()
        _settings.value = _settings.value.copy(appHeaderTitle = clean)
    }
}
