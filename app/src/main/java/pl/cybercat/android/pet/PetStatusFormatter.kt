package pl.cybercat.android.pet

object PetStatusFormatter {
    fun summary(state: PetState): String = buildString {
        appendLine("POZIOM ${state.level}  •  XP ${state.experience % PetEngine.XP_PER_LEVEL}/${PetEngine.XP_PER_LEVEL}")
        appendLine("Energia: ${state.energy}%")
        appendLine("Zadowolenie: ${state.happiness}%")
        appendLine("Ciekawość: ${state.curiosity}%")
        appendLine("Sytość: ${state.satiety}%")
        append("Więź: ${state.bond}%")
    }
}
