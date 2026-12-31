package pl.cybercat.android.assistant

import android.content.Context
import android.content.SharedPreferences
import java.net.URI

data class AssistantModelSettings(
    val endpoint: String = "",
    val model: String = "qwen2.5:3b",
    val enabled: Boolean = false
)

/**
 * Limits the optional model connection to a private IPv4 LAN or loopback.
 * Cleartext HTTP is accepted only for these literal private addresses.
 */
object LocalModelEndpointValidator {
    fun isAllowed(rawEndpoint: String): Boolean {
        if (rawEndpoint.isBlank() || rawEndpoint.length > 300) return false
        val uri = runCatching { URI(rawEndpoint.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "http" && scheme != "https") return false
        if (uri.rawUserInfo != null || uri.rawQuery != null || uri.rawFragment != null) return false
        if (uri.port !in -1..65535) return false
        if (uri.path != "/v1/chat/completions") return false

        val host = uri.host ?: return false
        if (host == "localhost") return true
        val octets = host.split(".")
        if (octets.size != 4) return false
        val parts = octets.map { it.toIntOrNull() ?: return false }
        if (parts.any { it !in 0..255 }) return false

        val first = parts[0]
        val second = parts[1]
        return first == 10 ||
            (first == 172 && second in 16..31) ||
            (first == 192 && second == 168) ||
            first == 127
    }
}

class AssistantSettingsStore(context: Context) {
    private val preferences: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun load(): AssistantModelSettings = AssistantModelSettings(
        endpoint = preferences.getString(KEY_ENDPOINT, "").orEmpty(),
        model = preferences.getString(KEY_MODEL, "qwen2.5:3b").orEmpty(),
        enabled = preferences.getBoolean(KEY_ENABLED, false)
    )

    fun save(endpoint: String, model: String, enabled: Boolean) {
        preferences.edit()
            .putString(KEY_ENDPOINT, endpoint.trim())
            .putString(KEY_MODEL, model.trim())
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }

    private companion object {
        const val PREFERENCES = "cyber_cat_assistant_v1"
        const val KEY_ENDPOINT = "model_endpoint"
        const val KEY_MODEL = "model_name"
        const val KEY_ENABLED = "model_enabled"
    }
}
