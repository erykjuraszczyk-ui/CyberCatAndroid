package pl.cybercat.android.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.cybercat.android.behavior.CatEmotion

class ModelReplyParserTest {
    @Test
    fun parsesReplyAndAllowListedEmotion() {
        val parsed = ModelReplyParser.parse("""{"reply":"Cześć!","emotion":"JOY"}""", "Cześć")
        assertEquals("Cześć!", parsed.text)
        assertEquals(CatEmotion.JOY, parsed.emotion)
    }

    @Test
    fun rejectsUnknownEmotionAndUsesLocalSignal() {
        val parsed = ModelReplyParser.parse("""{"reply":"Rozumiem.","emotion":"RUN_PHONE_COMMAND"}""", "Jest mi smutno")
        assertEquals("Rozumiem.", parsed.text)
        assertEquals(CatEmotion.COMPASSION, parsed.emotion)
    }

    @Test
    fun acceptsPlainTextAsSafeFallback() {
        val parsed = ModelReplyParser.parse("To zwykła odpowiedź.", "Dlaczego?")
        assertEquals("To zwykła odpowiedź.", parsed.text)
        assertEquals(CatEmotion.CURIOSITY, parsed.emotion)
    }

    @Test
    fun ignoresJsonWithoutReplyAndBoundsLongText() {
        val invalid = ModelReplyParser.parse("""{"emotion":"ANGER"}""", "Cześć")
        assertTrue(invalid.text.isNotBlank())
        val long = ModelReplyParser.parse("x".repeat(4000), "Cześć")
        assertEquals(2000, long.text.length)
    }
}
