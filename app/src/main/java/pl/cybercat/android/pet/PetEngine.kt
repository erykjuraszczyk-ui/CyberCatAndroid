package pl.cybercat.android.pet

/**
 * Deterministic Tamagotchi rules. The clock is injected so the rules are
 * straightforward to test without Android framework dependencies.
 */
class PetEngine(
    private val nowMs: () -> Long = { System.currentTimeMillis() }
) {
    fun refresh(state: PetState): PetState = advanceTo(state, nowMs())

    fun advanceTo(state: PetState, nowEpochMs: Long): PetState {
        val safeState = state.normalized()
        if (safeState.lastUpdatedAtEpochMs <= 0L) {
            return safeState.copy(lastUpdatedAtEpochMs = nowEpochMs)
        }

        val elapsedMs = (nowEpochMs - safeState.lastUpdatedAtEpochMs).coerceAtLeast(0L)
        val elapsedHours = (elapsedMs / HOUR_MS).coerceAtMost(MAX_OFFLINE_HOURS)
        if (elapsedHours == 0L) return safeState

        val hours = elapsedHours.toInt()
        return safeState.copy(
            energy = (safeState.energy - hours).coerceAtLeast(10),
            happiness = (safeState.happiness - hours).coerceAtLeast(10),
            curiosity = (safeState.curiosity - hours).coerceAtLeast(10),
            satiety = (safeState.satiety - (hours * 2)).coerceAtLeast(10),
            // Bond is intentionally persistent. A break from the app does not
            // erase the user's progress or punish them.
            lastUpdatedAtEpochMs = safeState.lastUpdatedAtEpochMs + elapsedHours * HOUR_MS
        )
    }

    fun apply(state: PetState, action: PetAction): PetState {
        val current = advanceTo(state, nowMs())
        val changed = when (action) {
            PetAction.PET -> current.copy(
                happiness = current.happiness + 5,
                bond = current.bond + 2,
                experience = current.experience + 2
            )
            PetAction.SNACK -> current.copy(
                satiety = current.satiety + 18,
                happiness = current.happiness + 3,
                experience = current.experience + 1
            )
            PetAction.PLAY -> current.copy(
                energy = (current.energy - 6).coerceAtLeast(10),
                happiness = current.happiness + 10,
                curiosity = current.curiosity + 8,
                bond = current.bond + 2,
                experience = current.experience + 5
            )
            PetAction.REST -> current.copy(
                energy = current.energy + 24,
                happiness = current.happiness + 2,
                experience = current.experience + 1
            )
        }

        val xp = changed.experience.coerceAtMost(MAX_EXPERIENCE)
        return changed.copy(
            experience = xp,
            level = (1 + xp / XP_PER_LEVEL).coerceAtMost(MAX_LEVEL),
            lastUpdatedAtEpochMs = nowMs()
        ).normalized()
    }

    companion object {
        const val HOUR_MS = 60L * 60L * 1000L
        const val XP_PER_LEVEL = 100
        const val MAX_LEVEL = 99
        const val MAX_EXPERIENCE = XP_PER_LEVEL * MAX_LEVEL
        private const val MAX_OFFLINE_HOURS = 72L
    }
}
