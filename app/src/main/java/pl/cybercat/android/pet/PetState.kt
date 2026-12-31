package pl.cybercat.android.pet

/**
 * Local Tamagotchi state. All needs are presentation/gameplay values;
 * they do not represent real health or a real animal.
 */
data class PetState(
    val energy: Int = 85,
    val happiness: Int = 80,
    val curiosity: Int = 65,
    val satiety: Int = 80,
    val bond: Int = 0,
    val experience: Int = 0,
    val level: Int = 1,
    val lastUpdatedAtEpochMs: Long = 0L
) {
    fun normalized(): PetState = copy(
        energy = energy.coerceIn(0, 100),
        happiness = happiness.coerceIn(0, 100),
        curiosity = curiosity.coerceIn(0, 100),
        satiety = satiety.coerceIn(0, 100),
        bond = bond.coerceIn(0, 100),
        experience = experience.coerceAtLeast(0),
        level = level.coerceAtLeast(1)
    )
}

enum class PetAction {
    PET,
    SNACK,
    PLAY,
    REST
}
