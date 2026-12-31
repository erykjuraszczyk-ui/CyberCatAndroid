package pl.cybercat.android.behavior

import kotlin.random.Random
import pl.cybercat.android.pet.PetAction

enum class CatRoutineBehavior(val emotion: CatEmotion) {
    GREET(CatEmotion.GRATITUDE),
    EXPLORE(CatEmotion.CURIOSITY),
    PLAY(CatEmotion.MISCHIEF),
    GROOM(CatEmotion.TENDERNESS),
    REST(CatEmotion.RELIEF),
    NAP(CatEmotion.SLEEPINESS),
    WATCH(CatEmotion.FOCUS)
}

data class CatRoutineContext(
    val hourOfDay: Int,
    val inactiveForMs: Long,
    val energy: Int,
    val happiness: Int,
    val curiosity: Int,
    val affection: Int,
    val playfulness: Int,
    val calmness: Int,
    val independence: Int,
    val preferredAction: PetAction? = null,
    val habitConfidence: Int = 0
) {
    fun normalized(): CatRoutineContext = copy(
        hourOfDay = hourOfDay.coerceIn(0, 23),
        inactiveForMs = inactiveForMs.coerceAtLeast(0L),
        energy = energy.coerceIn(0, 100),
        happiness = happiness.coerceIn(0, 100),
        curiosity = curiosity.coerceIn(0, 100),
        affection = affection.coerceIn(0, 100),
        playfulness = playfulness.coerceIn(0, 100),
        calmness = calmness.coerceIn(0, 100),
        independence = independence.coerceIn(0, 100),
        habitConfidence = habitConfidence.coerceIn(0, 100)
    )
}

/**
 * Low-frequency autonomous routine selector.
 * It only proposes visual behavior and never changes gameplay needs or launches apps.
 */
class CatRoutineEngine(
    private val random: Random = Random.Default,
    private val minimumInactivityMs: Long = MINIMUM_INACTIVITY_MS
) {
    private var nextDecisionAtMs = 0L

    @Synchronized
    fun decide(nowElapsedMs: Long, context: CatRoutineContext): CatRoutineBehavior? {
        if (nowElapsedMs < nextDecisionAtMs) return null

        val state = context.normalized()
        if (state.inactiveForMs < minimumInactivityMs) return null

        nextDecisionAtMs = nowElapsedMs + random.nextLong(
            MIN_COOLDOWN_MS,
            MAX_COOLDOWN_MS + 1L
        )

        return when {
            state.energy <= 20 -> if (state.hourOfDay < 6 || state.hourOfDay >= 22) {
                CatRoutineBehavior.NAP
            } else {
                CatRoutineBehavior.REST
            }

            state.hourOfDay < 6 || state.hourOfDay >= 23 -> CatRoutineBehavior.NAP
            state.happiness <= 25 -> CatRoutineBehavior.GREET
            state.habitConfidence >= 40 && state.preferredAction == PetAction.PLAY && state.energy >= 35 ->
                CatRoutineBehavior.PLAY
            state.habitConfidence >= 40 && state.preferredAction == PetAction.PET ->
                CatRoutineBehavior.GREET
            state.habitConfidence >= 45 && state.preferredAction == PetAction.REST && state.energy <= 72 ->
                CatRoutineBehavior.REST
            state.habitConfidence >= 45 && state.preferredAction == PetAction.SNACK && state.curiosity >= 35 ->
                CatRoutineBehavior.EXPLORE
            state.playfulness >= 95 -> CatRoutineBehavior.PLAY
            state.playfulness >= 68 && random.nextInt(100) < 58 -> CatRoutineBehavior.PLAY
            state.curiosity >= 68 && random.nextInt(100) < 62 -> CatRoutineBehavior.EXPLORE
            state.calmness >= 68 && random.nextInt(100) < 70 -> CatRoutineBehavior.GROOM
            state.hourOfDay in 6..9 && state.affection >= 55 -> CatRoutineBehavior.GREET
            state.hourOfDay in 17..21 && state.playfulness >= 50 -> CatRoutineBehavior.PLAY
            state.independence >= 70 -> CatRoutineBehavior.WATCH
            else -> CatRoutineBehavior.EXPLORE
        }
    }

    @Synchronized
    fun resetCooldown(nowElapsedMs: Long = 0L) {
        nextDecisionAtMs = nowElapsedMs + MIN_COOLDOWN_MS
    }

    companion object {
        const val MINIMUM_INACTIVITY_MS = 90_000L
        const val MIN_COOLDOWN_MS = 45_000L
        const val MAX_COOLDOWN_MS = 75_000L
    }
}
