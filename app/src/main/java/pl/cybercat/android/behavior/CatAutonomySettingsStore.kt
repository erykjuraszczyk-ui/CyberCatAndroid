package pl.cybercat.android.behavior

import android.content.Context
import android.content.SharedPreferences

class CatAutonomySettingsStore(context: Context) {
    private val preferences: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun isEnabled(): Boolean = preferences.getBoolean(KEY_ENABLED, true)

    fun setEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    private companion object {
        const val PREFERENCES = "cyber_cat_autonomy_v1"
        const val KEY_ENABLED = "enabled"
    }
}
