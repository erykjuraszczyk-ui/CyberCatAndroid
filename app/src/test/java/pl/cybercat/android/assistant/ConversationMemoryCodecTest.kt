package pl.cybercat.android.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationMemoryCodecTest {
    @Test
    fun roundTripsRecentTurns() {
        val turns = listOf(ConversationTurn("Cześć", "Miau!"), ConversationTurn("Jak się masz?", "Dobrze, dzięki!"))
        assertEquals(turns, ConversationMemoryCodec.decode(ConversationMemoryCodec.encode(turns)))
    }

    @Test
    fun storesOnlyTheLatestEightTurns() {
        val turns = (1..12).map { ConversationTurn("u$it", "a$it") }
        val decoded = ConversationMemoryCodec.decode(ConversationMemoryCodec.encode(turns))
        assertEquals(8, decoded.size)
        assertEquals("u5", decoded.first().user)
        assertEquals("u12", decoded.last().user)
    }

    @Test
    fun truncatesFieldsAndRejectsOversizedOrMalformedData() {
        val decoded = ConversationMemoryCodec.decode(
            ConversationMemoryCodec.encode(listOf(ConversationTurn("u".repeat(1500), "a".repeat(1800))))
        )
        assertEquals(1000, decoded.single().user.length)
        assertEquals(1500, decoded.single().assistant.length)
        assertTrue(ConversationMemoryCodec.decode("x".repeat(70000)).isEmpty())
    }
}
