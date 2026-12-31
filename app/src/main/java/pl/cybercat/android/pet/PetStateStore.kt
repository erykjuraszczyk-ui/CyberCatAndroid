package pl.cybercat.android.pet

import android.content.Context
import android.content.SharedPreferences

/**
 * Small local persistence layer. It deliberately stores no account or
 * personal data; only the virtual pet's gameplay state is persisted.
 */
class PetStateStore(context: Context) {
    private val preferences: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getState(nowEpochMs: Long = System.currentTimeMillis()): PetState =
        synchronized(LOCK) {
            val refreshed = engine.advanceTo(readState(), nowEpochMs)
            writeState(refreshed)
            refreshed
        }

    fun perform(action: PetAction, nowEpochMs: Long = System.currentTimeMillis()): PetState =
        synchronized(LOCK) {
            val current = engine.advanceTo(readState(), nowEpochMs)
            val actionEngine = PetEngine { nowEpochMs }
            val updated = actionEngine.apply(current, action)
            writeState(updated)
            updated
        }

    fun restoreState(state: PetState) = synchronized(LOCK) {
        writeState(state.normalized())
    }

    private fun readState(): PetState {
        val initialTime = System.currentTimeMillis()
        return PetState(
            energy = preferences.getInt(KEY_ENERGY, 85),
            happiness = preferences.getInt(KEY_HAPPINESS, 80),
            curiosity = preferences.getInt(KEY_CURIOSITY, 65),
            satiety = preferences.getInt(KEY_SATIETY, 80),
            bond = preferences.getInt(KEY_BOND, 0),
            experience = preferences.getInt(KEY_EXPERIENCE, 0),
            level = preferences.getInt(KEY_LEVEL, 1),
            lastUpdatedAtEpochMs = preferences.getLong(KEY_UPDATED, initialTime)
        ).normalized()
    }

    private fun writeState(state: PetState) {
        preferences.edit()
            .putInt(KEY_ENERGY, state.energy)
            .putInt(KEY_HAPPINESS, state.happiness)
            .putInt(KEY_CURIOSITY, state.curiosity)
            .putInt(KEY_SATIETY, state.satiety)
            .putInt(KEY_BOND, state.bond)
            .putInt(KEY_EXPERIENCE, state.experience)
            .putInt(KEY_LEVEL, state.level)
            .putLong(KEY_UPDATED, state.lastUpdatedAtEpochMs)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "cyber_cat_pet_v1"
        const val KEY_ENERGY = "energy"
        const val KEY_HAPPINESS = "happiness"
        const val KEY_CURIOSITY = "curiosity"
        const val KEY_SATIETY = "satiety"
        const val KEY_BOND = "bond"
        const val KEY_EXPERIENCE = "experience"
        const val KEY_LEVEL = "level"
        const val KEY_UPDATED = "updated_at"
        val LOCK = Any()
        val engine = PetEngine()
    }
}
