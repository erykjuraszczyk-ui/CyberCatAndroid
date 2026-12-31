package pl.cybercat.android.overlay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.cybercat.android.behavior.CatMotionState

class CatAnimationEngineTest {
    @Test fun idlePoseRemainsSubtleAndBounded() {
        val frame = CatAnimationEngine().frameAt(1_200L, CatMotionState.IDLE)
        assertTrue(kotlin.math.abs(frame.bodyOffsetY) <= 1.2f)
        assertTrue(frame.bodyScale in 0.98f..1.02f)
        assertTrue(kotlin.math.abs(frame.bodyRotation) <= 1.01f)
        assertTrue(kotlin.math.abs(frame.tailAngle) <= 14f)
        assertTrue(kotlin.math.abs(frame.headTilt) <= 2.5f)
        assertTrue(kotlin.math.abs(frame.pawSwing) <= 1.5f)
    }

    @Test fun runHasStrongerBounceAndPawSwingThanIdle() {
        val engine = CatAnimationEngine()
        val idle = engine.frameAt(425L, CatMotionState.IDLE)
        val run = engine.frameAt(425L, CatMotionState.RUN)
        assertTrue(kotlin.math.abs(run.bodyOffsetY) > kotlin.math.abs(idle.bodyOffsetY))
        assertTrue(kotlin.math.abs(run.pawSwing) > kotlin.math.abs(idle.pawSwing))
    }

    @Test fun blinkIsBoundedAndRepeatsOnConfiguredPeriod() {
        val engine = CatAnimationEngine(blinkPeriodMs = 1_000L, blinkDurationMs = 100L)
        val first = engine.frameAt(25L, CatMotionState.IDLE).blink
        val sameCycle = engine.frameAt(1_025L, CatMotionState.IDLE).blink
        assertTrue(first in 0f..1f)
        assertEquals(first, sameCycle, 0.0001f)
        assertEquals(0f, engine.frameAt(500L, CatMotionState.IDLE).blink, 0f)
    }
}
