package com.example.data.preferences

import android.content.Context
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class SelfAttendanceStatus(val code: String, val label: String) {
    PRESENT("P", "Present"),
    ABSENT("A", "Absent"),
    HALF_DAY("H", "Half Day"),
    WEEKLY_OFF("W", "Weekly Off"),
    LEAVE("L", "Leave"),
    HOLIDAY("O", "Holiday");

    companion object {
        fun fromCode(code: String?): SelfAttendanceStatus? {
            if (code.isNullOrBlank()) return null
            return entries.firstOrNull {
                it.code.equals(code, ignoreCase = true) || it.name.equals(code, ignoreCase = true)
            }
        }
    }
}

@Immutable
data class SelfAttendanceDay(
    val date: String, // yyyy-MM-dd
    val status: SelfAttendanceStatus,
    val otHours: Double = 0.0,
    val shift: String = "",
    val workMode: String = "",
    val inTime: String = "",
    val outTime: String = "",
    val note: String = "",
    val leaveType: String = ""
)

@Immutable
data class SelfAttendanceSettings(
    val title: String = "Attendance",
    val targetPercent: Int = 81
)

@Immutable
data class LeaveBalanceQuotas(
    val privileged: Int = 12,
    val casual: Int = 12,
    val sick: Int = 10,
    val other: Int = 5
)

@Immutable
data class SalaryRules(
    val payType: String = "MONTHLY", // MONTHLY or DAILY
    val basePay: Double = 18000.0,
    val otHourlyRate: Double = 100.0,
    val paidLeave: Boolean = true,
    val paidWeeklyOff: Boolean = true,
    val paidHoliday: Boolean = true,
    val halfDayPercent: Int = 50,
    val lateRuleCount: Int = 0,
    val salaryCycleStartDay: Int = 1
)

@Immutable
data class SalaryAdjustment(
    val id: String,
    val type: String, // ADVANCE, DEDUCTION, BONUS
    val amount: Double,
    val date: String, // yyyy-MM-dd
    val note: String = ""
)

@Immutable
data class SelfAttendanceSubjectSummary(
    val id: String,
    val title: String,
    val targetPercent: Int,
    val dayCount: Int,
    val isActive: Boolean
)

class SelfAttendanceStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun warmUp() {
        loadDays()
        loadSettings()
        loadLeaveQuotas()
        loadSalaryRules()
        loadSalaryAdjustments()
        loadHideInsights()
        loadSubjects()
    }

    fun loadDays(): Map<String, SelfAttendanceDay> {
        cachedDays?.let { return it }
        synchronized(cacheLock) {
            cachedDays?.let { return it }
            val raw = prefs.getString(KEY_DAYS, null)
            if (raw.isNullOrBlank()) {
                cachedDaysJson = "[]"
                cachedDays = emptyMap()
                return emptyMap()
            }
            val parsed = parseDaysJson(raw)
            cachedDaysJson = raw
            cachedDays = parsed
            return parsed
        }
    }

    private fun parseDaysJson(raw: String): Map<String, SelfAttendanceDay> {
        return try {
            val arr = JSONArray(raw)
            val result = LinkedHashMap<String, SelfAttendanceDay>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val date = obj.optString("date").trim()
                val status = SelfAttendanceStatus.fromCode(obj.optString("status")) ?: continue
                if (date.isNotEmpty()) {
                    result[date] = SelfAttendanceDay(
                        date = date,
                        status = status,
                        otHours = obj.optDouble("ot", 0.0).coerceAtLeast(0.0),
                        shift = obj.optString("shift", ""),
                        workMode = obj.optString("workMode", ""),
                        inTime = obj.optString("inTime", ""),
                        outTime = obj.optString("outTime", ""),
                        note = obj.optString("note", ""),
                        leaveType = obj.optString("leaveType", "")
                    )
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeDays(days: Map<String, SelfAttendanceDay>): String {
        val arr = JSONArray()
        days.values.sortedBy { it.date }.forEach { day ->
            arr.put(
                JSONObject().apply {
                    put("date", day.date)
                    put("status", day.status.code)
                    if (day.otHours > 0.0) put("ot", day.otHours)
                    if (day.shift.isNotBlank()) put("shift", day.shift)
                    if (day.workMode.isNotBlank()) put("workMode", day.workMode)
                    if (day.inTime.isNotBlank()) put("inTime", day.inTime)
                    if (day.outTime.isNotBlank()) put("outTime", day.outTime)
                    if (day.note.isNotBlank()) put("note", day.note)
                    if (day.leaveType.isNotBlank()) put("leaveType", day.leaveType)
                }
            )
        }
        return arr.toString()
    }

    fun saveDays(days: Map<String, SelfAttendanceDay>, commitNow: Boolean = false) {
        val json = serializeDays(days)
        val snapshotCopy = HashMap(days)
        synchronized(cacheLock) {
            cachedDays = snapshotCopy
            cachedDaysJson = json
        }
        val editor = prefs.edit().putString(KEY_DAYS, json)
        if (commitNow) editor.commit() else editor.apply()
    }

    fun loadSettings(): SelfAttendanceSettings {
        cachedSettings?.let { return it }
        synchronized(cacheLock) {
            cachedSettings?.let { return it }
            val title = prefs.getString(KEY_TITLE, "Attendance")?.takeIf { it.isNotBlank() } ?: "Attendance"
            val target = prefs.getInt(KEY_TARGET_PERCENT, 81).coerceIn(1, 100)
            return SelfAttendanceSettings(title = title, targetPercent = target).also { cachedSettings = it }
        }
    }

    fun saveSettings(settings: SelfAttendanceSettings, commitNow: Boolean = false) {
        val normalized = SelfAttendanceSettings(
            title = settings.title.trim().ifBlank { "Attendance" },
            targetPercent = settings.targetPercent.coerceIn(1, 100)
        )
        synchronized(cacheLock) {
            cachedSettings = normalized
            val activeId = loadActiveSubjectIdLocked()
            val metaList = loadSubjectMetaLocked().toMutableList()
            val idx = metaList.indexOfFirst { it.id == activeId }
            if (idx >= 0) {
                metaList[idx] = metaList[idx].copy(
                    title = normalized.title,
                    targetPercent = normalized.targetPercent
                )
            } else {
                metaList.add(SubjectMeta(activeId, normalized.title, normalized.targetPercent))
            }
            saveSubjectMetaLocked(metaList, commitNow)
        }
        val editor = prefs.edit()
            .putString(KEY_TITLE, normalized.title)
            .putInt(KEY_TARGET_PERCENT, normalized.targetPercent)
        if (commitNow) editor.commit() else editor.apply()
    }

    fun loadLeaveQuotas(): LeaveBalanceQuotas {
        cachedQuotas?.let { return it }
        synchronized(cacheLock) {
            cachedQuotas?.let { return it }
            return LeaveBalanceQuotas(
                privileged = prefs.getInt(KEY_QUOTA_PRIVILEGED, 12).coerceAtLeast(0),
                casual = prefs.getInt(KEY_QUOTA_CASUAL, 12).coerceAtLeast(0),
                sick = prefs.getInt(KEY_QUOTA_SICK, 10).coerceAtLeast(0),
                other = prefs.getInt(KEY_QUOTA_OTHER, 5).coerceAtLeast(0)
            ).also { cachedQuotas = it }
        }
    }

    fun saveLeaveQuotas(quotas: LeaveBalanceQuotas) {
        val normalized = LeaveBalanceQuotas(
            privileged = quotas.privileged.coerceAtLeast(0),
            casual = quotas.casual.coerceAtLeast(0),
            sick = quotas.sick.coerceAtLeast(0),
            other = quotas.other.coerceAtLeast(0)
        )
        synchronized(cacheLock) {
            cachedQuotas = normalized
        }
        prefs.edit()
            .putInt(KEY_QUOTA_PRIVILEGED, normalized.privileged)
            .putInt(KEY_QUOTA_CASUAL, normalized.casual)
            .putInt(KEY_QUOTA_SICK, normalized.sick)
            .putInt(KEY_QUOTA_OTHER, normalized.other)
            .apply()
    }

    fun loadSalaryRules(): SalaryRules {
        cachedSalaryRules?.let { return it }
        synchronized(cacheLock) {
            cachedSalaryRules?.let { return it }
            val raw = prefs.getString(KEY_SALARY_RULES, null)
            if (raw.isNullOrBlank()) {
                val defaults = SalaryRules()
                cachedSalaryRules = defaults
                cachedSalaryRulesJson = null
                return defaults
            }
            val parsed = try {
                val obj = JSONObject(raw)
                SalaryRules(
                    payType = obj.optString("payType", "MONTHLY").ifBlank { "MONTHLY" },
                    basePay = obj.optDouble("basePay", 18000.0).coerceAtLeast(0.0),
                    otHourlyRate = obj.optDouble("otHourlyRate", 100.0).coerceAtLeast(0.0),
                    paidLeave = obj.optBoolean("paidLeave", true),
                    paidWeeklyOff = obj.optBoolean("paidWeeklyOff", true),
                    paidHoliday = obj.optBoolean("paidHoliday", true),
                    halfDayPercent = obj.optInt("halfDayPercent", 50).coerceIn(0, 100),
                    lateRuleCount = obj.optInt("lateRuleCount", 0).coerceAtLeast(0),
                    salaryCycleStartDay = obj.optInt("salaryCycleStartDay", 1).coerceIn(1, 28)
                )
            } catch (_: Exception) {
                SalaryRules()
            }
            cachedSalaryRulesJson = raw
            cachedSalaryRules = parsed
            return parsed
        }
    }

    private fun serializeSalaryRules(rules: SalaryRules): String {
        val obj = JSONObject().apply {
            put("payType", rules.payType)
            put("basePay", rules.basePay.coerceAtLeast(0.0))
            put("otHourlyRate", rules.otHourlyRate.coerceAtLeast(0.0))
            put("paidLeave", rules.paidLeave)
            put("paidWeeklyOff", rules.paidWeeklyOff)
            put("paidHoliday", rules.paidHoliday)
            put("halfDayPercent", rules.halfDayPercent.coerceIn(0, 100))
            put("lateRuleCount", rules.lateRuleCount.coerceAtLeast(0))
            put("salaryCycleStartDay", rules.salaryCycleStartDay.coerceIn(1, 28))
        }
        return obj.toString()
    }

    fun saveSalaryRules(rules: SalaryRules) {
        val json = serializeSalaryRules(rules)
        synchronized(cacheLock) {
            cachedSalaryRules = rules
            cachedSalaryRulesJson = json
        }
        prefs.edit().putString(KEY_SALARY_RULES, json).apply()
    }

    fun loadSalaryAdjustments(): List<SalaryAdjustment> {
        cachedSalaryAdjustments?.let { return it }
        synchronized(cacheLock) {
            cachedSalaryAdjustments?.let { return it }
            val raw = prefs.getString(KEY_SALARY_ADJUSTMENTS, null)
            if (raw.isNullOrBlank()) {
                cachedSalaryAdjustmentsJson = "[]"
                cachedSalaryAdjustments = emptyList()
                return emptyList()
            }
            val parsed = parseSalaryAdjustmentsJson(raw)
            cachedSalaryAdjustmentsJson = raw
            cachedSalaryAdjustments = parsed
            return parsed
        }
    }

    private fun parseSalaryAdjustmentsJson(raw: String): List<SalaryAdjustment> {
        return try {
            val arr = JSONArray(raw)
            val result = ArrayList<SalaryAdjustment>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val type = obj.optString("type").trim()
                val amount = obj.optDouble("amount", 0.0)
                val date = obj.optString("date").trim()
                if (id.isNotEmpty() && type.isNotEmpty() && amount > 0.0 && date.isNotEmpty()) {
                    result.add(
                        SalaryAdjustment(
                            id = id,
                            type = type,
                            amount = amount,
                            date = date,
                            note = obj.optString("note", "")
                        )
                    )
                }
            }
            result.sortedByDescending { it.date }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeSalaryAdjustments(list: List<SalaryAdjustment>): String {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("type", item.type)
                    put("amount", item.amount)
                    put("date", item.date)
                    if (item.note.isNotBlank()) put("note", item.note)
                }
            )
        }
        return arr.toString()
    }

    fun saveSalaryAdjustments(list: List<SalaryAdjustment>) {
        val json = serializeSalaryAdjustments(list)
        val sortedCopy = list.sortedByDescending { it.date }
        synchronized(cacheLock) {
            cachedSalaryAdjustments = sortedCopy
            cachedSalaryAdjustmentsJson = json
        }
        prefs.edit().putString(KEY_SALARY_ADJUSTMENTS, json).apply()
    }

    fun loadHideInsights(): Boolean {
        cachedHideInsights?.let { return it }
        synchronized(cacheLock) {
            cachedHideInsights?.let { return it }
            return prefs.getBoolean(KEY_HIDE_INSIGHTS, false).also { cachedHideInsights = it }
        }
    }

    fun saveHideInsights(hide: Boolean) {
        synchronized(cacheLock) {
            cachedHideInsights = hide
        }
        prefs.edit().putBoolean(KEY_HIDE_INSIGHTS, hide).apply()
    }

    fun exportBackupSnapshot(): SelfAttendanceBackupSnapshot {
        val settings = loadSettings()
        val days = loadDays()
        val daysJson = cachedDaysJson ?: serializeDays(days).also { cachedDaysJson = it }
        val quotas = loadLeaveQuotas()
        val quotasObj = JSONObject().apply {
            put("privileged", quotas.privileged)
            put("casual", quotas.casual)
            put("sick", quotas.sick)
            put("other", quotas.other)
        }
        val rules = loadSalaryRules()
        val rulesJson = cachedSalaryRulesJson ?: serializeSalaryRules(rules).also { cachedSalaryRulesJson = it }
        val adjustments = loadSalaryAdjustments()
        val adjJson = cachedSalaryAdjustmentsJson ?: serializeSalaryAdjustments(adjustments).also { cachedSalaryAdjustmentsJson = it }
        return SelfAttendanceBackupSnapshot(
            title = settings.title.trim().ifBlank { "Attendance" }.take(120),
            targetPercent = settings.targetPercent.coerceIn(1, 100),
            daysJson = daysJson,
            quotasJson = quotasObj.toString(),
            salaryRulesJson = rulesJson,
            salaryAdjustmentsJson = adjJson,
            hideInsights = loadHideInsights(),
            dayCount = days.size
        )
    }

    fun importBackupSnapshot(snapshot: SelfAttendanceBackupSnapshot) {
        saveSettings(
            SelfAttendanceSettings(
                title = snapshot.title.trim().ifBlank { "Attendance" },
                targetPercent = snapshot.targetPercent.coerceIn(1, 100)
            )
        )
        // Restore days
        try {
            val rawDays = snapshot.daysJson.ifBlank { "[]" }
            val parsedDays = parseDaysJson(rawDays)
            if (parsedDays.isNotEmpty() || rawDays == "[]") {
                saveDays(parsedDays)
            }
        } catch (_: Exception) {
            // Keep existing local days if cloud JSON is malformed
        }

        // Restore leave quotas
        try {
            val qObj = JSONObject(snapshot.quotasJson.ifBlank { "{}" })
            saveLeaveQuotas(
                LeaveBalanceQuotas(
                    privileged = qObj.optInt("privileged", 12).coerceAtLeast(0),
                    casual = qObj.optInt("casual", 12).coerceAtLeast(0),
                    sick = qObj.optInt("sick", 10).coerceAtLeast(0),
                    other = qObj.optInt("other", 5).coerceAtLeast(0)
                )
            )
        } catch (_: Exception) {
            // Ignore malformed quotas JSON
        }

        // Restore salary rules
        try {
            val rObj = JSONObject(snapshot.salaryRulesJson.ifBlank { "{}" })
            saveSalaryRules(
                SalaryRules(
                    payType = rObj.optString("payType", "MONTHLY").ifBlank { "MONTHLY" },
                    basePay = rObj.optDouble("basePay", 18000.0).coerceAtLeast(0.0),
                    otHourlyRate = rObj.optDouble("otHourlyRate", 100.0).coerceAtLeast(0.0),
                    paidLeave = rObj.optBoolean("paidLeave", true),
                    paidWeeklyOff = rObj.optBoolean("paidWeeklyOff", true),
                    paidHoliday = rObj.optBoolean("paidHoliday", true),
                    halfDayPercent = rObj.optInt("halfDayPercent", 50).coerceIn(0, 100),
                    lateRuleCount = rObj.optInt("lateRuleCount", 0).coerceAtLeast(0),
                    salaryCycleStartDay = rObj.optInt("salaryCycleStartDay", 1).coerceIn(1, 28)
                )
            )
        } catch (_: Exception) {
            // Ignore malformed salary rules JSON
        }

        // Restore salary adjustments
        try {
            val parsedAdjustments = parseSalaryAdjustmentsJson(snapshot.salaryAdjustmentsJson.ifBlank { "[]" })
            saveSalaryAdjustments(parsedAdjustments)
        } catch (_: Exception) {
            // Ignore malformed adjustments JSON
        }

        saveHideInsights(snapshot.hideInsights)
    }

    private data class SubjectMeta(
        val id: String,
        val title: String,
        val targetPercent: Int
    )

    private fun loadActiveSubjectIdLocked(): String {
        val cached = cachedActiveSubjectId
        if (!cached.isNullOrBlank()) return cached
        return (prefs.getString(KEY_ACTIVE_SUBJECT_ID, DEFAULT_SUBJECT_ID)
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_SUBJECT_ID).also {
            cachedActiveSubjectId = it
        }
    }

    private fun loadSubjectMetaLocked(): List<SubjectMeta> {
        cachedSubjectsMeta?.let { return it }
        val raw = prefs.getString(KEY_SUBJECTS_META, null)
        val parsed = if (!raw.isNullOrBlank()) {
            try {
                val arr = JSONArray(raw)
                val list = ArrayList<SubjectMeta>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val title = obj.optString("title").trim()
                    val target = obj.optInt("targetPercent", 81).coerceIn(1, 100)
                    if (id.isNotEmpty() && title.isNotEmpty()) {
                        list.add(SubjectMeta(id, title, target))
                    }
                }
                list
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
        val finalMeta = if (parsed.isEmpty()) {
            val activeId = loadActiveSubjectIdLocked()
            val curTitle = prefs.getString(KEY_TITLE, "Attendance")?.takeIf { it.isNotBlank() } ?: "Attendance"
            val curTarget = prefs.getInt(KEY_TARGET_PERCENT, 81).coerceIn(1, 100)
            val initial = listOf(SubjectMeta(activeId, curTitle, curTarget))
            saveSubjectMetaLocked(initial, commitNow = false)
            initial
        } else {
            parsed
        }
        cachedSubjectsMeta = finalMeta
        return finalMeta
    }

    private fun saveSubjectMetaLocked(metaList: List<SubjectMeta>, commitNow: Boolean) {
        val arr = JSONArray()
        metaList.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("title", m.title)
                    put("targetPercent", m.targetPercent.coerceIn(1, 100))
                }
            )
        }
        cachedSubjectsMeta = metaList
        val editor = prefs.edit().putString(KEY_SUBJECTS_META, arr.toString())
        if (commitNow) editor.commit() else editor.apply()
    }

    private fun serializeSubjectBlob(snapshot: SelfAttendanceBackupSnapshot): String {
        return JSONObject().apply {
            put("title", snapshot.title)
            put("targetPercent", snapshot.targetPercent)
            put("daysJson", snapshot.daysJson)
            put("quotasJson", snapshot.quotasJson)
            put("salaryRulesJson", snapshot.salaryRulesJson)
            put("salaryAdjustmentsJson", snapshot.salaryAdjustmentsJson)
            put("hideInsights", snapshot.hideInsights)
            put("dayCount", snapshot.dayCount)
        }.toString()
    }

    private fun parseSubjectBlob(raw: String, fallbackMeta: SubjectMeta): SelfAttendanceBackupSnapshot {
        return try {
            val obj = JSONObject(raw)
            val daysJson = obj.optString("daysJson", "[]").ifBlank { "[]" }
            SelfAttendanceBackupSnapshot(
                title = obj.optString("title", fallbackMeta.title).ifBlank { fallbackMeta.title },
                targetPercent = obj.optInt("targetPercent", fallbackMeta.targetPercent).coerceIn(1, 100),
                daysJson = daysJson,
                quotasJson = obj.optString("quotasJson", "{}").ifBlank { "{}" },
                salaryRulesJson = obj.optString("salaryRulesJson", "{}").ifBlank { "{}" },
                salaryAdjustmentsJson = obj.optString("salaryAdjustmentsJson", "[]").ifBlank { "[]" },
                hideInsights = obj.optBoolean("hideInsights", false),
                dayCount = obj.optInt("dayCount", 0).coerceAtLeast(0)
            )
        } catch (_: Exception) {
            SelfAttendanceBackupSnapshot(
                title = fallbackMeta.title,
                targetPercent = fallbackMeta.targetPercent
            )
        }
    }

    private fun persistActiveSubjectBlobLocked(activeId: String) {
        val currentSnapshot = exportBackupSnapshot()
        val blob = serializeSubjectBlob(currentSnapshot)
        prefs.edit().putString("$KEY_SUBJECT_BLOB_PREFIX$activeId", blob).commit()
    }

    private fun applySnapshotToPrimaryKeysLocked(snapshot: SelfAttendanceBackupSnapshot) {
        val safeTitle = snapshot.title.trim().ifBlank { "Attendance" }
        val safeTarget = snapshot.targetPercent.coerceIn(1, 100)
        val parsedDays = try {
            parseDaysJson(snapshot.daysJson.ifBlank { "[]" })
        } catch (_: Exception) {
            emptyMap()
        }
        val parsedQuotas = try {
            val qObj = JSONObject(snapshot.quotasJson.ifBlank { "{}" })
            LeaveBalanceQuotas(
                privileged = qObj.optInt("privileged", 12).coerceAtLeast(0),
                casual = qObj.optInt("casual", 12).coerceAtLeast(0),
                sick = qObj.optInt("sick", 10).coerceAtLeast(0),
                other = qObj.optInt("other", 5).coerceAtLeast(0)
            )
        } catch (_: Exception) {
            LeaveBalanceQuotas()
        }
        val parsedRules = try {
            val rObj = JSONObject(snapshot.salaryRulesJson.ifBlank { "{}" })
            SalaryRules(
                payType = rObj.optString("payType", "MONTHLY").ifBlank { "MONTHLY" },
                basePay = rObj.optDouble("basePay", 18000.0).coerceAtLeast(0.0),
                otHourlyRate = rObj.optDouble("otHourlyRate", 100.0).coerceAtLeast(0.0),
                paidLeave = rObj.optBoolean("paidLeave", true),
                paidWeeklyOff = rObj.optBoolean("paidWeeklyOff", true),
                paidHoliday = rObj.optBoolean("paidHoliday", true),
                halfDayPercent = rObj.optInt("halfDayPercent", 50).coerceIn(0, 100),
                lateRuleCount = rObj.optInt("lateRuleCount", 0).coerceAtLeast(0),
                salaryCycleStartDay = rObj.optInt("salaryCycleStartDay", 1).coerceIn(1, 28)
            )
        } catch (_: Exception) {
            SalaryRules()
        }
        val parsedAdjustments = try {
            parseSalaryAdjustmentsJson(snapshot.salaryAdjustmentsJson.ifBlank { "[]" })
        } catch (_: Exception) {
            emptyList()
        }

        val daysJson = serializeDays(parsedDays)
        val rulesJson = serializeSalaryRules(parsedRules)
        val adjJson = serializeSalaryAdjustments(parsedAdjustments)

        cachedSettings = SelfAttendanceSettings(title = safeTitle, targetPercent = safeTarget)
        cachedDays = HashMap(parsedDays)
        cachedDaysJson = daysJson
        cachedQuotas = parsedQuotas
        cachedSalaryRules = parsedRules
        cachedSalaryRulesJson = rulesJson
        cachedSalaryAdjustments = parsedAdjustments
        cachedSalaryAdjustmentsJson = adjJson
        cachedHideInsights = snapshot.hideInsights

        prefs.edit()
            .putString(KEY_TITLE, safeTitle)
            .putInt(KEY_TARGET_PERCENT, safeTarget)
            .putString(KEY_DAYS, daysJson)
            .putInt(KEY_QUOTA_PRIVILEGED, parsedQuotas.privileged)
            .putInt(KEY_QUOTA_CASUAL, parsedQuotas.casual)
            .putInt(KEY_QUOTA_SICK, parsedQuotas.sick)
            .putInt(KEY_QUOTA_OTHER, parsedQuotas.other)
            .putString(KEY_SALARY_RULES, rulesJson)
            .putString(KEY_SALARY_ADJUSTMENTS, adjJson)
            .putBoolean(KEY_HIDE_INSIGHTS, snapshot.hideInsights)
            .commit()
    }

    fun loadSubjects(): List<SelfAttendanceSubjectSummary> {
        synchronized(cacheLock) {
            val activeId = loadActiveSubjectIdLocked()
            val metaList = loadSubjectMetaLocked()
            val activeDaysCount = loadDays().size
            return metaList.map { meta ->
                val count = if (meta.id == activeId) {
                    activeDaysCount
                } else {
                    val rawBlob = prefs.getString("$KEY_SUBJECT_BLOB_PREFIX${meta.id}", null)
                    if (rawBlob.isNullOrBlank()) 0 else parseSubjectBlob(rawBlob, meta).dayCount
                }
                SelfAttendanceSubjectSummary(
                    id = meta.id,
                    title = meta.title,
                    targetPercent = meta.targetPercent,
                    dayCount = count,
                    isActive = meta.id == activeId
                )
            }
        }
    }

    fun addSubject(title: String, targetPercent: Int = 81): SelfAttendanceSubjectSummary {
        val cleanTitle = title.trim().ifBlank { "New Subject" }.take(60)
        val safeTarget = targetPercent.coerceIn(1, 100)
        val newId = "sub_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        synchronized(cacheLock) {
            val prevActiveId = loadActiveSubjectIdLocked()
            val metaList = loadSubjectMetaLocked().toMutableList()
            // Save current active subject data before switching
            persistActiveSubjectBlobLocked(prevActiveId)

            val newMeta = SubjectMeta(id = newId, title = cleanTitle, targetPercent = safeTarget)
            metaList.add(newMeta)
            saveSubjectMetaLocked(metaList, commitNow = true)

            cachedActiveSubjectId = newId
            prefs.edit().putString(KEY_ACTIVE_SUBJECT_ID, newId).commit()

            val emptySnapshot = SelfAttendanceBackupSnapshot(
                title = cleanTitle,
                targetPercent = safeTarget,
                daysJson = "[]",
                quotasJson = "{}",
                salaryRulesJson = "{}",
                salaryAdjustmentsJson = "[]",
                hideInsights = false,
                dayCount = 0
            )
            applySnapshotToPrimaryKeysLocked(emptySnapshot)
            prefs.edit().putString("$KEY_SUBJECT_BLOB_PREFIX$newId", serializeSubjectBlob(emptySnapshot)).commit()
            return SelfAttendanceSubjectSummary(
                id = newId,
                title = cleanTitle,
                targetPercent = safeTarget,
                dayCount = 0,
                isActive = true
            )
        }
    }

    fun switchSubject(subjectId: String): Boolean {
        synchronized(cacheLock) {
            val currentActiveId = loadActiveSubjectIdLocked()
            if (subjectId == currentActiveId) return false
            val metaList = loadSubjectMetaLocked()
            val targetMeta = metaList.firstOrNull { it.id == subjectId } ?: return false

            persistActiveSubjectBlobLocked(currentActiveId)

            val rawTargetBlob = prefs.getString("$KEY_SUBJECT_BLOB_PREFIX$subjectId", null)
            val targetSnapshot = if (!rawTargetBlob.isNullOrBlank()) {
                parseSubjectBlob(rawTargetBlob, targetMeta)
            } else {
                SelfAttendanceBackupSnapshot(
                    title = targetMeta.title,
                    targetPercent = targetMeta.targetPercent
                )
            }

            cachedActiveSubjectId = subjectId
            prefs.edit().putString(KEY_ACTIVE_SUBJECT_ID, subjectId).commit()
            applySnapshotToPrimaryKeysLocked(targetSnapshot)
            return true
        }
    }

    fun deleteSubject(subjectId: String): Boolean {
        synchronized(cacheLock) {
            val metaList = loadSubjectMetaLocked().toMutableList()
            if (metaList.size <= 1) return false
            val idx = metaList.indexOfFirst { it.id == subjectId }
            if (idx < 0) return false

            val currentActiveId = loadActiveSubjectIdLocked()
            metaList.removeAt(idx)
            saveSubjectMetaLocked(metaList, commitNow = true)
            prefs.edit().remove("$KEY_SUBJECT_BLOB_PREFIX$subjectId").commit()

            if (currentActiveId == subjectId) {
                val nextMeta = metaList.first()
                val rawNextBlob = prefs.getString("$KEY_SUBJECT_BLOB_PREFIX${nextMeta.id}", null)
                val nextSnapshot = if (!rawNextBlob.isNullOrBlank()) {
                    parseSubjectBlob(rawNextBlob, nextMeta)
                } else {
                    SelfAttendanceBackupSnapshot(
                        title = nextMeta.title,
                        targetPercent = nextMeta.targetPercent
                    )
                }
                cachedActiveSubjectId = nextMeta.id
                prefs.edit().putString(KEY_ACTIVE_SUBJECT_ID, nextMeta.id).commit()
                applySnapshotToPrimaryKeysLocked(nextSnapshot)
            }
            return true
        }
    }

    companion object {
        private const val PREFS_NAME = "bikash_self_attendance_v2"
        private const val DEFAULT_SUBJECT_ID = "default"
        private const val KEY_DAYS = "days_json"
        private const val KEY_TITLE = "subject_title"
        private const val KEY_TARGET_PERCENT = "target_percent"
        private const val KEY_QUOTA_PRIVILEGED = "quota_privileged"
        private const val KEY_QUOTA_CASUAL = "quota_casual"
        private const val KEY_QUOTA_SICK = "quota_sick"
        private const val KEY_QUOTA_OTHER = "quota_other"
        private const val KEY_SALARY_RULES = "salary_rules_json"
        private const val KEY_SALARY_ADJUSTMENTS = "salary_adjustments_json"
        private const val KEY_HIDE_INSIGHTS = "hide_insights"
        private const val KEY_SUBJECTS_META = "subjects_meta_json"
        private const val KEY_ACTIVE_SUBJECT_ID = "active_subject_id"
        private const val KEY_SUBJECT_BLOB_PREFIX = "subject_blob_"

        private val cacheLock = Any()
        @Volatile private var cachedDays: Map<String, SelfAttendanceDay>? = null
        @Volatile private var cachedDaysJson: String? = null
        @Volatile private var cachedSettings: SelfAttendanceSettings? = null
        @Volatile private var cachedQuotas: LeaveBalanceQuotas? = null
        @Volatile private var cachedSalaryRules: SalaryRules? = null
        @Volatile private var cachedSalaryRulesJson: String? = null
        @Volatile private var cachedSalaryAdjustments: List<SalaryAdjustment>? = null
        @Volatile private var cachedSalaryAdjustmentsJson: String? = null
        @Volatile private var cachedHideInsights: Boolean? = null
        @Volatile private var cachedSubjectsMeta: List<SubjectMeta>? = null
        @Volatile private var cachedActiveSubjectId: String? = null
    }
}

@Immutable
data class SelfAttendanceBackupSnapshot(
    val title: String = "Attendance",
    val targetPercent: Int = 81,
    val daysJson: String = "[]",
    val quotasJson: String = "{}",
    val salaryRulesJson: String = "{}",
    val salaryAdjustmentsJson: String = "[]",
    val hideInsights: Boolean = false,
    val dayCount: Int = 0
)
