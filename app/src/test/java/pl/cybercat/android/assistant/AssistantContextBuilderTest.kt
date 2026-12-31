package pl.cybercat.android.assistant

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
        val context = AssistantContextBuilder.build("a".repeat(2000), "b".repeat(2000))
        assertTrue(context.length < 2600)
    }
}
