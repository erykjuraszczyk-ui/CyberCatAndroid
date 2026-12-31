package pl.cybercat.android.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.cybercat.android.pet.PetAction

class AssistantCommandParserTest {

    @Test
    fun parsesPolishSettingsCommandWithDiacritics() {
        assertTrue(
            AssistantCommandParser.parse("Otwórz ustawienia telefonu") is
                AssistantCommand.OpenSettings
        )
    }

    @Test
    fun parsesYoutubeAndCameraCommands() {
        assertTrue(AssistantCommandParser.parse("Otwórz YouTube") is AssistantCommand.OpenYouTube)
        assertTrue(AssistantCommandParser.parse("Uruchom aparat") is AssistantCommand.OpenCamera)
    }

    @Test
    fun parsesPetCareActions() {
        assertEquals(AssistantCommand.Care(PetAction.PET), AssistantCommandParser.parse("Pogłaszcz kotka"))
        assertEquals(AssistantCommand.Care(PetAction.SNACK), AssistantCommandParser.parse("Daj mu przekąskę"))
        assertEquals(AssistantCommand.Care(PetAction.PLAY), AssistantCommandParser.parse("Pobaw się z kotkiem"))
        assertEquals(AssistantCommand.Care(PetAction.REST), AssistantCommandParser.parse("Kotek, czas odpocząć"))
    }

    @Test
    fun parsesTimerInMinutesAndSeconds() {
        assertEquals(AssistantCommand.SetTimer(300), AssistantCommandParser.parse("Ustaw minutnik na 5 minut"))
        assertEquals(AssistantCommand.SetTimer(45), AssistantCommandParser.parse("Timer 45 sekund"))
    }

    @Test
    fun rejectsOutOfRangeTimerAndUnknownCommand() {
        assertTrue(AssistantCommandParser.parse("Ustaw timer na 2000 minut") is AssistantCommand.Unknown)
        assertTrue(AssistantCommandParser.parse("Zrób mi kanapkę") is AssistantCommand.Unknown)
    }

    @Test
    fun parsesGreetingAndHelp() {
        assertTrue(AssistantCommandParser.parse("Cześć kotku") is AssistantCommand.Greeting)
        assertTrue(AssistantCommandParser.parse("Co potrafisz?") is AssistantCommand.Help)
    }
}
