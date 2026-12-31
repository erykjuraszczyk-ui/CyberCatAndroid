package pl.cybercat.android.assistant

import java.text.Normalizer
import java.util.Locale
import pl.cybercat.android.pet.PetAction

/** Offline Polish command parser. Android intents are handled separately. */
object AssistantCommandParser {
    fun normalize(input: String): String =
        Normalizer.normalize(input.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace("ł", "l")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun parse(input: String): AssistantCommand {
        val text = normalize(input)
        if (text.isBlank()) return AssistantCommand.Unknown

        when {
            listOf("poglaszcz", "poglas").any(text::contains) ||
                text.contains("przytul kot") ->
                return AssistantCommand.Care(PetAction.PET)

            listOf("nakarm", "przekaska", "przekaske", "przekaski", "smaczek", "daj jedzenie", "jedzenie dla kota").any(text::contains) ->
                return AssistantCommand.Care(PetAction.SNACK)

            listOf("pobaw", "zabaw", "zagrajmy").any(text::contains) ->
                return AssistantCommand.Care(PetAction.PLAY)

            listOf("odpocznij", "odpoczynek", "odpoczac", "idz spac", "czas spac").any(text::contains) ->
                return AssistantCommand.Care(PetAction.REST)

            text.contains("status kotka") || text.contains("jak sie ma kot") ||
                text.contains("samopoczucie kota") ->
                return AssistantCommand.ShowPetStatus

            text.contains("youtube") ->
                return AssistantCommand.OpenYouTube

            text.contains("aparat") || text.contains("kamera") ->
                return AssistantCommand.OpenCamera

            text.contains("kalendarz") ->
                return AssistantCommand.OpenCalendar

            text.contains("ustawienia") || text == "ustaw telefon" ->
                return AssistantCommand.OpenSettings

            text.contains("przegladarke") || text.contains("internet") ->
                return AssistantCommand.OpenBrowser
        }

        parseTimer(text)?.let { return it }

        if (text == "czesc" || text.startsWith("czesc ") ||
            text == "hej" || text.startsWith("hej ") ||
            text.contains("dzien dobry") || text.contains("dobry wieczor")
        ) return AssistantCommand.Greeting

        if (text.contains("pomoc") || text.contains("co potrafisz") ||
            text.contains("dostepne polecenia")
        ) return AssistantCommand.Help

        return AssistantCommand.Unknown
    }

    private fun parseTimer(text: String): AssistantCommand.SetTimer? {
        if (!text.contains("minutnik") && !text.contains("timer")) return null

        val match = Regex(
            ".*(?:minutnik|timer)(?: na)?\\s+(\\d+)\\s*(sekundy?|sekund|s|minuty?|minut|m)?.*"
        ).matchEntire(text) ?: return null

        val amount = match.groupValues[1].toIntOrNull() ?: return null
        if (amount !in 1..1440) return null

        val unit = match.groupValues[2]
        val seconds = if (unit == "s" || unit.startsWith("sek")) amount else amount * 60
        return AssistantCommand.SetTimer(seconds.coerceIn(1, 86_400))
    }
}
