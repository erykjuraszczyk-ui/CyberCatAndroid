package pl.cybercat.android.personality

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.cybercat.android.behavior.CatEmotion
import pl.cybercat.android.pet.PetAction
import pl.cybercat.android.pet.PetState

class PersonalityEngineTest {
    private val engine = PersonalityEngine()

    @Test
    fun playBuildsPlayfulnessAndCuriosityGradually() {
        val start = PersonalityProfile()
        val next = engine.evolve(start, PetAction.PLAY)

        assertEquals(53, next.playfulness)
        assertEquals(57, next.curiosity)
        assertEquals(41, next.independence)
        assertEquals(1, next.interactions)
    }

    @Test
    fun personalityTraitsNeverExceedTheirBounds() {
        val start = PersonalityProfile(
            affection = 100,
            playfulness = 100,
            curiosity = 100,
            calmness = 100,
            independence = 100
        )

        val next = engine.evolve(start, PetAction.PET).normalized()
        assertEquals(100, next.affection)
        assertEquals(100, next.calmness)
        assertTrue(next.interactions >= 1)
    }

    @Test
    fun frequentPlayfulProfileChangesExpression() {
        val playful = PersonalityProfile(playfulness = 80)
        val ordinaryPet = PetState(energy = 90, happiness = 90)

        assertEquals(
            CatEmotion.EXCITEMENT,
            engine.emotionFor(PetAction.PLAY, playful, ordinaryPet)
        )
    }

    @Test
    fun lowEnergyOverridesTheActionExpression() {
        val energetic = PersonalityProfile(playfulness = 90)
        val tiredPet = PetState(energy = 15, happiness = 90)

        assertEquals(
            CatEmotion.SLEEPINESS,
            engine.emotionFor(PetAction.PLAY, energetic, tiredPet)
        )
    }

    @Test
    fun autonomousPlayChangesTraitWithoutCountingAsUserInteraction() {
        val start = PersonalityProfile(playfulness = 50, interactions = 12)
        val next = engine.evolveFromRoutine(
            start,
            pl.cybercat.android.behavior.CatRoutineBehavior.PLAY
        )
        assertEquals(51, next.playfulness)
        assertEquals(12, next.interactions)
    }

    @Test
    fun autonomousTraitsStayWithinBounds() {
        val start = PersonalityProfile(curiosity = 100, interactions = 5)
        val next = engine.evolveFromRoutine(
            start,
            pl.cybercat.android.behavior.CatRoutineBehavior.EXPLORE
        )
        assertEquals(100, next.curiosity)
        assertEquals(5, next.interactions)
    }

    @Test
    fun offlineProfileDoesNotChangeWithoutAnInteraction() {
        val profile = PersonalityProfile(
            affection = 62,
            playfulness = 71,
            curiosity = 58,
            calmness = 49,
            independence = 43,
            interactions = 18
        )

        assertEquals(profile, profile.normalized())
    }
}
