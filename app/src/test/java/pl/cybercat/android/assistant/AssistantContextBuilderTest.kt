package pl.cybercat.android.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantContextBuilderTest {

    @Test
    fun addsPetAndPersonalityStateToPolishSystemContext() {
        val context = AssistantContextBuilder.build("Energia: 80%", "Ciekawość: 60")
        assertTrue(context.contains("Odpowiadaj po polsku"))
        assertTrue(context.contains("Energia: 80%"))
        assertTrue(context.contains("Ciekawość: 60"))
        assertTrue(context.contains("Nie twierdź, że wykonałeś akcję w Androidzie"))
    }

    @Test
    fun truncatesLongGameplayContext() {
        val petMarker = "~".repeat(2000)
        val personalityMarker = "^".repeat(2000)
        val context = AssistantContextBuilder.build(petMarker, personalityMarker)
        assertEquals(1000, context.count { it == '~' })
        assertEquals(1000, context.count { it == '^' })
    }
}
