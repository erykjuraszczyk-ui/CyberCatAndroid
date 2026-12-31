package pl.cybercat.android.pet

import org.junit.Assert.assertEquals
import org.junit.Test

class PetEngineTest {

    @Test
    fun actionsUpdateOnlyExpectedNeedsAndClampValues() {
        val engine = PetEngine { 10_000L }
        val start = PetState(
            energy = 50,
            happiness = 50,
            curiosity = 50,
            satiety = 50,
            bond = 10,
            experience = 0,
            level = 1,
            lastUpdatedAtEpochMs = 10_000L
        )

        val petted = engine.apply(start, PetAction.PET)
        assertEquals(55, petted.happiness)
        assertEquals(12, petted.bond)
        assertEquals(2, petted.experience)

        val fed = engine.apply(start, PetAction.SNACK)
        assertEquals(68, fed.satiety)
        assertEquals(53, fed.happiness)

        val played = engine.apply(start, PetAction.PLAY)
        assertEquals(44, played.energy)
        assertEquals(60, played.happiness)
        assertEquals(58, played.curiosity)

        val rested = engine.apply(start, PetAction.REST)
        assertEquals(74, rested.energy)
    }

    @Test
    fun offlineDecayIsGentleAndBondDoesNotDecrease() {
        val engine = PetEngine()
        val start = PetState(
            energy = 80,
            happiness = 70,
            curiosity = 60,
            satiety = 90,
            bond = 42,
            lastUpdatedAtEpochMs = 1_000L
        )

        val afterTwoHours = engine.advanceTo(
            start,
            1_000L + 2L * PetEngine.HOUR_MS
        )

        assertEquals(78, afterTwoHours.energy)
        assertEquals(68, afterTwoHours.happiness)
        assertEquals(58, afterTwoHours.curiosity)
        assertEquals(86, afterTwoHours.satiety)
        assertEquals(42, afterTwoHours.bond)
    }

    @Test
    fun longAbsenceDoesNotDrainNeedsToZero() {
        val engine = PetEngine()
        val start = PetState(
            energy = 50,
            happiness = 50,
            curiosity = 50,
            satiety = 50,
            bond = 25,
            lastUpdatedAtEpochMs = 1_000L
        )

        val result = engine.advanceTo(
            start,
            1_000L + 500L * PetEngine.HOUR_MS
        )

        assertEquals(10, result.energy)
        assertEquals(10, result.happiness)
        assertEquals(10, result.curiosity)
        assertEquals(10, result.satiety)
        assertEquals(25, result.bond)
    }

    @Test
    fun experienceAdvancesLevelAtOneHundredXp() {
        val engine = PetEngine { 50_000L }
        val start = PetState(
            experience = 99,
            level = 1,
            lastUpdatedAtEpochMs = 50_000L
        )

        val result = engine.apply(start, PetAction.PET)
        assertEquals(101, result.experience)
        assertEquals(2, result.level)
    }
}
