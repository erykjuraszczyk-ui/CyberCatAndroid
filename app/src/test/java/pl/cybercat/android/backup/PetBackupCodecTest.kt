package pl.cybercat.android.backup

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import pl.cybercat.android.behavior.CatTouchZone
import pl.cybercat.android.personality.MemoryEvent
import pl.cybercat.android.personality.PersonalityProfile
import pl.cybercat.android.personality.PersonalitySnapshot
import pl.cybercat.android.pet.PetAction
import pl.cybercat.android.pet.PetState
import pl.cybercat.android.world.CatWorldEventType
import pl.cybercat.android.world.CatWorldMemoryEvent

class PetBackupCodecTest {
    @Test
    fun roundTripsPetPersonalityTouchZonesAndWorldMemory() {
        val source = PetBackupSnapshot(
            PetState(
                energy = 70, happiness = 81, curiosity = 63, satiety = 55,
                bond = 42, experience = 123, level = 2, lastUpdatedAtEpochMs = 123456L
            ),
            PersonalitySnapshot(
                PersonalityProfile(
                    affection = 60, playfulness = 70, curiosity = 80,
                    calmness = 45, independence = 35, interactions = 12
                ),
                listOf(MemoryEvent(PetAction.PLAY, 123L), MemoryEvent(PetAction.PET, 456L)),
                mapOf(PetAction.PLAY to 3, PetAction.PET to 4, PetAction.SNACK to 2, PetAction.REST to 1),
                CatTouchZone.values().associateWith { zone ->
                    when (zone) {
                        CatTouchZone.HEAD -> 6
                        CatTouchZone.TAIL -> 2
                        else -> 0
                    }
                },
                listOf(
                    CatWorldMemoryEvent(CatWorldEventType.CAUGHT_STAR, 789L),
                    CatWorldMemoryEvent(CatWorldEventType.FOUND_FLOWER, 790L)
                )
            )
        )
        val restored = PetBackupCodec.decode(PetBackupCodec.encode(source, 999L))
        assertEquals(source.petState, restored.petState)
        assertEquals(source.personality.profile, restored.personality.profile)
        assertEquals(source.personality.recentMemories, restored.personality.recentMemories)
        assertEquals(source.personality.actionCounts, restored.personality.actionCounts)
        assertEquals(source.personality.touchZoneCounts, restored.personality.touchZoneCounts)
        assertEquals(source.personality.worldMemories, restored.personality.worldMemories)
    }

    @Test
    fun acceptsVersionOneAndTwoBackups() {
        val source = PetBackupSnapshot(
            PetState(),
            PersonalitySnapshot(PersonalityProfile(), emptyList(), emptyMap())
        )
        val versionOne = JSONObject(PetBackupCodec.encode(source)).apply {
            put("version", 1)
            getJSONObject("personality").remove("touchZoneCounts")
            getJSONObject("personality").remove("worldMemories")
        }.toString()
        val restoredV1 = PetBackupCodec.decode(versionOne)
        assertTrue(restoredV1.personality.touchZoneCounts.values.all { it == 0 })
        assertTrue(restoredV1.personality.worldMemories.isEmpty())

        val versionTwo = JSONObject(PetBackupCodec.encode(source)).apply {
            put("version", 2)
            getJSONObject("personality").remove("worldMemories")
        }.toString()
        val restoredV2 = PetBackupCodec.decode(versionTwo)
        assertEquals(source.personality.touchZoneCounts, restoredV2.personality.touchZoneCounts)
        assertTrue(restoredV2.personality.worldMemories.isEmpty())
    }

    @Test
    fun rejectsUnknownFormatAndOutOfRangePetValues() {
        runCatching { PetBackupCodec.decode("""{"format":"other","version":1}""") }
            .onSuccess { fail("Expected invalid backup format to be rejected") }
        val invalid = JSONObject(PetBackupCodec.encode(
            PetBackupSnapshot(PetState(), PersonalitySnapshot(PersonalityProfile(), emptyList(), emptyMap()))
        )).apply {
            getJSONObject("pet").put("energy", 1000)
        }.toString()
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

    @Test
    fun rejectsOutOfRangeTouchZoneHistory() {
        val source = PetBackupSnapshot(
            PetState(),
            PersonalitySnapshot(PersonalityProfile(), emptyList(), emptyMap())
        )
        val invalid = JSONObject(PetBackupCodec.encode(source)).apply {
            getJSONObject("personality").getJSONObject("touchZoneCounts")
                .put(CatTouchZone.HEAD.name, -1)
        }.toString()
        runCatching { PetBackupCodec.decode(invalid) }
            .onSuccess { fail("Expected invalid touch-zone history to be rejected") }
    }

    @Test
    fun rejectsUnknownWorldMemoryTypesAndNegativeTimestamps() {
        val source = PetBackupSnapshot(
            PetState(),
            PersonalitySnapshot(PersonalityProfile(), emptyList(), emptyMap())
        )
        val invalidType = JSONObject(PetBackupCodec.encode(source)).apply {
            getJSONObject("personality").getJSONArray("worldMemories")
                .put(JSONObject().put("type", "UNKNOWN").put("occurredAtEpochMs", 1L))
        }.toString()
        runCatching { PetBackupCodec.decode(invalidType) }
            .onSuccess { fail("Expected unknown world event to be rejected") }

        val invalidTimestamp = JSONObject(PetBackupCodec.encode(source)).apply {
            getJSONObject("personality").getJSONArray("worldMemories")
                .put(JSONObject().put("type", "CAUGHT_STAR").put("occurredAtEpochMs", -1L))
        }.toString()
        runCatching { PetBackupCodec.decode(invalidTimestamp) }
            .onSuccess { fail("Expected negative world event timestamp to be rejected") }
    }
}
