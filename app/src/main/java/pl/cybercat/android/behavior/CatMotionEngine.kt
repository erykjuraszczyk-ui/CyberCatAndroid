package pl.cybercat.android.behavior

import kotlin.math.sqrt
import kotlin.math.roundToInt
import kotlin.random.Random

enum class CatMotionState { IDLE, WALK, RUN }

data class CatMotionFrame(val x: Int, val y: Int, val direction: Int, val state: CatMotionState)

/** Time-based 2D roaming controller. Coordinates are physical screen pixels; speeds are density-independent. */
class CatMotionEngine(
    startX: Int,
    startY: Int,
    private val density: Float,
    private val random: Random = Random.Default
) {
    private var x = startX.toFloat()
    private var y = startY.toFloat()
    private var targetX = x
    private var targetY = y
    private var direction = 1
    private var state = CatMotionState.IDLE
    private var stateUntilMs = 0L
    private var nextUpperVerticalBand = true
    private var chaseSpeedDpPerSecond = DEFAULT_RUN_SPEED_DP_PER_SECOND

    init { require(density > 0f) }

    /** Holds the cat at its current position until another explicit target is set. */
    fun holdPosition() {
        targetX = x
        targetY = y
        state = CatMotionState.IDLE
        chaseSpeedDpPerSecond = DEFAULT_RUN_SPEED_DP_PER_SECOND
        stateUntilMs = Long.MAX_VALUE
    }

    fun moveTo(newX: Int, newY: Int) {
        x = newX.toFloat()
        y = newY.toFloat()
        targetX = x
        targetY = y
        state = CatMotionState.IDLE
        chaseSpeedDpPerSecond = DEFAULT_RUN_SPEED_DP_PER_SECOND
        stateUntilMs = 0L
    }

    /** Starts a short user-triggered chase toward a target, clamped to the safe screen area. */
    fun chaseTo(
        newX: Int,
        newY: Int,
        minX: Int,
        maxX: Int,
        minY: Int,
        maxY: Int,
        speedDpPerSecond: Float = DEFAULT_RUN_SPEED_DP_PER_SECOND
    ) {
        require(speedDpPerSecond > 0f)
        chaseSpeedDpPerSecond = speedDpPerSecond
        val safeMinX = minOf(minX, maxX)
        val safeMaxX = maxOf(minX, maxX)
        val safeMinY = minOf(minY, maxY)
        val safeMaxY = maxOf(minY, maxY)
        targetX = newX.coerceIn(safeMinX, safeMaxX).toFloat()
        targetY = newY.coerceIn(safeMinY, safeMaxY).toFloat()
        x = x.coerceIn(safeMinX.toFloat(), safeMaxX.toFloat())
        y = y.coerceIn(safeMinY.toFloat(), safeMaxY.toFloat())
        if (kotlin.math.abs(targetX - x) > 0.5f || kotlin.math.abs(targetY - y) > 0.5f) {
            state = CatMotionState.RUN
            stateUntilMs = Long.MAX_VALUE
            if (kotlin.math.abs(targetX - x) > 0.5f) direction = if (targetX < x) -1 else 1
        } else {
            state = CatMotionState.IDLE
            stateUntilMs = 0L
        }
    }

    fun step(
        minX: Int,
        maxX: Int,
        nowMs: Long,
        deltaMs: Long,
        energy: Int = 100,
        playfulness: Int = 50,
        calmness: Int = 50,
        minY: Int = Int.MIN_VALUE,
        maxY: Int = Int.MAX_VALUE
    ): CatMotionFrame {
        val safeMinX = minOf(minX, maxX)
        val safeMaxX = maxOf(minX, maxX)
        val horizontalOnly = minY == Int.MIN_VALUE && maxY == Int.MAX_VALUE
        val safeMinY = if (horizontalOnly) y.roundToInt() else minOf(minY, maxY)
        val safeMaxY = if (horizontalOnly) y.roundToInt() else maxOf(minY, maxY)

        x = x.coerceIn(safeMinX.toFloat(), safeMaxX.toFloat())
        y = y.coerceIn(safeMinY.toFloat(), safeMaxY.toFloat())
        targetX = targetX.coerceIn(safeMinX.toFloat(), safeMaxX.toFloat())
        targetY = targetY.coerceIn(safeMinY.toFloat(), safeMaxY.toFloat())

        if (state == CatMotionState.IDLE && nowMs >= stateUntilMs) {
            val choice = random.nextInt(100)
            val safeEnergy = energy.coerceIn(0, 100)
            val safePlayfulness = playfulness.coerceIn(0, 100)
            val safeCalmness = calmness.coerceIn(0, 100)
            val idleChance = when {
                safeEnergy <= 20 -> 76
                safeEnergy <= 40 -> 42
                else -> (14 + safeCalmness / 4).coerceIn(14, 39)
            }
            val runChance = when {
                safeEnergy <= 20 -> 0
                safeEnergy <= 40 -> 4
                else -> (10 + safePlayfulness / 3 - safeCalmness / 8).coerceIn(5, 35)
            }

            state = when {
                choice < idleChance -> CatMotionState.IDLE
                choice < idleChance + runChance -> CatMotionState.RUN
                else -> CatMotionState.WALK
            }
            if (state == CatMotionState.IDLE || (safeMaxX == safeMinX && safeMaxY == safeMinY)) {
                targetX = x
                targetY = y
                state = CatMotionState.IDLE
                stateUntilMs = nowMs + random.nextLong(900L, 2_500L)
            } else {
                chaseSpeedDpPerSecond = DEFAULT_RUN_SPEED_DP_PER_SECOND
                chooseRoamingTarget(safeMinX, safeMaxX, safeMinY, safeMaxY)
                stateUntilMs = nowMs + random.nextLong(1_800L, 4_600L)
            }
        }

        if (state != CatMotionState.IDLE) {
            val dx = targetX - x
            val dy = targetY - y
            val distance = sqrt(dx * dx + dy * dy)
            val speedDpPerSecond = when {
                state == CatMotionState.RUN -> chaseSpeedDpPerSecond
                energy <= 40 -> 28f
                else -> 43f
            }
            val stepDistance = speedDpPerSecond * density * (deltaMs.coerceIn(0L, 100L) / 1_000f)
            if (distance <= stepDistance || distance < 0.5f) {
                x = targetX
                y = targetY
                state = CatMotionState.IDLE
                stateUntilMs = nowMs + random.nextLong(350L, 850L)
            } else if (stepDistance > 0f) {
                x += dx / distance * stepDistance
                y += dy / distance * stepDistance
                if (kotlin.math.abs(dx) > 0.5f) direction = if (dx < 0f) -1 else 1
            }
        }

        x = x.coerceIn(safeMinX.toFloat(), safeMaxX.toFloat())
        y = y.coerceIn(safeMinY.toFloat(), safeMaxY.toFloat())
        return CatMotionFrame(x.roundToInt(), y.roundToInt(), direction, state)
    }

    private fun chooseRoamingTarget(minX: Int, maxX: Int, minY: Int, maxY: Int) {
        val verticalRange = maxY - minY
        val upperBandMax = minY + verticalRange / 4
        val lowerBandMin = maxY - verticalRange / 4
        val bandMinY = when {
            verticalRange <= 0 -> minY
            nextUpperVerticalBand -> minY
            else -> lowerBandMin
        }
        val bandMaxY = when {
            verticalRange <= 0 -> maxY
            nextUpperVerticalBand -> upperBandMax
            else -> maxY
        }
        if (verticalRange > 0) nextUpperVerticalBand = !nextUpperVerticalBand

        var bestX = x
        var bestY = y
        var bestDistance = -1f
        repeat(5) {
            val candidateX = randomCoordinate(minX, maxX)
            val candidateY = randomCoordinate(bandMinY, bandMaxY)
            val dx = candidateX - x
            val dy = candidateY - y
            val candidateDistance = sqrt(dx * dx + dy * dy)
            if (candidateDistance > bestDistance) {
                bestDistance = candidateDistance
                bestX = candidateX
                bestY = candidateY
            }
        }
        targetX = bestX
        targetY = bestY
        if (kotlin.math.abs(targetX - x) > 0.5f) direction = if (targetX < x) -1 else 1
    }

    private fun randomCoordinate(minimum: Int, maximum: Int): Float =
        if (maximum <= minimum) minimum.toFloat()
        else random.nextInt(minimum, maximum + 1).toFloat()

    private companion object {
        const val DEFAULT_RUN_SPEED_DP_PER_SECOND = 104f
    }
}
