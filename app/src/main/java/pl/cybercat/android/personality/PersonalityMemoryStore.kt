package pl.cybercat.android.personality

import android.content.Context
import android.content.SharedPreferences
import pl.cybercat.android.behavior.CatRoutineBehavior
import pl.cybercat.android.behavior.CatTouchZone
import pl.cybercat.android.pet.PetAction
import pl.cybercat.android.world.CatWorldEventType
import pl.cybercat.android.world.CatWorldMemoryEvent

/**
 * Local-only personality and episodic memory store.
 * The journal stores action identifiers and timestamps, never free-form
 * user text, contacts, location, microphone recordings or account data.
 */
class PersonalityMemoryStore(context: Context) {
    private val preferences: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val engine = PersonalityEngine()

    fun snapshot(): PersonalitySnapshot = synchronized(LOCK) {
        readSnapshot()
    }

    fun restoreSnapshot(snapshot: PersonalitySnapshot) = synchronized(LOCK) {
        val profile = snapshot.profile.normalized()
        val memories = snapshot.recentMemories.take(MAX_MEMORIES)
        val counts = PetAction.values().associateWith { action ->
            (snapshot.actionCounts[action] ?: 0).coerceAtLeast(0)
        }
        val editor = preferences.edit()
            .putInt(KEY_AFFECTION, profile.affection)
            .putInt(KEY_PLAYFULNESS, profile.playfulness)
            .putInt(KEY_CURIOSITY, profile.curiosity)
            .putInt(KEY_CALMNESS, profile.calmness)
            .putInt(KEY_INDEPENDENCE, profile.independence)
            .putInt(KEY_INTERACTIONS, profile.interactions)
            .putString(KEY_MEMORIES, encodeMemories(memories))
            .putString(KEY_WORLD_MEMORIES, encodeWorldMemories(snapshot.worldMemories.take(MAX_WORLD_MEMORIES)))
        PetAction.values().forEach { action ->
            editor.putInt(countKey(action), counts[action] ?: 0)
        }
        CatTouchZone.values().forEach { zone ->
            editor.putInt(
                touchZoneCountKey(zone),
                (snapshot.touchZoneCounts[zone] ?: 0).coerceIn(0, MAX_TOUCH_ZONE_COUNT)
            )
        }
        editor.apply()
    }

    /**
     * Autonomous routines influence character traits very slowly, without
     * counting as a user interaction or changing Tamagotchi needs.
     */
    fun recordRoutineBehavior(
        behavior: CatRoutineBehavior,
        occurredAtEpochMs: Long = System.currentTimeMillis()
    ): Boolean = synchronized(LOCK) {
        val lastInfluence = preferences.getLong(KEY_LAST_ROUTINE_INFLUENCE, 0L)
        if (occurredAtEpochMs - lastInfluence < ROUTINE_INFLUENCE_INTERVAL_MS) {
            return@synchronized false
        }

        val current = readSnapshot()
        val profile = engine.evolveFromRoutine(current.profile, behavior)

        preferences.edit()
            .putInt(KEY_AFFECTION, profile.affection)
            .putInt(KEY_PLAYFULNESS, profile.playfulness)
            .putInt(KEY_CURIOSITY, profile.curiosity)
            .putInt(KEY_CALMNESS, profile.calmness)
            .putInt(KEY_INDEPENDENCE, profile.independence)
            .putLong(KEY_LAST_ROUTINE_INFLUENCE, occurredAtEpochMs)
            .putInt(KEY_ROUTINE_EVENTS, preferences.getInt(KEY_ROUTINE_EVENTS, 0) + 1)
            .apply()
        true
    }

    fun recordWorldEvent(
        type: CatWorldEventType,
        occurredAtEpochMs: Long = System.currentTimeMillis()
    ): List<CatWorldMemoryEvent> = synchronized(LOCK) {
        val current = readSnapshot()
        val updated = (listOf(CatWorldMemoryEvent(type, occurredAtEpochMs.coerceAtLeast(0L))) +
            current.worldMemories).take(MAX_WORLD_MEMORIES)
        preferences.edit().putString(KEY_WORLD_MEMORIES, encodeWorldMemories(updated)).apply()
        updated
    }

    /** Stores only a coarse touch-zone identifier, never raw touch coordinates. */
    fun recordTouchZone(zone: CatTouchZone) = synchronized(LOCK) {
        val key = touchZoneCountKey(zone)
        preferences.edit().putInt(key, (preferences.getInt(key, 0) + 1).coerceAtMost(MAX_TOUCH_ZONE_COUNT)).apply()
    }

    fun touchZoneCounts(): Map<CatTouchZone, Int> = synchronized(LOCK) {
        CatTouchZone.values().associateWith { zone ->
            preferences.getInt(touchZoneCountKey(zone), 0).coerceAtLeast(0)
        }
    }

