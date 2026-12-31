package pl.cybercat.android.personality

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.cybercat.android.behavior.CatTouchZone
import pl.cybercat.android.pet.PetAction

class CatHabitEngineTest {
    private val engine = CatHabitEngine()

    @Test fun repeatedAndRecentPlayCreatesAPlayPreference() {
        val snapshot = PersonalitySnapshot(
            profile = PersonalityProfile(interactions = 16),
            recentMemories = listOf(
                MemoryEvent(PetAction.PLAY, 16L),
                MemoryEvent(PetAction.PLAY, 15L),
                MemoryEvent(PetAction.PLAY, 14L),
                MemoryEvent(PetAction.PET, 13L)
            ),
            actionCounts = mapOf(
                PetAction.PET to 3,
                PetAction.SNACK to 1,
                PetAction.PLAY to 12,
                PetAction.REST to 0
            )
        )
        val profile = engine.evaluate(snapshot)
        assertEquals(PetAction.PLAY, profile.preferredAction)
        assertTrue(profile.confidence >= 18)
        assertEquals(16, profile.totalInteractions)
    }

    @Test fun balancedCareDoesNotInventAFavoriteAction() {
        val snapshot = PersonalitySnapshot(
            profile = PersonalityProfile(interactions = 16),
            recentMemories = emptyList(),
            actionCounts = PetAction.values().associateWith { 4 }
        )
        val profile = engine.evaluate(snapshot)
        assertNull(profile.preferredAction)
    }

    @Test fun touchZonePreferenceNeedsAtLeastThreeRecordedTouches() {
        val snapshot = PersonalitySnapshot(
            profile = PersonalityProfile(),
            recentMemories = emptyList(),
            actionCounts = emptyMap()
        )
        val early = engine.evaluate(snapshot, mapOf(CatTouchZone.HEAD to 2))
        val established = engine.evaluate(
            snapshot,
            mapOf(CatTouchZone.HEAD to 5, CatTouchZone.PAWS to 2)
        )
        assertNull(early.favoriteTouchZone)
        assertEquals(CatTouchZone.HEAD, established.favoriteTouchZone)
        assertEquals(7, established.touchZoneInteractions)
    }

    @Test fun summaryExplainsTheObservedCareAndTouchPatterns() {
        val snapshot = PersonalitySnapshot(
            profile = PersonalityProfile(interactions = 8),
            recentMemories = listOf(MemoryEvent(PetAction.PET, 10L)),
            actionCounts = mapOf(PetAction.PET to 8, PetAction.PLAY to 0, PetAction.REST to 0, PetAction.SNACK to 0)
        )
        val profile = engine.evaluate(snapshot, mapOf(CatTouchZone.HEAD to 4))
        val summary = profile.summary()
        assertTrue(summary.contains("głaskanie"))
        assertTrue(summary.contains("głowa"))
        assertNotNull(profile.favoriteTouchZone)
    }
}
