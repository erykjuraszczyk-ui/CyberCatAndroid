package pl.cybercat.android.personality

import pl.cybercat.android.behavior.CatEmotion
import pl.cybercat.android.behavior.CatTouchZone
import pl.cybercat.android.pet.PetAction
import pl.cybercat.android.pet.PetState
import pl.cybercat.android.world.CatWorldMemoryEvent

/**
 * Game-facing personality values. These are deterministic character traits,
 * not claims that software has subjective feelings or consciousness.
 */
data class PersonalityProfile(
    val affection: Int = 45,
    val playfulness: Int = 50,
    val curiosity: Int = 55,
    val calmness: Int = 50,
    val independence: Int = 40,
    val interactions: Int = 0
) {
    fun normalized(): PersonalityProfile = copy(
        affection = affection.coerceIn(0, 100),
        playfulness = playfulness.coerceIn(0, 100),
        curiosity = curiosity.coerceIn(0, 100),
        calmness = calmness.coerceIn(0, 100),
        independence = independence.coerceIn(0, 100),
        interactions = interactions.coerceAtLeast(0)
    )
}

data class MemoryEvent(
    val action: PetAction,
    val occurredAtEpochMs: Long
)

data class PersonalitySnapshot(
    val profile: PersonalityProfile,
    val recentMemories: List<MemoryEvent>,
    val actionCounts: Map<PetAction, Int>,
    val touchZoneCounts: Map<CatTouchZone, Int> = emptyMap(),
    val worldMemories: List<CatWorldMemoryEvent> = emptyList()
) {
    val favoriteAction: PetAction?
        get() = PetAction.values()
            .filter { (actionCounts[it] ?: 0) > 0 }
            .maxByOrNull { actionCounts[it] ?: 0 }
}
