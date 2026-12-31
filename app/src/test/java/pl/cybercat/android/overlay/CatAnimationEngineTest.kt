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
        assertEquals(1f, frame.bodyScaleY, 0.0001f)
    }

    @Test fun runHasStrongerBounceAndPawSwingThanIdle() {
        val engine = CatAnimationEngine()
        val idle = engine.frameAt(425L, CatMotionState.IDLE)
        val run = engine.frameAt(425L, CatMotionState.RUN)
        assertTrue(kotlin.math.abs(run.bodyOffsetY) > kotlin.math.abs(idle.bodyOffsetY))
        assertTrue(kotlin.math.abs(run.pawSwing) > kotlin.math.abs(idle.pawSwing))
    }

    @Test fun expressiveActionsChangeTheBodyAndPawPose() {
        val engine = CatAnimationEngine()
        val neutral = engine.frameAt(1_000L, CatMotionState.IDLE)
        val greet = engine.frameAt(1_000L, CatMotionState.IDLE, CatExpressiveAction.GREET, 0.25f)
        val play = engine.frameAt(1_000L, CatMotionState.IDLE, CatExpressiveAction.PLAY, 0.125f)
        val stretch = engine.frameAt(1_000L, CatMotionState.IDLE, CatExpressiveAction.STRETCH, 0.5f)
        val rest = engine.frameAt(1_000L, CatMotionState.IDLE, CatExpressiveAction.REST, 0.5f)
        assertTrue(greet.headTilt != neutral.headTilt)
        assertTrue(kotlin.math.abs(play.pawSwing) > kotlin.math.abs(neutral.pawSwing))
        assertTrue(stretch.bodyScaleY > neutral.bodyScaleY)
        assertTrue(rest.bodyScaleY < neutral.bodyScaleY)
    }

    @Test fun blinkIsBoundedAndRepeatsOnConfiguredPeriod() {
        val engine = CatAnimationEngine(blinkPeriodMs = 1_000L, blinkDurationMs = 100L)
        val first = engine.frameAt(25L, CatMotionState.IDLE).blink
        val sameCycle = engine.frameAt(1_025L, CatMotionState.IDLE).blink
        assertTrue(first in 0f..1f)
        assertEquals(first, sameCycle, 0.0001f)
        assertEquals(0f, engine.frameAt(500L, CatMotionState.IDLE).blink, 0f)
    }

    @Test fun fourPawGaitMovesFrontAndRearPairsInOppositePhases() {
        val engine = CatAnimationEngine()
        val frame = engine.frameAt(425L, CatMotionState.WALK)
        assertTrue(kotlin.math.abs(frame.pawSwing) > 0.1f)
        assertTrue(kotlin.math.abs(frame.rearPawSwing) > 0.1f)
        assertTrue(frame.pawSwing * frame.rearPawSwing < 0f)
    }

    @Test fun sitSleepAndGroomHaveDistinctRestingPoses() {
        val engine = CatAnimationEngine()
        val sitting = engine.frameAt(1_000L, CatMotionState.IDLE, CatExpressiveAction.SIT, 0.5f)
        val sleeping = engine.frameAt(1_000L, CatMotionState.IDLE, CatExpressiveAction.SLEEP, 0.5f)
        val grooming = engine.frameAt(1_000L, CatMotionState.IDLE, CatExpressiveAction.GROOM, 0.5f)
        assertTrue(sleeping.blink >= 0.99f)
        assertTrue(sleeping.bodyScaleY < sitting.bodyScaleY)
        assertTrue(grooming.headTilt > sitting.headTilt)
        assertTrue(kotlin.math.abs(grooming.pawSwing) > kotlin.math.abs(sitting.pawSwing))
    }

    @Test fun pounceCompressesTheBodyForTheCatchAnimation() {
        val engine = CatAnimationEngine()
        val neutral = engine.frameAt(1_000L, CatMotionState.IDLE)
        val pounce = engine.frameAt(1_000L, CatMotionState.IDLE, CatExpressiveAction.POUNCE, 0.25f)
        val nuzzle = engine.frameAt(1_000L, CatMotionState.IDLE, CatExpressiveAction.NUZZLE, 0.5f)
        assertTrue(pounce.bodyScaleY < neutral.bodyScaleY)
        assertTrue(pounce.bodyOffsetY < neutral.bodyOffsetY)
        assertTrue(nuzzle.headTilt > neutral.headTilt)
    }

}
