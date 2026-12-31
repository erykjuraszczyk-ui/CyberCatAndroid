package pl.cybercat.android.behavior

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmotionEngineTest {

    @Test
    fun higherPriorityEmotionCannotBeOverriddenByAmbientState() {
        var clock = 1_000L
        val engine = EmotionEngine { clock }

        assertTrue(
            engine.request(
                CatEmotion.LOVE,
                EmotionSource.DIRECT_USER,
                durationMs = 2_000L
            )
        )
        assertFalse(
            engine.request(
                CatEmotion.BOREDOM,
                EmotionSource.AUTONOMOUS,
                durationMs = 1_000L
            )
        )
        assertEquals(CatEmotion.LOVE, engine.current())

        clock += 2_001L
        assertEquals(CatEmotion.CALM, engine.current())
    }

    @Test
    fun equalPriorityCanReplaceCurrentEmotion() {
        val engine = EmotionEngine { 10_000L }

        assertTrue(
            engine.request(
                CatEmotion.JOY,
                EmotionSource.DIRECT_USER,
                durationMs = 1_000L
            )
        )
        assertTrue(
            engine.request(
                CatEmotion.SURPRISE,
                EmotionSource.DIRECT_USER,
                durationMs = 1_000L
            )
        )
        assertEquals(CatEmotion.SURPRISE, engine.current())
    }

    @Test
    fun calmCanBeSetAsPersistentEmotion() {
        val engine = EmotionEngine { 10_000L }

        engine.request(CatEmotion.CALM, EmotionSource.AMBIENT)
        assertEquals(CatEmotion.CALM, engine.current())
    }
}
