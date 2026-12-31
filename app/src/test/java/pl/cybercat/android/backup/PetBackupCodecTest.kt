package pl.cybercat.android.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import pl.cybercat.android.personality.MemoryEvent
import pl.cybercat.android.personality.PersonalityProfile
import pl.cybercat.android.personality.PersonalitySnapshot
import pl.cybercat.android.pet.PetAction
import pl.cybercat.android.pet.PetState

class PetBackupCodecTest {
    @Test
    fun roundTripsPetAndPersonalityState() {
        val source = PetBackupSnapshot(
            PetState(energy=70,happiness=81,curiosity=63,satiety=55,bond=42,experience=123,level=2,lastUpdatedAtEpochMs=123456L),
            PersonalitySnapshot(
                PersonalityProfile(affection=60,playfulness=70,curiosity=80,calmness=45,independence=35,interactions=12),
                listOf(MemoryEvent(PetAction.PLAY, 123L), MemoryEvent(PetAction.PET, 456L)),
                mapOf(PetAction.PLAY to 3, PetAction.PET to 4, PetAction.SNACK to 2, PetAction.REST to 1)
            )
        )
        val restored = PetBackupCodec.decode(PetBackupCodec.encode(source, 999L))
        assertEquals(source.petState, restored.petState)
        assertEquals(source.personality.profile, restored.personality.profile)
        assertEquals(source.personality.recentMemories, restored.personality.recentMemories)
        assertEquals(source.personality.actionCounts, restored.personality.actionCounts)
    }

    @Test
    fun rejectsUnknownFormatAndOutOfRangeValues() {
        runCatching { PetBackupCodec.decode("""{"format":"other","version":1}""") }
            .onSuccess { fail("Expected invalid backup format to be rejected") }
        val invalid = PetBackupCodec.encode(
            PetBackupSnapshot(PetState(), PersonalitySnapshot(PersonalityProfile(), emptyList(), emptyMap()))
        ).replace("\"energy\": 85", "\"energy\": 1000")
        runCatching { PetBackupCodec.decode(invalid) }
            .onSuccess { fail("Expected invalid pet value to be rejected") }
    }

    @Test
    fun rejectsOversizedInput() {
        val error = runCatching {
            PetBackupCodec.decode("x".repeat(PetBackupCodec.MAX_BACKUP_BYTES + 1))
        }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }
}
