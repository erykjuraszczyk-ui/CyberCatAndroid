package pl.cybercat.android.overlay

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import pl.cybercat.android.behavior.CatMotionState

enum class CatExpressiveAction {
    NONE, GREET, PLAY, STRETCH, REST, SIT, SLEEP, GROOM, POUNCE, NUZZLE
}

data class CatAnimationFrame(
    val bodyOffsetY: Float,
    val bodyScale: Float,
    val bodyRotation: Float,
    val tailAngle: Float,
    val earTilt: Float,
    val blink: Float,
    val headTilt: Float,
    val pawSwing: Float,
    val bodyScaleY: Float,
    val rearPawSwing: Float
)

/** Procedural four-paw gait plus natural idle actions and user-triggered reactions. */
class CatAnimationEngine(
    private val blinkPeriodMs: Long = 4_300L,
    private val blinkDurationMs: Long = 150L
) {
    init { require(blinkPeriodMs > blinkDurationMs && blinkDurationMs > 0L) }

    fun frameAt(
        nowMs: Long,
        motion: CatMotionState,
        action: CatExpressiveAction = CatExpressiveAction.NONE,
        actionProgress: Float = 0f
    ): CatAnimationFrame {
        val seconds = nowMs.coerceAtLeast(0L) / 1_000f
        val progress = actionProgress.coerceIn(0f, 1f)
        val pulse = sin(progress * PI).toFloat().coerceIn(0f, 1f)
        val breath = sin(seconds * (2.0 * PI / 3.2)).toFloat()
        val gaitPeriod = when (motion) {
            CatMotionState.RUN -> 0.38
            CatMotionState.WALK -> 0.68
            CatMotionState.IDLE -> 1.7
        }
        val stride = sin(seconds * (2.0 * PI / gaitPeriod)).toFloat()
        val bounce = abs(stride)
        val bob = when (motion) {
            CatMotionState.IDLE -> breath * 1.15f
            CatMotionState.WALK -> bounce * 2.2f
            CatMotionState.RUN -> bounce * 3.8f
        }
        val blinkPhase = nowMs.coerceAtLeast(0L) % blinkPeriodMs
        val naturalBlink = when {
            blinkPhase < blinkDurationMs / 2L -> blinkPhase.toFloat() / (blinkDurationMs / 2f)
            blinkPhase < blinkDurationMs -> (blinkDurationMs - blinkPhase).toFloat() / (blinkDurationMs / 2f)
            else -> 0f
        }.coerceIn(0f, 1f)
        val pawAmplitude = when (motion) {
            CatMotionState.IDLE -> 1.4f
            CatMotionState.WALK -> 12f
            CatMotionState.RUN -> 20f
        }
        val actionOffset = when (action) {
            CatExpressiveAction.GREET -> -2.5f * pulse
            CatExpressiveAction.PLAY -> -7f * abs(sin(progress * PI * 4.0)).toFloat()
            CatExpressiveAction.STRETCH -> -3.5f * pulse
            CatExpressiveAction.REST -> 2.5f * pulse
            CatExpressiveAction.SIT -> 1.8f * pulse
            CatExpressiveAction.SLEEP -> 3.5f * pulse
            CatExpressiveAction.GROOM -> 1.0f * pulse
            CatExpressiveAction.POUNCE -> -9f * abs(sin(progress * PI * 2.0)).toFloat()
            CatExpressiveAction.NUZZLE -> -1.0f * pulse
            CatExpressiveAction.NONE -> 0f
        }
        val actionHeadTilt = when (action) {
            CatExpressiveAction.GREET -> 6f * pulse * sin(progress * PI * 2.0).toFloat()
            CatExpressiveAction.PLAY -> 4f * sin(progress * PI * 4.0).toFloat()
            CatExpressiveAction.STRETCH -> -5f * pulse
            CatExpressiveAction.REST -> 2f * pulse
            CatExpressiveAction.SIT -> 1.5f * pulse
            CatExpressiveAction.SLEEP -> 7f * pulse
            CatExpressiveAction.GROOM -> 12f + sin(progress * PI * 6.0).toFloat() * 3f
            CatExpressiveAction.POUNCE -> -4f * pulse
            CatExpressiveAction.NUZZLE -> 10f * pulse
            CatExpressiveAction.NONE -> 0f
        }
        val actionPaw = when (action) {
            CatExpressiveAction.GREET -> 4f * pulse
            CatExpressiveAction.PLAY -> 17f * sin(progress * PI * 4.0).toFloat()
            CatExpressiveAction.STRETCH -> 10f * pulse
            CatExpressiveAction.GROOM -> -19f + sin(progress * PI * 8.0).toFloat() * 5f
            CatExpressiveAction.POUNCE -> 12f * pulse
            CatExpressiveAction.NUZZLE -> 2f * pulse
            else -> 0f
        }
        val actionTail = when (action) {
            CatExpressiveAction.GREET -> 12f * pulse
            CatExpressiveAction.PLAY -> 17f * sin(progress * PI * 6.0).toFloat()
            CatExpressiveAction.STRETCH -> -8f * pulse
            CatExpressiveAction.REST, CatExpressiveAction.SLEEP -> -5f * pulse
            CatExpressiveAction.GROOM -> 4f * sin(progress * PI * 6.0).toFloat()
            CatExpressiveAction.POUNCE -> 15f * pulse
            CatExpressiveAction.NUZZLE -> 6f * pulse
            else -> 0f
        }
        val bodyScaleY = when (action) {
            CatExpressiveAction.STRETCH -> 1f + 0.12f * pulse
            CatExpressiveAction.REST, CatExpressiveAction.SIT -> 1f - 0.06f * pulse
            CatExpressiveAction.SLEEP -> 1f - 0.11f * pulse
            CatExpressiveAction.POUNCE -> 1f - 0.18f * pulse
            else -> 1f
        }
        val isSleeping = action == CatExpressiveAction.SLEEP

        return CatAnimationFrame(
            bodyOffsetY = -bob + actionOffset,
            bodyScale = 1f + breath * 0.014f + if (motion == CatMotionState.RUN) bounce * 0.012f else 0f,
            bodyRotation = sin(seconds * 1.35).toFloat() * if (motion == CatMotionState.IDLE) 1.0f else 1.8f,
            tailAngle = sin(seconds * 2.4).toFloat() * 11f + stride * (if (motion == CatMotionState.IDLE) 2f else 5f) + actionTail,
            earTilt = sin(seconds * 0.8).toFloat() * 1.5f + bounce * (if (motion == CatMotionState.IDLE) 0f else 1.2f) + if (isSleeping) 2.5f * pulse else 0f,
            blink = if (isSleeping) 1f else naturalBlink,
            headTilt = sin(seconds * 1.1).toFloat() * 2.4f - stride * (if (motion == CatMotionState.IDLE) 0f else 1.8f) + actionHeadTilt,
            pawSwing = stride * pawAmplitude + actionPaw,
            bodyScaleY = bodyScaleY,
            rearPawSwing = -stride * pawAmplitude * 0.88f
        )
    }
}
