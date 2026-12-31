package pl.cybercat.android.behavior

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CatMotionEngineTest {

    @Test
    fun movementAlwaysStaysInsideAllowedRange() {
        val engine = CatMotionEngine(
            startX = 120,
            startY = 500,
            density = 1f,
            random = Random(7)
        )

        var now = 1_000L
        repeat(1_000) {
            val frame = engine.step(
                minX = 0,
                maxX = 700,
                nowMs = now,
                deltaMs = 33L
            )
            assertTrue("x out of bounds: ${frame.x}", frame.x in 0..700)
            assertTrue(frame.y == 500)
            now += 33L
        }
    }

    @Test
    fun veryLowEnergyNeverSelectsRunningMovement() {
        val engine = CatMotionEngine(
            startX = 120,
            startY = 500,
            density = 1f,
            random = Random(23)
        )
        var now = 1_000L
        repeat(100) {
            val frame = engine.step(
                minX = 0,
                maxX = 700,
                nowMs = now,
                deltaMs = 33L,
                energy = 10,
                playfulness = 100,
                calmness = 0
            )
            assertTrue(frame.state != CatMotionState.RUN)
            now += 33L
        }
    }

    @Test
    fun draggedPositionBecomesNewMotionOrigin() {
        val engine = CatMotionEngine(
            startX = 50,
            startY = 90,
            density = 1f,
            random = Random(3)
        )
        engine.moveTo(300, 240)

        val frame = engine.step(0, 600, 1_000L, 0L)
        assertTrue(frame.x in 0..600)
        assertTrue(frame.y == 240)
    }
}
