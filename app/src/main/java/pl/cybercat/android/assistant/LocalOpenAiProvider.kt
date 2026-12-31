package pl.cybercat.android.assistant

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import org.json.JSONArray
import org.json.JSONObject

interface AssistantProvider {
    fun respond(message: String, context: String): String
}

/** Context contains gameplay state and personality only, never previous chat turns. */
object AssistantContextBuilder {
    fun build(petStatus: String, personalityStatus: String): String =
        """
        Jesteś Cyber Kotkiem — polskojęzycznym, życzliwym wirtualnym kotem i asystentem.
        Odpowiadaj naturalnie, konkretnie i z lekkim kocim charakterem.
        Nie twierdź, że masz świadomość, prawdziwe emocje ani fizyczne ciało.
        Nie twierdź, że wykonałeś akcję w Androidzie. Nie masz narzędzi do uruchamiania aplikacji.
        Polecenia telefonu obsługuje osobny, lokalny parser aplikacji.
        Informacje Tamagotchi traktuj jako stan gry, a nie dane o prawdziwym zwierzęciu.
        Odpowiadaj po polsku, zwykle w kilku zdaniach.

        AKTUALNY STAN TAMAGOTCHI:
        ${petStatus.take(1000)}

        PROFIL OSOBOWOŚCI:
        ${personalityStatus.take(1000)}
        """.trimIndent()
}

/** OpenAI-compatible client for a user-hosted local inference server. */
class LocalOpenAiProvider(
    private val settings: AssistantModelSettings
) : AssistantProvider {

    override fun respond(message: String, context: String): String {
        if (!settings.enabled) throw IOException("Połączenie lokalnego AI jest wyłączone.")
        if (!LocalModelEndpointValidator.isAllowed(settings.endpoint)) {
            throw IOException("Adres serwera nie przeszedł kontroli bezpieczeństwa.")
        }
        if (message.isBlank()) throw IOException("Wiadomość jest pusta.")

        val payload = JSONObject()
            .put("model", settings.model)
            .put(
                "messages",
                JSONArray()
                    .put(JSONObject().put("role", "system").put("content", context))
                    .put(JSONObject().put("role", "user").put("content", message.take(4000)))
            )
            .put("temperature", 0.7)
            .put("max_tokens", 400)
            .toString()
            .toByteArray(StandardCharsets.UTF_8)

        val connection = (URL(settings.endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            useCaches = false
            instanceFollowRedirects = false
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }

        try {
            connection.outputStream.use { it.write(payload) }
            val status = connection.responseCode
            if (status !in 200..299) {
                throw IOException("Serwer lokalny zwrócił HTTP $status.")
            }

            val responseBytes = connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_RESPONSE_BYTES) {
                        throw IOException("Odpowiedź modelu przekracza limit 256 KB.")
                    }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
            val response = JSONObject(String(responseBytes, StandardCharsets.UTF_8))
            val content = response
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                .trim()
            if (content.isBlank()) throw IOException("Model zwrócił pustą odpowiedź.")
            return content.take(MAX_REPLY_CHARS)
        } catch (error: IOException) {
            throw error
        } catch (error: Exception) {
            throw IOException("Nieprawidłowa odpowiedź API modelu: ${error.message ?: "błąd formatu"}.", error)
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 8_000
        const val READ_TIMEOUT_MS = 25_000
        const val MAX_RESPONSE_BYTES = 256 * 1024
        const val MAX_REPLY_CHARS = 2_000
    }
}
