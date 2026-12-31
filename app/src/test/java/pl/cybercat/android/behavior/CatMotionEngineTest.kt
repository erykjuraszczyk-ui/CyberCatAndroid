package pl.cybercat.android.behavior

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CatMotionEngineTest {
    @Test fun movementAlwaysStaysInsideAllowedRange() {
        val engine = CatMotionEngine(120, 500, 1f, Random(7))
        var now = 1_000L
        repeat(1_000) {
            val frame = engine.step(0, 700, now, 33L)
            assertTrue("x out of bounds: ${frame.x}", frame.x in 0..700)
            assertTrue(frame.y == 500)
            now += 33L
        }
    }

    @Test fun roamingUsesVerticalSpaceAndStaysInsideBothAxes() {
        val engine = CatMotionEngine(180, 400, 1f, Random(41))
        val visitedY = mutableSetOf<Int>()
        var now = 1_000L
        repeat(2_500) {
            val frame = engine.step(20, 800, now, 33L, minY = 100, maxY = 900)
            assertTrue(frame.x in 20..800)
            assertTrue(frame.y in 100..900)
            visitedY += frame.y
            now += 33L
        }
        assertTrue("cat did not explore upper half", visitedY.any { it < 300 })
        assertTrue("cat did not explore lower half", visitedY.any { it > 700 })
    }

    @Test fun userSwipeStartsARunTowardTheChosenPoint() {
        val engine = CatMotionEngine(50, 50, 1f, Random(5))
        engine.chaseTo(120, 100, 0, 120, 0, 100)
        var frame = engine.step(0, 120, 1_000L, 33L, minY = 0, maxY = 100)
        repeat(24) {
            frame = engine.step(0, 120, 1_033L + it * 33L, 33L, minY = 0, maxY = 100)
        }
        assertTrue(frame.x in 118..120)
        assertTrue(frame.y in 98..100)
    }

    @Test fun swipeTargetIsClampedToTheSafeScreenArea() {
        val engine = CatMotionEngine(50, 50, 1f, Random(9))
        engine.chaseTo(999, -500, 10, 300, 20, 200)
        val frame = engine.step(10, 300, 1_000L, 33L, minY = 20, maxY = 200)
        assertTrue(frame.x in 10..300)
        assertTrue(frame.y in 20..200)
        assertTrue(frame.direction > 0)
    }

    @Test fun veryLowEnergyNeverSelectsRunningMovement() {
        val engine = CatMotionEngine(120, 500, 1f, Random(23))
        var now = 1_000L
        repeat(100) {
            val frame = engine.step(0, 700, now, 33L, energy = 10, playfulness = 100, calmness = 0)
            assertTrue(frame.state != CatMotionState.RUN)
            now += 33L
        }
    }

    @Test fun draggedPositionBecomesNewMotionOrigin() {
        val engine = CatMotionEngine(50, 90, 1f, Random(3))
        engine.moveTo(300, 240)
        val frame = engine.step(0, 600, 1_000L, 0L)
        assertTrue(frame.x in 0..600)
        assertTrue(frame.y == 240)
    }
}
