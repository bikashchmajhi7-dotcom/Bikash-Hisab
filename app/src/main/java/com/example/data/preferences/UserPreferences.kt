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
    val isDarkMode: Boolean = false,
    val isSystemTheme: Boolean = false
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
            isDarkMode = prefs.getBoolean("is_dark_mode", false),
            isSystemTheme = prefs.getBoolean("is_system_theme", false)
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
}
