package pl.cybercat.android.behavior

import android.content.Context

/** Persists the user's preference for autonomous full-screen roaming. */
class CatRoamingSettingsStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun isEnabled(): Boolean = preferences.getBoolean(KEY_ENABLED, true)

    fun setEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    companion object {
        private const val PREFERENCES_NAME = "cyber_cat_roaming"
        private const val KEY_ENABLED = "enabled"
    }
}
