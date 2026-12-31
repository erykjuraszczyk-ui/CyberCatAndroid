package pl.cybercat.android.world

import android.content.Context

/** Local simulation settings. AUTO is a fictional weather cycle, not a real forecast. */
class CatWorldSettingsStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun weatherMode(): CatWorldWeatherMode = runCatching {
        CatWorldWeatherMode.valueOf(
            preferences.getString(KEY_WEATHER_MODE, CatWorldWeatherMode.AUTO.name)
                ?: CatWorldWeatherMode.AUTO.name
        )
    }.getOrDefault(CatWorldWeatherMode.AUTO)

    fun cycleWeatherMode(): CatWorldWeatherMode {
        val next = weatherMode().next()
        preferences.edit().putString(KEY_WEATHER_MODE, next.name).apply()
        return next
    }

    companion object {
        private const val PREFERENCES_NAME = "cyber_cat_world_v1"
        private const val KEY_WEATHER_MODE = "weather_mode"
    }
}
