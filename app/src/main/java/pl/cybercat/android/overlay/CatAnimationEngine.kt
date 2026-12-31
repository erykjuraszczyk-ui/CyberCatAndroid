package pl.cybercat.android.overlay

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import pl.cybercat.android.behavior.CatMotionState

/** A time-based pose used by the overlay renderer. Values are in canvas units/degrees. */
data class CatAnimationFrame(
    val bodyOffsetY: Float,
    val bodyScale: Float,
    val bodyRotation: Float,
    val tailAngle: Float,
    val earTilt: Float,
    val blink: Float
)

/**
 * Smooth deterministic idle/walk/run animation. It uses elapsed frame time rather
 * than frame counts, so animation speed remains stable when Android drops frames.
 */
class CatAnimationEngine(
    private val blinkPeriodMs: Long = 4_300L,
    private val blinkDurationMs: Long = 150L
) {
    init {
        require(blinkPeriodMs > blinkDurationMs && blinkDurationMs > 0L)
    }

    fun frameAt(nowMs: Long, motion: CatMotionState): CatAnimationFrame {
        val seconds = nowMs.coerceAtLeast(0L) / 1_000f
        val breath = sin(seconds * (2.0 * PI / 3.2)).toFloat()
        val step = abs(sin(seconds * (2.0 * PI / when (motion) {
            CatMotionState.RUN -> 0.34
            CatMotionState.WALK -> 0.62
            CatMotionState.IDLE -> 1.7
        }))).toFloat()

        val bob = when (motion) {
            CatMotionState.IDLE -> breath * 1.15f
            CatMotionState.WALK -> step * 2.1f
            CatMotionState.RUN -> step * 3.6f
        }
        val blinkPhase = nowMs.coerceAtLeast(0L) % blinkPeriodMs
        val blink = when {
            blinkPhase < blinkDurationMs / 2L ->
                blinkPhase.toFloat() / (blinkDurationMs / 2f)
            blinkPhase < blinkDurationMs ->
                (blinkDurationMs - blinkPhase).toFloat() / (blinkDurationMs / 2f)
            else -> 0f
        }.coerceIn(0f, 1f)

        return CatAnimationFrame(
            bodyOffsetY = -bob,
            bodyScale = 1f + breath * 0.012f,
            bodyRotation = sin(seconds * 1.35).toFloat() * if (motion == CatMotionState.IDLE) 1.0f else 1.8f,
            tailAngle = sin(seconds * 2.4).toFloat() * 10f + sin(seconds * 4.8).toFloat() * 2.5f,
            earTilt = sin(seconds * 0.8).toFloat() * 1.2f,
            blink = blink
        )
    }
}
