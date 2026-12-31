package pl.cybercat.android.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.cybercat.android.behavior.CatEmotion

class EmotionAwareReplyEngineTest {
    @Test
    fun detectsPolishEmotionalPhrasesAndAccents() {
        assertEquals(CatEmotion.COMPASSION, EmotionIntentClassifier.classify("Jest mi smutno"))
        assertEquals(CatEmotion.TENDERNESS, EmotionIntentClassifier.classify("Boję się"))
        assertEquals(CatEmotion.GRATITUDE, EmotionIntentClassifier.classify("Dziękuję!"))
        assertEquals(CatEmotion.SLEEPINESS, EmotionIntentClassifier.classify("Jestem zmęczony"))
    }

    @Test
    fun createsSafeOfflineSupportRepliesForEmotionalMessages() {
        val reply = EmotionAwareReplyEngine.respond("Jest mi przykro i smutno")
        assertNotNull(reply)
        assertEquals(CatEmotion.COMPASSION, reply?.emotion)
        assertTrue(reply?.text?.isNotBlank() == true)
    }

    @Test
    fun leavesOrdinaryUnknownQuestionToAssistantFallback() {
        assertNull(EmotionAwareReplyEngine.respond("Ile wynosi 17 razy 23?"))
    }
}
