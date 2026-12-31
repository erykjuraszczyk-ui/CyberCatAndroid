package pl.cybercat.android.assistant

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import org.json.JSONArray
import org.json.JSONObject
import pl.cybercat.android.behavior.CatEmotion

interface AssistantProvider {
    fun respond(message: String, context: String, history: List<ConversationTurn> = emptyList()): String
}

object AssistantContextBuilder {
    fun build(
        petStatus: String,
        personalityStatus: String,
        detectedUserEmotion: CatEmotion? = null
    ): String {
        val allowedEmotions = CatEmotion.values().joinToString(", ") {
            "${it.name}=${it.labelPl}"
        }
        return """
            Jesteś Cyber Kotkiem — polskojęzycznym wirtualnym kotem i asystentem.
            Odpowiadaj naturalnie, konkretnie i z lekkim kocim charakterem.
            Nie twierdź, że masz świadomość, prawdziwe emocje ani fizyczne ciało.
            Nie twierdź, że wykonałeś akcję w Androidzie. Nie masz narzędzi do uruchamiania aplikacji.
            Polecenia telefonu obsługuje osobny, lokalny parser aplikacji.
            Informacje Tamagotchi traktuj jako stan gry, a nie dane o prawdziwym zwierzęciu.
            Dobieraj reakcję do tonu wiadomości i osobowości kotka.
            Odpowiadaj po polsku, zwykle w kilku zdaniach.
            Zwróć wyłącznie poprawny obiekt JSON o polach "reply" i "emotion".
            "reply" ma zawierać odpowiedź dla użytkownika.
            "emotion" musi być jednym z identyfikatorów z listy poniżej; bez własnych nazw.
            Nie umieszczaj poleceń, adresów URL ani kodu w polu emotion.

            DOSTĘPNE EMOCJE:
            $allowedEmotions
            Sygnał emocjonalny wykryty lokalnie dla bieżącej wiadomości:
            ${detectedUserEmotion?.name ?: "NONE"}

            AKTUALNY STAN TAMAGOTCHI:
            ${petStatus.take(1000)}

            PROFIL OSOBOWOŚCI:
            ${personalityStatus.take(1000)}
        """.trimIndent()
    }
}

class LocalOpenAiProvider(private val settings: AssistantModelSettings) : AssistantProvider {
    override fun respond(
        message: String,
        context: String,
        history: List<ConversationTurn>
    ): String {
        if (!settings.enabled) throw IOException("Połączenie lokalnego AI jest wyłączone.")
        if (!LocalModelEndpointValidator.isAllowed(settings.endpoint)) {
            throw IOException("Adres serwera nie przeszedł kontroli bezpieczeństwa.")
        }
        if (message.isBlank()) throw IOException("Wiadomość jest pusta.")

        val messages = JSONArray().put(JSONObject().put("role", "system").put("content", context))
        history.takeLast(ConversationMemoryCodec.MAX_TURNS).forEach { turn ->
            messages.put(JSONObject().put("role", "user").put("content", turn.user.take(ConversationMemoryCodec.MAX_USER_CHARS)))
            messages.put(JSONObject().put("role", "assistant").put("content", turn.assistant.take(ConversationMemoryCodec.MAX_ASSISTANT_CHARS)))
        }
        messages.put(JSONObject().put("role", "user").put("content", message.take(4000)))

        val payload = JSONObject()
            .put("model", settings.model).put("messages", messages)
            .put("temperature", 0.7).put("max_tokens", 450)
            .toString().toByteArray(StandardCharsets.UTF_8)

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
            if (status !in 200..299) throw IOException("Serwer lokalny zwrócił HTTP $status.")
            val responseBytes = connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_RESPONSE_BYTES) throw IOException("Odpowiedź modelu przekracza limit 256 KB.")
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
            val response = JSONObject(String(responseBytes, StandardCharsets.UTF_8))
            val content = response.getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").getString("content").trim()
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
        const val MAX_REPLY_CHARS = 3_000
    }
}
