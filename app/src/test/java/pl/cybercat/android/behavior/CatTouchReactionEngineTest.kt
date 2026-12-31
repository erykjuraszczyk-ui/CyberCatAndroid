package pl.cybercat.android.behavior

import org.junit.Assert.assertEquals
import org.junit.Test

class CatTouchReactionEngineTest {
    private val engine = CatTouchReactionEngine()

    @Test fun affectionateCatRespondsToHeadPettingWithLove() {
        val reaction = engine.react(CatTouchZone.HEAD, affection = 80, playfulness = 40, calmness = 40)
        assertEquals(CatEmotion.LOVE, reaction.emotion)
        assertEquals(CatTouchAction.GREET, reaction.action)
    }

    @Test fun cheeksTriggerASeparateNuzzleReaction() {
        val left = engine.react(CatTouchZone.LEFT_CHEEK, 40, 40, 40)
        val right = engine.react(CatTouchZone.RIGHT_CHEEK, 40, 40, 40)
        assertEquals(CatEmotion.TENDERNESS, left.emotion)
        assertEquals(CatTouchAction.Nuzzle, left.action)
        assertEquals(left.message, right.message)
    }

    @Test fun backReactionReflectsCalmness() {
        val calm = engine.react(CatTouchZone.BACK, 40, 40, 80)
        assertEquals(CatEmotion.RELIEF, calm.emotion)
        assertEquals(CatTouchAction.STRETCH, calm.action)
    }

    @Test fun pawsReactToPlayfulnessAndTailGetsAStartledReaction() {
        val paws = engine.react(CatTouchZone.PAWS, 40, 90, 40)
        val tail = engine.react(CatTouchZone.TAIL, 40, 40, 40)
        assertEquals(CatEmotion.EXCITEMENT, paws.emotion)
        assertEquals(CatEmotion.SURPRISE, tail.emotion)
        assertEquals(CatTouchAction.PLAYFUL, paws.action)
    }
}
