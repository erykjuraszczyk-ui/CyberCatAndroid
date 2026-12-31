package pl.cybercat.android.behavior

import kotlin.math.roundToInt
import kotlin.random.Random

enum class CatMotionState {
    IDLE,
    WALK,
    RUN
}

data class CatMotionFrame(
    val x: Int,
    val y: Int,
    val direction: Int,
    val state: CatMotionState
)

/**
 * Lightweight horizontal movement controller.
 * Position is expressed in physical pixels; speed is density-independent.
 */
class CatMotionEngine(
    startX: Int,
    startY: Int,
    private val density: Float,
    private val random: Random = Random.Default
) {
    private var x = startX.toFloat()
    private var y = startY
    private var direction = 1
    private var state = CatMotionState.IDLE
    private var stateUntilMs = 0L

    fun moveTo(newX: Int, newY: Int) {
        x = newX.toFloat()
        y = newY
        state = CatMotionState.IDLE
        stateUntilMs = 0L
    }

    fun step(
        minX: Int,
        maxX: Int,
        nowMs: Long,
        deltaMs: Long
    ): CatMotionFrame {
        val safeMaxX = maxOf(minX, maxX)
        x = x.coerceIn(minX.toFloat(), safeMaxX.toFloat())

        if (nowMs >= stateUntilMs) {
            state = when (random.nextInt(100)) {
                in 0..19 -> CatMotionState.IDLE
                in 20..39 -> CatMotionState.RUN
                else -> CatMotionState.WALK
            }
            stateUntilMs = nowMs + random.nextLong(900L, 2800L)
            if (random.nextBoolean()) direction *= -1
        }

        if (state != CatMotionState.IDLE && safeMaxX > minX) {
            val speedDpPerSecond = if (state == CatMotionState.RUN) 112f else 46f
            val distance = speedDpPerSecond * density *
                (deltaMs.coerceIn(0L, 100L) / 1000f)

            x += direction * distance

            if (x >= safeMaxX) {
                x = safeMaxX.toFloat()
                direction = -1
                state = CatMotionState.IDLE
                stateUntilMs = nowMs + 450L
            } else if (x <= minX) {
                x = minX.toFloat()
                direction = 1
                state = CatMotionState.IDLE
                stateUntilMs = nowMs + 450L
            }
        }

        return CatMotionFrame(
            x = x.roundToInt(),
            y = y,
            direction = direction,
            state = state
        )
    }
}
