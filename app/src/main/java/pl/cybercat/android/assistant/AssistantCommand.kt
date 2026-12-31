package pl.cybercat.android.assistant

import pl.cybercat.android.pet.PetAction

sealed class AssistantCommand {
    object OpenSettings : AssistantCommand()
    object OpenYouTube : AssistantCommand()
    object OpenCamera : AssistantCommand()
    object OpenCalendar : AssistantCommand()
    object OpenBrowser : AssistantCommand()
    object ShowPetStatus : AssistantCommand()
    object Help : AssistantCommand()
    object Greeting : AssistantCommand()
    data class SetTimer(val seconds: Int) : AssistantCommand()
    data class Care(val action: PetAction) : AssistantCommand()
    object Unknown : AssistantCommand()
}
