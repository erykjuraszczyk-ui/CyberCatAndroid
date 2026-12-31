package pl.cybercat.android.overlay

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import pl.cybercat.android.behavior.CatMotionState

/** A time-based pose used by the overlay renderer. Values are canvas units/degrees. */
data class CatAnimationFrame(
    val bodyOffsetY: Float,
    val bodyScale: Float,
    val bodyRotation: Float,
    val tailAngle: Float,
    val earTilt: Float,
    val blink: Float,
    val headTilt: Float,
    val pawSwing: Float
)

/** Procedural animation of the torso, tail, head, ears, blink and alternating front paws. */
class CatAnimationEngine(
    private val blinkPeriodMs: Long = 4_300L,
    private val blinkDurationMs: Long = 150L
) {
    init { require(blinkPeriodMs > blinkDurationMs && blinkDurationMs > 0L) }

    fun frameAt(nowMs: Long, motion: CatMotionState): CatAnimationFrame {
        val seconds = nowMs.coerceAtLeast(0L) / 1_000f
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
        val blink = when {
            blinkPhase < blinkDurationMs / 2L -> blinkPhase.toFloat() / (blinkDurationMs / 2f)
            blinkPhase < blinkDurationMs -> (blinkDurationMs - blinkPhase).toFloat() / (blinkDurationMs / 2f)
            else -> 0f
        }.coerceIn(0f, 1f)
        val pawAmplitude = when (motion) {
            CatMotionState.IDLE -> 1.4f
            CatMotionState.WALK -> 8f
            CatMotionState.RUN -> 15f
        }
        val headAmplitude = if (motion == CatMotionState.IDLE) 2.4f else 1.6f

        return CatAnimationFrame(
            bodyOffsetY = -bob,
            bodyScale = 1f + breath * 0.014f + if (motion == CatMotionState.RUN) bounce * 0.012f else 0f,
            bodyRotation = sin(seconds * 1.35).toFloat() * if (motion == CatMotionState.IDLE) 1.0f else 1.8f,
            tailAngle = sin(seconds * 2.4).toFloat() * 11f + stride * if (motion == CatMotionState.IDLE) 2f else 5f,
            earTilt = sin(seconds * 0.8).toFloat() * 1.5f + bounce * if (motion == CatMotionState.IDLE) 0f else 1.2f,
            blink = blink,
            headTilt = sin(seconds * 1.1).toFloat() * headAmplitude - stride * if (motion == CatMotionState.IDLE) 0f else 1.8f,
            pawSwing = stride * pawAmplitude
        )
    }
}
