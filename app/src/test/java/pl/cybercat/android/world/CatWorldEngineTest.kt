package pl.cybercat.android.world

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CatWorldEngineTest {
    private val engine = CatWorldEngine()

    private fun timestamp(hour: Int, dayOfYear: Int = 120): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_YEAR, dayOfYear)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }

    @Test fun localClockSelectsDawnDayDuskAndNight() {
        assertEquals(CatDayPhase.DAWN, engine.stateAt(timestamp(6), CatWorldWeatherMode.CLEAR).dayPhase)
        assertEquals(CatDayPhase.DAY, engine.stateAt(timestamp(12), CatWorldWeatherMode.CLEAR).dayPhase)
        assertEquals(CatDayPhase.DUSK, engine.stateAt(timestamp(18), CatWorldWeatherMode.CLEAR).dayPhase)
        assertEquals(CatDayPhase.NIGHT, engine.stateAt(timestamp(23), CatWorldWeatherMode.CLEAR).dayPhase)
    }

    @Test fun manualWeatherModesAreDeterministic() {
        assertEquals(CatWorldWeather.CLEAR, engine.stateAt(timestamp(12), CatWorldWeatherMode.CLEAR).weather)
        assertEquals(CatWorldWeather.CLOUDY, engine.stateAt(timestamp(12), CatWorldWeatherMode.CLOUDY).weather)
        assertEquals(CatWorldWeather.RAIN, engine.stateAt(timestamp(12), CatWorldWeatherMode.RAIN).weather)
        assertEquals(CatWorldWeather.SNOW, engine.stateAt(timestamp(12), CatWorldWeatherMode.SNOW).weather)
    }

    @Test fun automaticWeatherIsStableForTheSameLocalDay() {
        val morning = engine.stateAt(timestamp(9, 140), CatWorldWeatherMode.AUTO)
        val evening = engine.stateAt(timestamp(20, 140), CatWorldWeatherMode.AUTO)
        assertEquals(morning.weather, evening.weather)
        assertNotEquals(
            engine.stateAt(timestamp(12, 140), CatWorldWeatherMode.AUTO).weather,
            engine.stateAt(timestamp(12, 141), CatWorldWeatherMode.AUTO).weather
        )
    }

    @Test fun worldObjectReflectsTimeAndWeather() {
        assertEquals(
            CatWorldObjectType.STAR,
            engine.stateAt(timestamp(23), CatWorldWeatherMode.CLEAR).objectType
        )
        assertEquals(
            CatWorldObjectType.ICE_CRYSTAL,
            engine.stateAt(timestamp(12), CatWorldWeatherMode.SNOW).objectType
        )
        assertEquals(
            CatWorldObjectType.NEON_FLOWER,
            engine.stateAt(timestamp(12), CatWorldWeatherMode.CLEAR).objectType
        )
    }

    @Test fun everyObjectMapsToAnEventForWorldMemory() {
        assertEquals(CatWorldEventType.FOUND_FLOWER, engine.eventFor(CatWorldObjectType.NEON_FLOWER))
        assertEquals(CatWorldEventType.CAUGHT_ORB, engine.eventFor(CatWorldObjectType.DATA_ORB))
        assertEquals(CatWorldEventType.FOUND_CRYSTAL, engine.eventFor(CatWorldObjectType.ICE_CRYSTAL))
        assertEquals(CatWorldEventType.CAUGHT_STAR, engine.eventFor(CatWorldObjectType.STAR))
        assertEquals(CatWorldEventType.TOUCHED_RAIN, engine.eventFor(CatWorldObjectType.RAIN_DROP))
    }

    @Test fun weatherModeCyclesFromAutomaticThroughManualPresets() {
        assertEquals(CatWorldWeatherMode.CLEAR, CatWorldWeatherMode.AUTO.next())
        assertEquals(CatWorldWeatherMode.CLOUDY, CatWorldWeatherMode.CLEAR.next())
        assertEquals(CatWorldWeatherMode.RAIN, CatWorldWeatherMode.CLOUDY.next())
        assertEquals(CatWorldWeatherMode.SNOW, CatWorldWeatherMode.RAIN.next())
        assertEquals(CatWorldWeatherMode.AUTO, CatWorldWeatherMode.SNOW.next())
    }

    @Test fun weatherAndDayPhaseAreBothIncludedInWorldCaption() {
        val state = engine.stateAt(timestamp(6), CatWorldWeatherMode.RAIN)
        assertTrue(state.caption.contains("świt"))
        assertTrue(state.caption.contains("deszcz"))
    }

}
