package pl.cybercat.android.personality

import pl.cybercat.android.pet.PetAction
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PersonalityStatusFormatter {

    fun profileText(snapshot: PersonalitySnapshot): String {
        val profile = snapshot.profile
        val traits = listOf(
            "Czułość" to profile.affection,
            "Figlarność" to profile.playfulness,
            "Ciekawość" to profile.curiosity,
            "Spokój" to profile.calmness,
            "Niezależność" to profile.independence
        )
        val dominant = traits.sortedByDescending { it.second }.take(2)
            .joinToString(" • ") { it.first }

        val favorite = snapshot.favoriteAction?.let(::actionLabel) ?: "Jeszcze nie wybrano"
        return buildString {
            appendLine("OSOBOWOŚĆ: $dominant")
            appendLine("Czułość ${profile.affection}  •  Figlarność ${profile.playfulness}")
            appendLine("Ciekawość ${profile.curiosity}  •  Spokój ${profile.calmness}")
            appendLine("Niezależność ${profile.independence}")
            appendLine("Interakcje: ${profile.interactions}")
            append("Ulubiona aktywność: $favorite")
        }
    }

    fun memoryText(snapshot: PersonalitySnapshot, limit: Int = 6): String {
        if (snapshot.recentMemories.isEmpty()) {
            return "PAMIĘĆ\nKotek jeszcze nie ma wspólnych wspomnień. Zacznijcie od zabawy lub głaskania."
        }

        val dateFormat = SimpleDateFormat("dd.MM HH:mm", Locale("pl", "PL"))
        return buildString {
            appendLine("OSTATNIE WSPOMNIENIA")
            snapshot.recentMemories.take(limit).forEach { event ->
                appendLine("${dateFormat.format(Date(event.occurredAtEpochMs))} • ${actionLabel(event.action)}")
            }
        }.trimEnd()
    }

    private fun actionLabel(action: PetAction): String = when (action) {
        PetAction.PET -> "Głaskanie"
        PetAction.SNACK -> "Wirtualna przekąska"
        PetAction.PLAY -> "Zabawa"
        PetAction.REST -> "Odpoczynek"
    }
}
