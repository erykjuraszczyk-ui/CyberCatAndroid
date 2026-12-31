package pl.cybercat.android.world

import java.util.Calendar

enum class CatDayPhase(val polishLabel: String) {
    DAWN("świt"),
    DAY("dzień"),
    DUSK("zmierzch"),
    NIGHT("noc")
}

enum class CatWorldWeather(val polishLabel: String) {
    CLEAR("bezchmurnie"),
    CLOUDY("pochmurno"),
    RAIN("deszcz"),
    SNOW("śnieg")
}

enum class CatWorldWeatherMode(val polishLabel: String) {
    AUTO("symulowana"),
    CLEAR("bezchmurnie"),
    CLOUDY("pochmurno"),
    RAIN("deszcz"),
    SNOW("śnieg");

    fun next(): CatWorldWeatherMode = values()[(ordinal + 1) % values().size]

    fun resolve(dayOfYear: Int): CatWorldWeather = when (this) {
        CLEAR -> CatWorldWeather.CLEAR
        CLOUDY -> CatWorldWeather.CLOUDY
        RAIN -> CatWorldWeather.RAIN
        SNOW -> CatWorldWeather.SNOW
        AUTO -> when (Math.floorMod(dayOfYear, 6)) {
            0, 1 -> CatWorldWeather.CLEAR
            2, 4 -> CatWorldWeather.CLOUDY
            3 -> CatWorldWeather.RAIN
            else -> CatWorldWeather.SNOW
        }
    }
}

enum class CatWorldObjectType(val polishLabel: String) {
    NEON_FLOWER("neonowy kwiat"),
    DATA_ORB("kula danych"),
    ICE_CRYSTAL("kryształ lodu"),
    STAR("gwiazdka"),
    RAIN_DROP("kropla deszczu")
}

enum class CatWorldEventType(val polishLabel: String) {
    FOUND_FLOWER("Odkryto neonowy kwiat"),
    CAUGHT_ORB("Złapano kulę danych"),
    FOUND_CRYSTAL("Odkryto kryształ lodu"),
    CAUGHT_STAR("Złapano gwiazdkę"),
    TOUCHED_RAIN("Zbadano kroplę deszczu"),
    WATCHED_DAWN("Obserwowano świt"),
    WATCHED_DUSK("Obserwowano zmierzch"),
    WATCHED_NIGHT("Obserwowano noc")
}

data class CatWorldMemoryEvent(
    val type: CatWorldEventType,
    val occurredAtEpochMs: Long
)

data class CatWorldState(
    val dayPhase: CatDayPhase,
    val weather: CatWorldWeather,
    val localHour: Int,
    val dayOfYear: Int,
    val caption: String,
    val objectType: CatWorldObjectType
)

class CatWorldEngine {
    fun stateAt(
        epochMs: Long = System.currentTimeMillis(),
        weatherMode: CatWorldWeatherMode = CatWorldWeatherMode.AUTO
    ): CatWorldState {
        val calendar = Calendar.getInstance().apply { timeInMillis = epochMs.coerceAtLeast(0L) }
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR)
        val phase = when (hour) {
            in 5..7 -> CatDayPhase.DAWN
            in 8..16 -> CatDayPhase.DAY
            in 17..20 -> CatDayPhase.DUSK
            else -> CatDayPhase.NIGHT
        }
        val weather = weatherMode.resolve(dayOfYear)
        val objectType = when {
            phase == CatDayPhase.NIGHT -> CatWorldObjectType.STAR
            weather == CatWorldWeather.SNOW -> CatWorldObjectType.ICE_CRYSTAL
            weather == CatWorldWeather.RAIN -> CatWorldObjectType.RAIN_DROP
            weather == CatWorldWeather.CLOUDY -> CatWorldObjectType.DATA_ORB
            else -> CatWorldObjectType.NEON_FLOWER
        }
        val caption = "Świat Kotka: ${phase.polishLabel}, ${weather.polishLabel}"
        return CatWorldState(phase, weather, hour, dayOfYear, caption, objectType)
    }

    fun eventFor(objectType: CatWorldObjectType): CatWorldEventType = when (objectType) {
        CatWorldObjectType.NEON_FLOWER -> CatWorldEventType.FOUND_FLOWER
        CatWorldObjectType.DATA_ORB -> CatWorldEventType.CAUGHT_ORB
        CatWorldObjectType.ICE_CRYSTAL -> CatWorldEventType.FOUND_CRYSTAL
        CatWorldObjectType.STAR -> CatWorldEventType.CAUGHT_STAR
        CatWorldObjectType.RAIN_DROP -> CatWorldEventType.TOUCHED_RAIN
    }
}
