package pl.cybercat.android.behavior

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CatRoutineEngineTest {
    private fun context(
        hour: Int = 12,
        inactivity: Long = 120_000L,
        energy: Int = 80,
        happiness: Int = 80,
        playfulness: Int = 50,
        curiosity: Int = 50,
        calmness: Int = 50,
        affection: Int = 50,
        independence: Int = 40
    ) = CatRoutineContext(
        hour, inactivity, energy, happiness, curiosity,
        affection, playfulness, calmness, independence
    )

    @Test
    fun waitsUntilTheCatHasBeenLeftAloneForLongEnough() {
        val engine = CatRoutineEngine(Random(1))
        assertNull(engine.decide(10_000L, context(inactivity = 30_000L)))
        assertTrue(engine.decide(11_000L, context(inactivity = 120_000L)) != null)
    }

    @Test
    fun lowEnergyAndNightPreferRest() {
        val tired = CatRoutineEngine(Random(2))
        assertEquals(
            CatRoutineBehavior.REST,
            tired.decide(100_000L, context(energy = 15, hour = 14))
        )

        val night = CatRoutineEngine(Random(3))
        assertEquals(
            CatRoutineBehavior.NAP,
            night.decide(100_000L, context(hour = 2))
        )
    }

    @Test
    fun playfulPersonalityCanTriggerPlayRoutine() {
        val engine = CatRoutineEngine(Random(5))
        assertEquals(
            CatRoutineBehavior.PLAY,
            engine.decide(100_000L, context(playfulness = 100))
        )
    }

    @Test
    fun decisionsRespectCooldown() {
        val engine = CatRoutineEngine(Random(7))
        assertTrue(engine.decide(100_000L, context()) != null)
        assertNull(engine.decide(110_000L, context()))
    }

    @Test
    fun resetsCooldownAfterDirectInteraction() {
        val engine = CatRoutineEngine(Random(8))
        assertTrue(engine.decide(100_000L, context()) != null)
        engine.resetCooldown(105_000L)
        assertNull(engine.decide(106_000L, context()))
    }

    @Test
    fun learnedPlayPreferenceCanShapeAutonomousRoutine() {
        val engine = CatRoutineEngine(Random(12))
        val learned = context(playfulness = 35, energy = 85).copy(
            preferredAction = pl.cybercat.android.pet.PetAction.PLAY,
            habitConfidence = 80
        )
        assertEquals(CatRoutineBehavior.PLAY, engine.decide(100_000L, learned))
    }

    @Test
    fun learnedPetPreferenceCanShapeGreetingRoutine() {
        val engine = CatRoutineEngine(Random(13))
        val learned = context(affection = 35).copy(
            preferredAction = pl.cybercat.android.pet.PetAction.PET,
            habitConfidence = 65
        )
        assertEquals(CatRoutineBehavior.GREET, engine.decide(100_000L, learned))
    }

    @Test
    fun weakHabitConfidenceDoesNotOverrideOrdinaryRoutineSelection() {
        val engine = CatRoutineEngine(Random(14))
        val weak = context(playfulness = 35, curiosity = 50).copy(
            preferredAction = pl.cybercat.android.pet.PetAction.PLAY,
            habitConfidence = 10
        )
        assertEquals(CatRoutineBehavior.EXPLORE, engine.decide(100_000L, weak))
    }

}
