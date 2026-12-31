package pl.cybercat.android.assistant

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class ConversationTurn(val user: String, val assistant: String)

class ConversationMemoryStore(context: Context) {
    private val preferences: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val turns = mutableListOf<ConversationTurn>()

    init {
        if (isPersistentMemoryEnabled()) {
            turns.addAll(ConversationMemoryCodec.decode(preferences.getString(KEY_TURNS, "").orEmpty()))
        }
    }

    @Synchronized
    fun isPersistentMemoryEnabled(): Boolean = preferences.getBoolean(KEY_ENABLED, false)

    @Synchronized
    fun recentTurns(): List<ConversationTurn> = turns.toList()

    @Synchronized
    fun recordTurn(user: String, assistant: String) {
        if (user.isBlank() || assistant.isBlank()) return
        turns.add(
            ConversationTurn(
                user.take(ConversationMemoryCodec.MAX_USER_CHARS),
                assistant.take(ConversationMemoryCodec.MAX_ASSISTANT_CHARS)
            )
        )
        while (turns.size > ConversationMemoryCodec.MAX_TURNS) turns.removeAt(0)
        persistIfEnabled()
    }

    @Synchronized
    fun setPersistentMemoryEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (enabled) persistIfEnabled()
        else preferences.edit().remove(KEY_TURNS).apply()
    }

    @Synchronized
    fun clear() {
        turns.clear()
        preferences.edit().remove(KEY_TURNS).apply()
    }

    private fun persistIfEnabled() {
        if (isPersistentMemoryEnabled()) {
            preferences.edit().putString(KEY_TURNS, ConversationMemoryCodec.encode(turns)).apply()
        }
    }

    private companion object {
        const val PREFERENCES = "cyber_cat_conversation_memory_v1"
        const val KEY_ENABLED = "enabled"
        const val KEY_TURNS = "turns"
    }
}

object ConversationMemoryCodec {
    const val MAX_TURNS = 8
    const val MAX_USER_CHARS = 1000
    const val MAX_ASSISTANT_CHARS = 1500

    fun encode(turns: List<ConversationTurn>): String {
        val array = JSONArray()
        turns.takeLast(MAX_TURNS).forEach { turn ->
            array.put(
                JSONObject()
                    .put("user", turn.user.take(MAX_USER_CHARS))
                    .put("assistant", turn.assistant.take(MAX_ASSISTANT_CHARS))
            )
        }
        return array.toString()
    }

    fun decode(raw: String): List<ConversationTurn> {
        if (raw.isBlank() || raw.length > 64 * 1024) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until minOf(array.length(), MAX_TURNS)).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val user = item.optString("user").take(MAX_USER_CHARS)
                val assistant = item.optString("assistant").take(MAX_ASSISTANT_CHARS)
                if (user.isBlank() || assistant.isBlank()) null else ConversationTurn(user, assistant)
            }
        }.getOrDefault(emptyList())
    }
}
