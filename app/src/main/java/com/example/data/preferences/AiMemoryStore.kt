package com.example.data.preferences

import android.content.Context
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

data class AiChatTurn(
    val isUser: Boolean,
    val text: String,
    val emotion: String = "warm",
    val actionBadge: String? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class AiMemorySnapshot(
    val history: List<AiChatTurn> = emptyList(),
    val learnedFacts: List<String> = emptyList(),
    val recentMood: String = "warm"
)

@Immutable
data class AiMemoryBackupSnapshot(
    val historyJson: String = "[]",
    val learnedFactsJson: String = "[]",
    val recentMood: String = "warm"
)

class AiMemoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("bikash_ai_memory_prefs", Context.MODE_PRIVATE)

    fun load(): AiMemorySnapshot {
        cachedSnapshot?.let { return it }
        synchronized(cacheLock) {
            cachedSnapshot?.let { return it }
            val history = parseHistory(prefs.getString(KEY_HISTORY, null))
            val facts = parseFacts(prefs.getString(KEY_LEARNED_FACTS, null))
            val mood = prefs.getString(KEY_RECENT_MOOD, "warm") ?: "warm"
            return AiMemorySnapshot(
                history = history,
                learnedFacts = facts,
                recentMood = mood
            ).also { cachedSnapshot = it }
        }
    }

    fun saveHistory(history: List<AiChatTurn>, mood: String? = null) {
        val trimmed = history.takeLast(MAX_HISTORY_TURNS)
        val arr = JSONArray()
        trimmed.forEach { turn ->
            arr.put(
                JSONObject().apply {
                    put("isUser", turn.isUser)
                    put("text", turn.text)
                    put("emotion", turn.emotion)
                    if (!turn.actionBadge.isNullOrBlank()) {
                        put("actionBadge", turn.actionBadge)
                    }
                    put("ts", turn.timestampMillis)
                }
            )
        }
        synchronized(cacheLock) {
            val base = cachedSnapshot ?: AiMemorySnapshot()
            cachedSnapshot = base.copy(
                history = trimmed,
                recentMood = mood?.takeIf { it.isNotBlank() } ?: base.recentMood
            )
        }
        val editor = prefs.edit().putString(KEY_HISTORY, arr.toString())
        if (!mood.isNullOrBlank()) {
            editor.putString(KEY_RECENT_MOOD, mood)
        }
        editor.apply()
    }

    fun mergeLearnedFacts(existing: List<String>, newlyLearned: List<String>): List<String> {
        if (newlyLearned.isEmpty()) return existing
        val merged = existing.toMutableList()
        for (raw in newlyLearned) {
            val clean = raw.trim()
            if (clean.length < 3) continue
            val alreadyExists = merged.any { it.equals(clean, ignoreCase = true) }
            if (!alreadyExists) {
                merged.add(clean)
            }
        }
        val capped = merged.takeLast(MAX_LEARNED_FACTS)
        saveFacts(capped)
        return capped
    }

    fun removeFact(existing: List<String>, targetFact: String): List<String> {
        val updated = existing.filterNot { it == targetFact }
        saveFacts(updated)
        return updated
    }

    fun clearAll() {
        synchronized(cacheLock) {
            cachedSnapshot = AiMemorySnapshot()
        }
        prefs.edit()
            .remove(KEY_HISTORY)
            .remove(KEY_LEARNED_FACTS)
            .putString(KEY_RECENT_MOOD, "warm")
            .apply()
    }

    fun exportBackupSnapshot(): AiMemoryBackupSnapshot {
        val snap = load()
        val historyArr = JSONArray()
        snap.history.takeLast(MAX_HISTORY_TURNS).forEach { turn ->
            historyArr.put(
                JSONObject().apply {
                    put("isUser", turn.isUser)
                    put("text", turn.text)
                    put("emotion", turn.emotion)
                    if (!turn.actionBadge.isNullOrBlank()) put("actionBadge", turn.actionBadge)
                    put("ts", turn.timestampMillis)
                }
            )
        }
        val factsArr = JSONArray()
        snap.learnedFacts.takeLast(MAX_LEARNED_FACTS).forEach { factsArr.put(it) }
        return AiMemoryBackupSnapshot(
            historyJson = historyArr.toString(),
            learnedFactsJson = factsArr.toString(),
            recentMood = snap.recentMood.ifBlank { "warm" }.take(40)
        )
    }

    fun importBackupSnapshot(snapshot: AiMemoryBackupSnapshot): AiMemorySnapshot {
        val history = parseHistory(snapshot.historyJson).takeLast(MAX_HISTORY_TURNS)
        val facts = parseFacts(snapshot.learnedFactsJson).takeLast(MAX_LEARNED_FACTS)
        val mood = snapshot.recentMood.trim().ifBlank { "warm" }.take(40)
        saveHistory(history, mood)
        saveFacts(facts)
        return load()
    }

    private fun saveFacts(facts: List<String>) {
        val arr = JSONArray()
        facts.forEach { arr.put(it) }
        synchronized(cacheLock) {
            val base = cachedSnapshot ?: AiMemorySnapshot()
            cachedSnapshot = base.copy(learnedFacts = facts)
        }
        prefs.edit().putString(KEY_LEARNED_FACTS, arr.toString()).apply()
    }

    private fun parseHistory(json: String?): List<AiChatTurn> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val text = obj.optString("text").trim()
                    if (text.isNotEmpty()) {
                        add(
                            AiChatTurn(
                                isUser = obj.optBoolean("isUser", false),
                                text = text,
                                emotion = obj.optString("emotion", "warm").ifBlank { "warm" },
                                actionBadge = obj.optString("actionBadge").takeIf { it.isNotBlank() },
                                timestampMillis = obj.optLong("ts", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseFacts(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val KEY_HISTORY = "ai_chat_history_v2"
        private const val KEY_LEARNED_FACTS = "ai_learned_facts_v2"
        private const val KEY_RECENT_MOOD = "ai_recent_mood_v2"
        private const val MAX_HISTORY_TURNS = 48
        private const val MAX_LEARNED_FACTS = 30

        private val cacheLock = Any()
        @Volatile private var cachedSnapshot: AiMemorySnapshot? = null
    }
}