    fun recordAction(
        action: PetAction,
        occurredAtEpochMs: Long = System.currentTimeMillis()
    ): PersonalitySnapshot = synchronized(LOCK) {
        val current = readSnapshot()
        val nextProfile = engine.evolve(current.profile, action)
        val counts = current.actionCounts.toMutableMap()
        counts[action] = (counts[action] ?: 0) + 1
        val memories = (listOf(MemoryEvent(action, occurredAtEpochMs)) +
            current.recentMemories).take(MAX_MEMORIES)

        val editor = preferences.edit()
            .putInt(KEY_AFFECTION, nextProfile.affection)
            .putInt(KEY_PLAYFULNESS, nextProfile.playfulness)
            .putInt(KEY_CURIOSITY, nextProfile.curiosity)
            .putInt(KEY_CALMNESS, nextProfile.calmness)
            .putInt(KEY_INDEPENDENCE, nextProfile.independence)
            .putInt(KEY_INTERACTIONS, nextProfile.interactions)
            .putString(KEY_MEMORIES, encodeMemories(memories))

        PetAction.values().forEach { item ->
            editor.putInt(countKey(item), counts[item] ?: 0)
        }
        editor.apply()

        PersonalitySnapshot(nextProfile, memories, counts, current.touchZoneCounts, current.worldMemories)
    }

    private fun readSnapshot(): PersonalitySnapshot {
        val profile = PersonalityProfile(
            affection = preferences.getInt(KEY_AFFECTION, 45),
            playfulness = preferences.getInt(KEY_PLAYFULNESS, 50),
            curiosity = preferences.getInt(KEY_CURIOSITY, 55),
            calmness = preferences.getInt(KEY_CALMNESS, 50),
            independence = preferences.getInt(KEY_INDEPENDENCE, 40),
            interactions = preferences.getInt(KEY_INTERACTIONS, 0)
        ).normalized()

        val memories = decodeMemories(preferences.getString(KEY_MEMORIES, "").orEmpty())
        val counts = PetAction.values().associateWith { action ->
            preferences.getInt(countKey(action), 0).coerceAtLeast(0)
        }
        val touchCounts = CatTouchZone.values().associateWith { zone ->
            preferences.getInt(touchZoneCountKey(zone), 0).coerceAtLeast(0)
        }
        val worldMemories = decodeWorldMemories(
            preferences.getString(KEY_WORLD_MEMORIES, "").orEmpty()
        )
        return PersonalitySnapshot(profile, memories, counts, touchCounts, worldMemories)
    }

    private fun encodeMemories(memories: List<MemoryEvent>): String =
        memories.joinToString(";") { "${it.occurredAtEpochMs},${it.action.name}" }

    private fun encodeWorldMemories(memories: List<CatWorldMemoryEvent>): String =
        memories.take(MAX_WORLD_MEMORIES).joinToString(";") {
            "${it.occurredAtEpochMs},${it.type.name}"
        }

    private fun decodeWorldMemories(raw: String): List<CatWorldMemoryEvent> {
        if (raw.isBlank()) return emptyList()
        return raw.split(';').mapNotNull { entry ->
            val separator = entry.indexOf(',')
            if (separator <= 0 || separator >= entry.lastIndex) return@mapNotNull null
            val timestamp = entry.substring(0, separator).toLongOrNull()
                ?.takeIf { it >= 0L } ?: return@mapNotNull null
            val type = runCatching {
                CatWorldEventType.valueOf(entry.substring(separator + 1))
            }.getOrNull() ?: return@mapNotNull null
            CatWorldMemoryEvent(type, timestamp)
        }.take(MAX_WORLD_MEMORIES)
    }

    private fun decodeMemories(raw: String): List<MemoryEvent> {
        if (raw.isBlank()) return emptyList()
        return raw.split(';').mapNotNull { entry ->
            val separator = entry.indexOf(',')
            if (separator <= 0 || separator >= entry.lastIndex) return@mapNotNull null
            val timestamp = entry.substring(0, separator).toLongOrNull()
                ?: return@mapNotNull null
            val action = runCatching {
                PetAction.valueOf(entry.substring(separator + 1))
            }.getOrNull() ?: return@mapNotNull null
            MemoryEvent(action, timestamp)
        }.take(MAX_MEMORIES)
    }

    private fun countKey(action: PetAction): String = "count_${action.name.lowercase()}"

    private fun touchZoneCountKey(zone: CatTouchZone): String = "touch_zone_${zone.name.lowercase()}"

    private companion object {
        const val PREFS_NAME = "cyber_cat_personality_v1"
        const val KEY_AFFECTION = "affection"
        const val KEY_PLAYFULNESS = "playfulness"
        const val KEY_CURIOSITY = "curiosity"
        const val KEY_CALMNESS = "calmness"
        const val KEY_INDEPENDENCE = "independence"
        const val KEY_INTERACTIONS = "interactions"
        const val KEY_MEMORIES = "memories"
        const val KEY_WORLD_MEMORIES = "world_memories"
        const val KEY_LAST_ROUTINE_INFLUENCE = "last_routine_influence"
        const val KEY_ROUTINE_EVENTS = "routine_events"
        const val ROUTINE_INFLUENCE_INTERVAL_MS = 15 * 60 * 1000L
        const val MAX_MEMORIES = 20
        const val MAX_WORLD_MEMORIES = 20
        const val MAX_TOUCH_ZONE_COUNT = 1_000_000
        val LOCK = Any()
    }
}
