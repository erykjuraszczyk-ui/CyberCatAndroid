package pl.cybercat.android.overlay

import android.content.Context

/** Higher difficulty makes the target smaller and the cat faster, with a tighter catch radius. */
enum class LaserGameDifficulty(
    val polishLabel: String,
    val targetSizeDp: Int,
    val chaseSpeedDpPerSecond: Float,
    val catchRadiusDp: Int
) {
    RELAXED("Spokojny", 36, 78f, 118),
    STANDARD("Normalny", 30, 104f, 88),
    QUICK("Szybki", 24, 132f, 62);

    fun next(): LaserGameDifficulty = when (this) {
        RELAXED -> STANDARD
        STANDARD -> QUICK
        QUICK -> RELAXED
    }
}

class LaserGameSettingsStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun current(): LaserGameDifficulty = runCatching {
        LaserGameDifficulty.valueOf(preferences.getString(KEY_DIFFICULTY, null) ?: LaserGameDifficulty.STANDARD.name)
    }.getOrDefault(LaserGameDifficulty.STANDARD)

    fun cycle(): LaserGameDifficulty {
        val next = current().next()
        preferences.edit().putString(KEY_DIFFICULTY, next.name).apply()
        return next
    }

    companion object {
        private const val PREFERENCES_NAME = "cyber_cat_laser_game"
        private const val KEY_DIFFICULTY = "difficulty"
    }
}
