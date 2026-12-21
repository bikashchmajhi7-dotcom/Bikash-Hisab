package com.example.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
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
    val aiLanguageMode: String = "bn_hi", // bn_hi, bn, hi (Bengali & Hindi only)
    val appHeaderTitle: String = "Bikash Hisab",
    val hasWipePassword: Boolean = false
)

class UserPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("bikash_hisab_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun loadSettings(): AppSettings {
        val rawAiLang = prefs.getString("ai_language_mode", "bn_hi") ?: "bn_hi"
        val validAiLang = if (rawAiLang in setOf("bn_hi", "bn", "hi")) rawAiLang else "bn_hi"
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
            aiLanguageMode = validAiLang,
            appHeaderTitle = prefs.getString("app_header_title", "Bikash Hisab")
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: "Bikash Hisab",
            hasWipePassword = hasWipePassword()
        )
    }

    fun updateCurrency(code: String, symbol: String) {
        prefs.edit().putString("currency_code", code).putString("currency_symbol", symbol).commit()
        _settings.value = _settings.value.copy(currencyCode = code, currencySymbol = symbol)
    }

    fun updateLanguage(lang: String) {
        prefs.edit().putString("app_language", lang).commit()
        _settings.value = _settings.value.copy(language = lang)
    }

    fun updateTheme(isDark: Boolean, isSystem: Boolean) {
        prefs.edit().putBoolean("is_dark_mode", isDark).putBoolean("is_system_theme", isSystem).commit()
        _settings.value = _settings.value.copy(isDarkMode = isDark, isSystemTheme = isSystem)
    }

    fun toggleTheme() {
        val nextDark = !_settings.value.isDarkMode
        prefs.edit().putBoolean("is_dark_mode", nextDark).putBoolean("is_system_theme", false).commit()
        _settings.value = _settings.value.copy(isDarkMode = nextDark, isSystemTheme = false)
    }

    fun updateNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("notifications_enabled", enabled).commit()
        _settings.value = _settings.value.copy(notificationsEnabled = enabled)
    }

    fun updateBudgetAlertsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("budget_alerts_enabled", enabled).commit()
        _settings.value = _settings.value.copy(budgetAlertsEnabled = enabled)
    }

    fun updateDailyReminder(enabled: Boolean, hour: Int = _settings.value.reminderHour, minute: Int = _settings.value.reminderMinute) {
        prefs.edit()
            .putBoolean("daily_reminder_enabled", enabled)
            .putInt("reminder_hour", hour)
            .putInt("reminder_minute", minute)
            .commit()
        _settings.value = _settings.value.copy(
            dailyReminderEnabled = enabled,
            reminderHour = hour,
            reminderMinute = minute
        )
    }

    fun updateVoiceFeedbackEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("voice_feedback_enabled", enabled).commit()
        _settings.value = _settings.value.copy(voiceFeedbackEnabled = enabled)
    }

    fun updateAiVoiceName(voiceName: String) {
        prefs.edit().putString("ai_voice_name", voiceName).commit()
        _settings.value = _settings.value.copy(aiVoiceName = voiceName)
    }

    fun updateAiLanguageMode(mode: String) {
        val valid = if (mode in setOf("bn_hi", "bn", "hi")) mode else "bn_hi"
        prefs.edit().putString("ai_language_mode", valid).commit()
        _settings.value = _settings.value.copy(aiLanguageMode = valid)
    }

    fun updateAppHeaderTitle(newTitle: String) {
        val clean = newTitle.trim().take(30).ifBlank { "Bikash Hisab" }
        prefs.edit().putString("app_header_title", clean).commit()
        _settings.value = _settings.value.copy(appHeaderTitle = clean)
    }

    fun hasWipePassword(): Boolean {
        val salt = prefs.getString("wipe_password_salt", null)
        val hash = prefs.getString("wipe_password_hash", null)
        return !salt.isNullOrBlank() && !hash.isNullOrBlank()
    }

    fun setWipePassword(rawPassword: String): Boolean {
        if (rawPassword.isBlank() || rawPassword.length < 4) return false
        val saltBytes = ByteArray(16)
        SecureRandom().nextBytes(saltBytes)
        val saltHex = bytesToHex(saltBytes)
        val hashBytes = sha256("$saltHex:$rawPassword")
        val hashHex = bytesToHex(hashBytes)
        prefs.edit()
            .putString("wipe_password_salt", saltHex)
            .putString("wipe_password_hash", hashHex)
            .commit()
        _settings.value = _settings.value.copy(hasWipePassword = true)
        return true
    }

    fun verifyWipePassword(rawPassword: String): Boolean {
        if (rawPassword.isEmpty()) return false
        val saltHex = prefs.getString("wipe_password_salt", null) ?: return false
        val storedHashHex = prefs.getString("wipe_password_hash", null) ?: return false
        if (saltHex.isBlank() || storedHashHex.isBlank()) return false
        val candidateHash = sha256("$saltHex:$rawPassword")
        val storedBytes = hexToBytes(storedHashHex) ?: return false
        return MessageDigest.isEqual(candidateHash, storedBytes)
    }

    fun changeWipePassword(currentPassword: String, newPassword: String): Boolean {
        if (!verifyWipePassword(currentPassword)) return false
        return setWipePassword(newPassword)
    }

    fun exportWipePasswordCredentials(): WipePasswordCredentials {
        val salt = prefs.getString("wipe_password_salt", null)?.takeIf { it.isNotBlank() }
        val hash = prefs.getString("wipe_password_hash", null)?.takeIf { it.isNotBlank() }
        return if (salt != null && hash != null) {
            WipePasswordCredentials(saltHex = salt, hashHex = hash)
        } else {
            WipePasswordCredentials(saltHex = null, hashHex = null)
        }
    }

    fun restoreWipePasswordCredentials(saltHex: String?, hashHex: String?) {
        val cleanSalt = saltHex?.trim()?.lowercase()?.takeIf { it.length in 16..128 && hexToBytes(it) != null }
        val cleanHash = hashHex?.trim()?.lowercase()?.takeIf { it.length == 64 && hexToBytes(it) != null }
        if (cleanSalt != null && cleanHash != null) {
            prefs.edit()
                .putString("wipe_password_salt", cleanSalt)
                .putString("wipe_password_hash", cleanHash)
                .apply()
            _settings.value = _settings.value.copy(hasWipePassword = true)
        } else {
            prefs.edit()
                .remove("wipe_password_salt")
                .remove("wipe_password_hash")
                .apply()
            _settings.value = _settings.value.copy(hasWipePassword = false)
        }
    }

    fun exportSettingsJson(): String {
        val s = _settings.value
        return org.json.JSONObject().apply {
            put("currencyCode", s.currencyCode)
            put("currencySymbol", s.currencySymbol)
            put("language", s.language)
            put("isDarkMode", s.isDarkMode)
            put("isSystemTheme", s.isSystemTheme)
            put("notificationsEnabled", s.notificationsEnabled)
            put("budgetAlertsEnabled", s.budgetAlertsEnabled)
            put("dailyReminderEnabled", s.dailyReminderEnabled)
            put("reminderHour", s.reminderHour)
            put("reminderMinute", s.reminderMinute)
            put("voiceFeedbackEnabled", s.voiceFeedbackEnabled)
            put("aiVoiceName", s.aiVoiceName)
            put("aiLanguageMode", s.aiLanguageMode)
            put("appHeaderTitle", s.appHeaderTitle)
        }.toString()
    }

    fun importSettingsJson(rawJson: String) {
        if (rawJson.isBlank()) return
        try {
            val obj = org.json.JSONObject(rawJson)
            val current = _settings.value
            val currencyCode = obj.optString("currencyCode", current.currencyCode).trim().take(10).ifBlank { current.currencyCode }
            val currencySymbol = obj.optString("currencySymbol", current.currencySymbol).trim().take(8).ifBlank { current.currencySymbol }
            val rawLang = obj.optString("language", current.language).trim().lowercase()
            val language = if (rawLang in setOf("en", "bn", "hi")) rawLang else current.language
            val isDarkMode = obj.optBoolean("isDarkMode", current.isDarkMode)
            val isSystemTheme = obj.optBoolean("isSystemTheme", current.isSystemTheme)
            val notificationsEnabled = obj.optBoolean("notificationsEnabled", current.notificationsEnabled)
            val budgetAlertsEnabled = obj.optBoolean("budgetAlertsEnabled", current.budgetAlertsEnabled)
            val dailyReminderEnabled = obj.optBoolean("dailyReminderEnabled", current.dailyReminderEnabled)
            val reminderHour = obj.optInt("reminderHour", current.reminderHour).coerceIn(0, 23)
            val reminderMinute = obj.optInt("reminderMinute", current.reminderMinute).coerceIn(0, 59)
            val voiceFeedbackEnabled = obj.optBoolean("voiceFeedbackEnabled", current.voiceFeedbackEnabled)
            val aiVoiceName = obj.optString("aiVoiceName", current.aiVoiceName).trim().take(40).ifBlank { current.aiVoiceName }
            val rawAiLang = obj.optString("aiLanguageMode", current.aiLanguageMode).trim().lowercase()
            val aiLanguageMode = if (rawAiLang in setOf("bn_hi", "bn", "hi")) rawAiLang else current.aiLanguageMode
            val appHeaderTitle = obj.optString("appHeaderTitle", current.appHeaderTitle).trim().take(30).ifBlank { "Bikash Hisab" }

            prefs.edit()
                .putString("currency_code", currencyCode)
                .putString("currency_symbol", currencySymbol)
                .putString("app_language", language)
                .putBoolean("is_dark_mode", isDarkMode)
                .putBoolean("is_system_theme", isSystemTheme)
                .putBoolean("notifications_enabled", notificationsEnabled)
                .putBoolean("budget_alerts_enabled", budgetAlertsEnabled)
                .putBoolean("daily_reminder_enabled", dailyReminderEnabled)
                .putInt("reminder_hour", reminderHour)
                .putInt("reminder_minute", reminderMinute)
                .putBoolean("voice_feedback_enabled", voiceFeedbackEnabled)
                .putString("ai_voice_name", aiVoiceName)
                .putString("ai_language_mode", aiLanguageMode)
                .putString("app_header_title", appHeaderTitle)
                .apply()

            _settings.value = current.copy(
                currencyCode = currencyCode,
                currencySymbol = currencySymbol,
                language = language,
                isDarkMode = isDarkMode,
                isSystemTheme = isSystemTheme,
                notificationsEnabled = notificationsEnabled,
                budgetAlertsEnabled = budgetAlertsEnabled,
                dailyReminderEnabled = dailyReminderEnabled,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                voiceFeedbackEnabled = voiceFeedbackEnabled,
                aiVoiceName = aiVoiceName,
                aiLanguageMode = aiLanguageMode,
                appHeaderTitle = appHeaderTitle
            )
        } catch (_: Exception) {
            // Keep existing local preferences if cloud JSON is malformed
        }
    }

    fun clearWipePasswordForTest() {
        prefs.edit()
            .remove("wipe_password_salt")
            .remove("wipe_password_hash")
            .apply()
        _settings.value = _settings.value.copy(hasWipePassword = false)
    }

    private fun sha256(input: String): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))

    private fun bytesToHex(bytes: ByteArray): String {
        val hexChars = "0123456789abcdef"
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            sb.append(hexChars[v ushr 4])
            sb.append(hexChars[v and 0x0F])
        }
        return sb.toString()
    }

    private fun hexToBytes(hex: String): ByteArray? {
        if (hex.length % 2 != 0) return null
        val out = ByteArray(hex.length / 2)
        for (i in out.indices) {
            val hi = hex[i * 2].digitToIntOrNull(16) ?: return null
            val lo = hex[i * 2 + 1].digitToIntOrNull(16) ?: return null
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }

    fun getPendingAutoBackupFlags(): PendingAutoBackupFlags {
        return synchronized(backupFlagsLock) {
            PendingAutoBackupFlags(
                fullBackup = prefs.getBoolean("pending_full_auto_backup", false),
                attendanceBackup = prefs.getBoolean("pending_attendance_auto_backup", false),
                notesBackup = prefs.getBoolean("pending_notes_auto_backup", false),
                fullGen = prefs.getLong("pending_full_backup_gen", 0L),
                attendanceGen = prefs.getLong("pending_att_backup_gen", 0L),
                notesGen = prefs.getLong("pending_notes_backup_gen", 0L)
            )
        }
    }

    fun updatePendingAutoBackupFlags(full: Boolean, attendance: Boolean, notes: Boolean) {
        synchronized(backupFlagsLock) {
            prefs.edit()
                .putBoolean("pending_full_auto_backup", full)
                .putBoolean("pending_attendance_auto_backup", attendance)
                .putBoolean("pending_notes_auto_backup", notes)
                .commit()
        }
    }

    fun markPendingAutoBackup(
        selfAttendanceOnly: Boolean = false,
        notesOnly: Boolean = false
    ): PendingAutoBackupFlags {
        return synchronized(backupFlagsLock) {
            var full = prefs.getBoolean("pending_full_auto_backup", false)
            var att = prefs.getBoolean("pending_attendance_auto_backup", false)
            var notes = prefs.getBoolean("pending_notes_auto_backup", false)
            var fullGen = prefs.getLong("pending_full_backup_gen", 0L)
            var attGen = prefs.getLong("pending_att_backup_gen", 0L)
            var notesGen = prefs.getLong("pending_notes_backup_gen", 0L)

            when {
                !selfAttendanceOnly && !notesOnly -> {
                    full = true
                    fullGen += 1L
                }
                selfAttendanceOnly -> {
                    att = true
                    attGen += 1L
                }
                notesOnly -> {
                    notes = true
                    notesGen += 1L
                }
            }

            prefs.edit()
                .putBoolean("pending_full_auto_backup", full)
                .putBoolean("pending_attendance_auto_backup", att)
                .putBoolean("pending_notes_auto_backup", notes)
                .putLong("pending_full_backup_gen", fullGen)
                .putLong("pending_att_backup_gen", attGen)
                .putLong("pending_notes_backup_gen", notesGen)
                .commit()

            PendingAutoBackupFlags(
                fullBackup = full,
                attendanceBackup = att,
                notesBackup = notes,
                fullGen = fullGen,
                attendanceGen = attGen,
                notesGen = notesGen
            )
        }
    }

    fun clearPendingBackupIfUnchanged(
        clearedFull: Boolean,
        clearedAtt: Boolean,
        clearedNotes: Boolean,
        snapshot: PendingAutoBackupFlags
    ): PendingAutoBackupFlags {
        return synchronized(backupFlagsLock) {
            var full = prefs.getBoolean("pending_full_auto_backup", false)
            var att = prefs.getBoolean("pending_attendance_auto_backup", false)
            var notes = prefs.getBoolean("pending_notes_auto_backup", false)
            val fullGen = prefs.getLong("pending_full_backup_gen", 0L)
            val attGen = prefs.getLong("pending_att_backup_gen", 0L)
            val notesGen = prefs.getLong("pending_notes_backup_gen", 0L)

            if (clearedFull) {
                if (fullGen == snapshot.fullGen) full = false
                if (attGen == snapshot.attendanceGen) att = false
                if (notesGen == snapshot.notesGen) notes = false
            } else {
                if (clearedAtt && attGen == snapshot.attendanceGen) att = false
                if (clearedNotes && notesGen == snapshot.notesGen) notes = false
            }

            prefs.edit()
                .putBoolean("pending_full_auto_backup", full)
                .putBoolean("pending_attendance_auto_backup", att)
                .putBoolean("pending_notes_auto_backup", notes)
                .commit()

            PendingAutoBackupFlags(
                fullBackup = full,
                attendanceBackup = att,
                notesBackup = notes,
                fullGen = fullGen,
                attendanceGen = attGen,
                notesGen = notesGen
            )
        }
    }

    fun clearPendingAutoBackupFlags() {
        synchronized(backupFlagsLock) {
            val fullGen = prefs.getLong("pending_full_backup_gen", 0L) + 1L
            val attGen = prefs.getLong("pending_att_backup_gen", 0L) + 1L
            val notesGen = prefs.getLong("pending_notes_backup_gen", 0L) + 1L
            prefs.edit()
                .putBoolean("pending_full_auto_backup", false)
                .putBoolean("pending_attendance_auto_backup", false)
                .putBoolean("pending_notes_auto_backup", false)
                .putLong("pending_full_backup_gen", fullGen)
                .putLong("pending_att_backup_gen", attGen)
                .putLong("pending_notes_backup_gen", notesGen)
                .commit()
        }
    }

    fun getLastSyncedMillis(): Long? {
        val value = prefs.getLong("cloud_last_synced_millis", -1L)
        return value.takeIf { it > 0L }
    }

    fun updateLastSyncedMillis(millis: Long?) {
        if (millis != null && millis > 0L) {
            prefs.edit().putLong("cloud_last_synced_millis", millis).commit()
        } else {
            prefs.edit().remove("cloud_last_synced_millis").commit()
        }
    }

    fun getLastLocalBackupMillis(): Long? {
        val value = prefs.getLong("local_last_backup_millis", -1L)
        return value.takeIf { it > 0L }
    }

    fun updateLastLocalBackupMillis(millis: Long?) {
        if (millis != null && millis > 0L) {
            prefs.edit().putLong("local_last_backup_millis", millis).commit()
        } else {
            prefs.edit().remove("local_last_backup_millis").commit()
        }
    }

    private companion object {
        val backupFlagsLock = Any()
    }
}

data class WipePasswordCredentials(
    val saltHex: String? = null,
    val hashHex: String? = null
)

data class PendingAutoBackupFlags(
    val fullBackup: Boolean = false,
    val attendanceBackup: Boolean = false,
    val notesBackup: Boolean = false,
    val fullGen: Long = 0L,
    val attendanceGen: Long = 0L,
    val notesGen: Long = 0L
) {
    val hasAny: Boolean get() = fullBackup || attendanceBackup || notesBackup
}
