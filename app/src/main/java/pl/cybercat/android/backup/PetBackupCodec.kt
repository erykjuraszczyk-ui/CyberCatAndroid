package pl.cybercat.android.backup

import org.json.JSONArray
import org.json.JSONObject
import pl.cybercat.android.behavior.CatTouchZone
import pl.cybercat.android.world.CatWorldEventType
import pl.cybercat.android.world.CatWorldMemoryEvent
import pl.cybercat.android.personality.MemoryEvent
import pl.cybercat.android.personality.PersonalityProfile
import pl.cybercat.android.personality.PersonalitySnapshot
import pl.cybercat.android.pet.PetAction
import pl.cybercat.android.pet.PetState

data class PetBackupSnapshot(val petState: PetState, val personality: PersonalitySnapshot)

object PetBackupCodec {
    private const val FORMAT = "cyber-cat-backup"
    private const val VERSION = 3
    private const val LEGACY_VERSION = 1
    private const val MAX_TOUCH_ZONE_COUNT = 1_000_000
    const val MAX_BACKUP_BYTES = 128 * 1024

    fun encode(snapshot: PetBackupSnapshot, createdAtEpochMs: Long = System.currentTimeMillis()): String {
        val pet = snapshot.petState.normalized()
        val profile = snapshot.personality.profile.normalized()
        val counts = JSONObject()
        PetAction.values().forEach { action ->
            counts.put(action.name, (snapshot.personality.actionCounts[action] ?: 0).coerceAtLeast(0))
        }
        val memories = JSONArray()
        snapshot.personality.recentMemories.take(20).forEach { event ->
            memories.put(
                JSONObject().put("action", event.action.name)
                    .put("occurredAtEpochMs", event.occurredAtEpochMs.coerceAtLeast(0L))
            )
        }
        val touchCounts = JSONObject()
        CatTouchZone.values().forEach { zone ->
            touchCounts.put(
                zone.name,
                (snapshot.personality.touchZoneCounts[zone] ?: 0).coerceIn(0, MAX_TOUCH_ZONE_COUNT)
            )
        }
        val worldMemories = JSONArray()
        snapshot.personality.worldMemories.take(20).forEach { event ->
            worldMemories.put(
                JSONObject().put("type", event.type.name)
                    .put("occurredAtEpochMs", event.occurredAtEpochMs.coerceAtLeast(0L))
            )
        }
        val petJson = JSONObject()
            .put("energy", pet.energy).put("happiness", pet.happiness)
            .put("curiosity", pet.curiosity).put("satiety", pet.satiety)
            .put("bond", pet.bond).put("experience", pet.experience)
            .put("level", pet.level).put("lastUpdatedAtEpochMs", pet.lastUpdatedAtEpochMs.coerceAtLeast(0L))
        val personalityJson = JSONObject()
            .put("affection", profile.affection).put("playfulness", profile.playfulness)
            .put("curiosity", profile.curiosity).put("calmness", profile.calmness)
            .put("independence", profile.independence).put("interactions", profile.interactions)
            .put("actionCounts", counts).put("recentMemories", memories)
            .put("touchZoneCounts", touchCounts)
            .put("worldMemories", worldMemories)

        return JSONObject().put("format", FORMAT).put("version", VERSION)
            .put("createdAtEpochMs", createdAtEpochMs.coerceAtLeast(0L))
            .put("pet", petJson).put("personality", personalityJson).toString(2)
    }

    fun decode(raw: String): PetBackupSnapshot {
        require(raw.toByteArray(Charsets.UTF_8).size <= MAX_BACKUP_BYTES) { "Plik kopii jest zbyt duży." }
        val root = JSONObject(raw)
        require(root.getString("format") == FORMAT) { "To nie jest kopia Cyber Kota." }
        val version = root.getInt("version")
        require(version in LEGACY_VERSION..VERSION) { "Nieobsługiwana wersja kopii." }

        val pet = root.getJSONObject("pet")
        val petState = PetState(
            energy = boundedInt(pet, "energy", 0, 100),
            happiness = boundedInt(pet, "happiness", 0, 100),
            curiosity = boundedInt(pet, "curiosity", 0, 100),
            satiety = boundedInt(pet, "satiety", 0, 100),
            bond = boundedInt(pet, "bond", 0, 100),
            experience = boundedInt(pet, "experience", 0, Int.MAX_VALUE),
            level = boundedInt(pet, "level", 1, Int.MAX_VALUE),
            lastUpdatedAtEpochMs = pet.getLong("lastUpdatedAtEpochMs").also {
                require(it >= 0L) { "Nieprawidłowy znacznik czasu." }
            }
        )
        val personality = root.getJSONObject("personality")
        val profile = PersonalityProfile(
            affection = boundedInt(personality, "affection", 0, 100),
            playfulness = boundedInt(personality, "playfulness", 0, 100),
            curiosity = boundedInt(personality, "curiosity", 0, 100),
            calmness = boundedInt(personality, "calmness", 0, 100),
            independence = boundedInt(personality, "independence", 0, 100),
            interactions = boundedInt(personality, "interactions", 0, Int.MAX_VALUE)
        )
        val countsJson = personality.getJSONObject("actionCounts")
        val counts = PetAction.values().associateWith { action ->
            val count = if (countsJson.has(action.name)) countsJson.getInt(action.name) else 0
            require(count >= 0) { "Nieprawidłowa liczba akcji." }
            count
        }
        val memoryJson = personality.getJSONArray("recentMemories")
        require(memoryJson.length() <= 20) { "Kopia zawiera zbyt wiele wpisów pamięci." }
        val memories = (0 until memoryJson.length()).map { index ->
            val item = memoryJson.getJSONObject(index)
            val action = runCatching { PetAction.valueOf(item.getString("action")) }
                .getOrElse { throw IllegalArgumentException("Nieznany typ zdarzenia w pamięci.") }
            val timestamp = item.getLong("occurredAtEpochMs")
            require(timestamp >= 0L) { "Nieprawidłowy czas zdarzenia." }
            MemoryEvent(action, timestamp)
        }
        val touchZonesJson = personality.optJSONObject("touchZoneCounts")
        val touchZoneCounts = CatTouchZone.values().associateWith { zone ->
            val count = if (touchZonesJson?.has(zone.name) == true) {
                touchZonesJson.getInt(zone.name)
            } else {
                0
            }
            require(count in 0..MAX_TOUCH_ZONE_COUNT) { "Nieprawidłowa liczba dotknięć." }
            count
        }
        val worldMemoryJson = personality.optJSONArray("worldMemories")
        require((worldMemoryJson?.length() ?: 0) <= 20) { "Kopia zawiera zbyt wiele zdarzeń świata." }
        val worldMemories = (0 until (worldMemoryJson?.length() ?: 0)).map { index ->
            val item = worldMemoryJson!!.getJSONObject(index)
            val type = runCatching { CatWorldEventType.valueOf(item.getString("type")) }
                .getOrElse { throw IllegalArgumentException("Nieznany typ zdarzenia świata.") }
            val timestamp = item.getLong("occurredAtEpochMs")
            require(timestamp >= 0L) { "Nieprawidłowy czas zdarzenia świata." }
            CatWorldMemoryEvent(type, timestamp)
        }
        return PetBackupSnapshot(
            petState.normalized(),
            PersonalitySnapshot(profile.normalized(), memories, counts, touchZoneCounts, worldMemories)
        )
    }

    private fun boundedInt(json: JSONObject, key: String, min: Int, max: Int): Int {
        val value = json.getInt(key)
        require(value in min..max) { "Pole $key ma wartość spoza zakresu." }
        return value
    }
}
