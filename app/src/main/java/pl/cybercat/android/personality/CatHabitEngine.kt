package pl.cybercat.android.personality

import pl.cybercat.android.behavior.CatTouchZone
import pl.cybercat.android.pet.PetAction
import kotlin.math.roundToInt

/** Derives stable care preferences from action counters and the recent local journal. */
data class CatHabitProfile(
    val actionScores: Map<PetAction, Int>,
    val preferredAction: PetAction?,
    val confidence: Int,
    val totalInteractions: Int,
    val favoriteTouchZone: CatTouchZone?,
    val touchZoneInteractions: Int
) {
    fun summary(): String {
        if (totalInteractions < 3) return "NAWYKI: Kotek dopiero poznaje Twój styl opieki."
        val preference = when (preferredAction) {
            PetAction.PET -> "najczęściej wybierasz głaskanie"
            PetAction.PLAY -> "najczęściej bawisz się z Kotkiem"
            PetAction.SNACK -> "często podajesz przekąski"
            PetAction.REST -> "dbasz o spokojny odpoczynek"
            null -> "opieka jest różnorodna"
        }
        val touch = favoriteTouchZone?.let { " Najczęściej dotykasz: ${it.polishLabel}." }.orEmpty()
        return "NAWYKI: $preference.$touch Pewność wzorca: $confidence/100."
    }
}

class CatHabitEngine {
    fun evaluate(
        snapshot: PersonalitySnapshot,
        touchZoneCounts: Map<CatTouchZone, Int> = snapshot.touchZoneCounts
    ): CatHabitProfile {
        val actions = PetAction.values().toList()
        val counts = actions.associateWith { (snapshot.actionCounts[it] ?: 0).coerceAtLeast(0) }
        val total = counts.values.sumOf { it.toLong() }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

        val recentWeights = actions.associateWith { 0.0 }.toMutableMap()
        snapshot.recentMemories.take(MAX_RECENT_EVENTS).forEachIndexed { index, event ->
            val weight = 1.0 - index * RECENCY_STEP
            recentWeights[event.action] = (recentWeights[event.action] ?: 0.0) + weight
        }
        val recentTotal = recentWeights.values.sum()

        val actionScores = actions.associateWith { action ->
            val lifetimeShare = if (total > 0) (counts[action] ?: 0).toDouble() / total else 0.0
            val recentShare = if (recentTotal > 0.0) (recentWeights[action] ?: 0.0) / recentTotal else 0.0
            val combined = when {
                total > 0 && recentTotal > 0 -> lifetimeShare * LIFETIME_WEIGHT + recentShare * RECENCY_WEIGHT
                total > 0 -> lifetimeShare
                recentTotal > 0 -> recentShare
                else -> 0.0
            }
            (combined * 100.0).roundToInt().coerceIn(0, 100)
        }

        val ranked = actions.sortedByDescending { actionScores[it] ?: 0 }
        val top = ranked.firstOrNull()
        val topScore = top?.let { actionScores[it] ?: 0 } ?: 0
        val secondScore = ranked.getOrNull(1)?.let { actionScores[it] ?: 0 } ?: 0
        val confidence = ((topScore - secondScore) * 1.5f +
            total.coerceAtMost(20) * 0.25f).roundToInt().coerceIn(0, 100)
        val preferred = top?.takeIf { total >= MIN_INTERACTIONS_FOR_PREFERENCE && confidence >= MIN_CONFIDENCE }

        val touchCounts = CatTouchZone.values().associateWith {
            (touchZoneCounts[it] ?: 0).coerceAtLeast(0)
        }
        val touchTotal = touchCounts.values.sum()
        val favoriteTouch = touchCounts.entries
            .maxByOrNull { it.value }
            ?.takeIf { touchTotal >= MIN_TOUCHES_FOR_PREFERENCE && it.value > 0 }
            ?.key

        return CatHabitProfile(
            actionScores = actionScores,
            preferredAction = preferred,
            confidence = confidence,
            totalInteractions = total,
            favoriteTouchZone = favoriteTouch,
            touchZoneInteractions = touchTotal
        )
    }

    private companion object {
        const val MAX_RECENT_EVENTS = 20
        const val RECENCY_STEP = 0.035
        const val LIFETIME_WEIGHT = 0.65
        const val RECENCY_WEIGHT = 0.35
        const val MIN_INTERACTIONS_FOR_PREFERENCE = 4
        const val MIN_TOUCHES_FOR_PREFERENCE = 3
        const val MIN_CONFIDENCE = 18
    }
}
