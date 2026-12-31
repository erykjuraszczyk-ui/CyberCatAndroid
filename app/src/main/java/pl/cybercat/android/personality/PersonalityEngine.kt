package pl.cybercat.android.personality

import pl.cybercat.android.behavior.CatEmotion
import pl.cybercat.android.behavior.CatRoutineBehavior
import pl.cybercat.android.pet.PetAction
import pl.cybercat.android.pet.PetState

/**
 * Deterministic personality evolution and expression selection.
 * Repeated interaction shapes traits gradually and within fixed bounds.
 */
class PersonalityEngine {

    fun evolve(profile: PersonalityProfile, action: PetAction): PersonalityProfile {
        val current = profile.normalized()
        val updated = when (action) {
            PetAction.PET -> current.copy(
                affection = current.affection + 2,
                calmness = current.calmness + 1
            )
            PetAction.SNACK -> current.copy(
                affection = current.affection + 1,
                curiosity = current.curiosity + 1
            )
            PetAction.PLAY -> current.copy(
                playfulness = current.playfulness + 3,
                curiosity = current.curiosity + 2,
                independence = current.independence + 1
            )
            PetAction.REST -> current.copy(
                calmness = current.calmness + 3,
                independence = current.independence + 1
            )
        }
        return updated.copy(interactions = current.interactions + 1).normalized()
    }

    fun evolveFromRoutine(
        profile: PersonalityProfile,
        behavior: CatRoutineBehavior
    ): PersonalityProfile {
        val current = profile.normalized()
        val updated = when (behavior) {
            CatRoutineBehavior.GREET -> current.copy(affection = current.affection + 1)
            CatRoutineBehavior.EXPLORE -> current.copy(curiosity = current.curiosity + 1)
            CatRoutineBehavior.PLAY -> current.copy(playfulness = current.playfulness + 1)
            CatRoutineBehavior.GROOM,
            CatRoutineBehavior.REST,
            CatRoutineBehavior.NAP -> current.copy(calmness = current.calmness + 1)
            CatRoutineBehavior.WATCH -> current.copy(independence = current.independence + 1)
        }
        // Autonomous events shape traits but do not count as user interactions.
        return updated.normalized()
    }

    fun emotionFor(
        action: PetAction,
        profile: PersonalityProfile,
        pet: PetState
    ): CatEmotion {
        val traits = profile.normalized()
        val state = pet.normalized()

        if (state.energy <= 20) return CatEmotion.SLEEPINESS
        if (state.happiness <= 25) return CatEmotion.SADNESS

        return when (action) {
            PetAction.PET ->
                if (traits.affection >= 70) CatEmotion.LOVE else CatEmotion.GRATITUDE
            PetAction.SNACK ->
                if (traits.curiosity >= 70) CatEmotion.AMAZEMENT else CatEmotion.JOY
            PetAction.PLAY ->
                if (traits.playfulness >= 65) CatEmotion.EXCITEMENT else CatEmotion.AMUSEMENT
            PetAction.REST ->
                if (traits.calmness >= 65) CatEmotion.RELIEF else CatEmotion.CALM
        }
    }

    fun idleEmotion(profile: PersonalityProfile, pet: PetState): CatEmotion {
        val traits = profile.normalized()
        val state = pet.normalized()
        return when {
            state.energy <= 20 -> CatEmotion.SLEEPINESS
            state.happiness <= 25 -> CatEmotion.SADNESS
            traits.curiosity >= 75 -> CatEmotion.CURIOSITY
            traits.playfulness >= 75 -> CatEmotion.MISCHIEF
            traits.calmness >= 75 -> CatEmotion.CALM
            else -> CatEmotion.CURIOSITY
        }
    }
}
