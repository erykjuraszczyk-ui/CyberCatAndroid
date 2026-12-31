package pl.cybercat.android.assistant

import java.text.Normalizer
import java.util.Locale
import org.json.JSONObject
import pl.cybercat.android.behavior.CatEmotion

data class AssistantEmotionReply(val text: String, val emotion: CatEmotion)

object EmotionIntentClassifier {
    fun normalize(input: String): String =
        Normalizer.normalize(input.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace("ł", "l")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun classify(input: String): CatEmotion? {
        val text = normalize(input)
        if (text.isBlank()) return null
        return when {
            listOf("smutno", "smutny", "smutna", "przykro mi", "samotn", "placze").any(text::contains) -> CatEmotion.COMPASSION
            listOf("boje sie", "boje", "strach", "przeraz", "niepokoj", "lekam").any(text::contains) -> CatEmotion.TENDERNESS
            listOf("wkurz", "zlosc", "jestem zly", "jestem zla", "frustr", "denerwuje mnie").any(text::contains) -> CatEmotion.CALM
            listOf("ciesze sie", "szczesliw", "super", "udalo sie", "ale fajnie").any(text::contains) -> CatEmotion.JOY
            listOf("dziekuje", "dzieki", "wdziecz").any(text::contains) -> CatEmotion.GRATITUDE
            listOf("nudze sie", "nudno", "nuda").any(text::contains) -> CatEmotion.AMUSEMENT
            listOf("zmeczony", "zmeczona", "chce spac", "jestem senny").any(text::contains) -> CatEmotion.SLEEPINESS
            listOf("nie rozumiem", "nie wiem", "pogub", "to niejasne").any(text::contains) -> CatEmotion.CONFUSION
            listOf("ciekawi mnie", "zastanawiam sie", "jak dziala", "dlaczego").any(text::contains) -> CatEmotion.CURIOSITY
            listOf("zaskocz", "niespodziank").any(text::contains) -> CatEmotion.SURPRISE
            listOf("brawo", "jestem dumn", "udalo mi sie").any(text::contains) -> CatEmotion.PRIDE
            listOf("kocham", "to mile", "jestes fajny", "jestes fajna").any(text::contains) -> CatEmotion.TENDERNESS
            else -> null
        }
    }
}

object EmotionAwareReplyEngine {
    fun respond(message: String): AssistantEmotionReply? {
        val emotion = EmotionIntentClassifier.classify(message) ?: return null
        val reply = when (emotion) {
            CatEmotion.COMPASSION -> "Przykro mi, że masz trudniejszy moment. Mogę spokojnie potowarzyszyć Ci w rozmowie. Chcesz opowiedzieć, co się stało?"
            CatEmotion.TENDERNESS -> "Dzięki, że mi o tym mówisz. Zwolnijmy na chwilę i przejdźmy przez to krok po kroku."
            CatEmotion.CALM -> "Widzę, że to może być frustrujące. Zróbmy spokojny krok i ustalmy, co najbardziej przeszkadza."
            CatEmotion.JOY -> "Miau! To świetna wiadomość. Zapisuję ten moment w naszej kociej kronice!"
            CatEmotion.GRATITUDE -> "Nie ma za co! Wirtualne mruczenie i neonowy ukłon przyjęte."
            CatEmotion.AMUSEMENT -> "Nuda? Możemy wymyślić małą zagadkę albo kocią misję."
            CatEmotion.SLEEPINESS -> "Brzmi jak pora na spokojniejszy rytm. Ja przełączam się w tryb cichego mruczenia."
            CatEmotion.CONFUSION -> "Rozplączmy to razem. Napisz, który fragment jest najbardziej niejasny."
            CatEmotion.CURIOSITY -> "O, dobre pytanie! Jestem ciekaw, dokąd doprowadzi nas odpowiedź."
            CatEmotion.SURPRISE -> "Oho! Tego się nie spodziewałem. Opowiedz więcej!"
            CatEmotion.PRIDE -> "Dobra robota! To mały sukces wart odnotowania."
            else -> return null
        }
        return AssistantEmotionReply(reply, emotion)
    }
}

object ModelReplyParser {
    fun parse(raw: String, userMessage: String): AssistantEmotionReply {
        val fallbackEmotion = EmotionIntentClassifier.classify(userMessage) ?: CatEmotion.CURIOSITY
        val cleaned = raw.trim()
        val jsonText = if (cleaned.startsWith("{")) cleaned else {
            val start = cleaned.indexOf('{')
            val end = cleaned.lastIndexOf('}')
            if (start >= 0 && end > start) cleaned.substring(start, end + 1) else ""
        }

        if (jsonText.isNotBlank()) {
            val parsed = runCatching { JSONObject(jsonText) }.getOrNull()
            if (parsed != null) {
                val reply = parsed.optString("reply").trim()
                val emotionName = parsed.optString("emotion").trim()
                val emotion = CatEmotion.values().firstOrNull {
                    it.name.equals(emotionName, ignoreCase = true)
                } ?: fallbackEmotion
                if (reply.isNotBlank()) return AssistantEmotionReply(reply.take(2000), emotion)
            }
        }

        val safeText = cleaned.take(2000).ifBlank {
            "Miau. Spróbujmy jeszcze raz — nie otrzymałem czytelnej odpowiedzi."
        }
        return AssistantEmotionReply(safeText, fallbackEmotion)
    }
}
