package pl.cybercat.android.behavior

/** Named touch regions on the Cyber Cat's visible character. */
enum class CatTouchZone(val polishLabel: String) {
    HEAD("głowa"),
    LEFT_CHEEK("lewy policzek"),
    RIGHT_CHEEK("prawy policzek"),
    BACK("grzbiet"),
    PAWS("łapki"),
    TAIL("ogon");

    companion object {
        fun fromPoint(x: Float, y: Float, width: Int, height: Int): CatTouchZone {
            if (width <= 0 || height <= 0) return HEAD
            val nx = (x / width).coerceIn(0f, 1f)
            val ny = (y / height).coerceIn(0f, 1f)
            return when {
                ny >= 0.76f -> PAWS
                nx >= 0.74f && ny in 0.43f..0.76f -> TAIL
                ny <= 0.46f && nx <= 0.23f -> LEFT_CHEEK
                ny <= 0.46f && nx >= 0.77f -> RIGHT_CHEEK
                ny <= 0.48f -> HEAD
                ny <= 0.76f -> BACK
                else -> PAWS
            }
        }
    }
}

enum class CatTouchAction { GREET, Nuzzle, STRETCH, PLAYFUL }

data class CatTouchReaction(
    val emotion: CatEmotion,
    val message: String,
    val action: CatTouchAction
)

class CatTouchReactionEngine {
    fun react(zone: CatTouchZone, affection: Int, playfulness: Int, calmness: Int): CatTouchReaction {
        val affectionValue = affection.coerceIn(0, 100)
        val playValue = playfulness.coerceIn(0, 100)
        val calmValue = calmness.coerceIn(0, 100)
        return when (zone) {
            CatTouchZone.HEAD -> CatTouchReaction(
                if (affectionValue >= 65) CatEmotion.LOVE else CatEmotion.GRATITUDE,
                if (affectionValue >= 65) "Głaskanie po głowie? Uwielbiam!" else "Mrr... tak jest dobrze.",
                CatTouchAction.GREET
            )
            CatTouchZone.LEFT_CHEEK, CatTouchZone.RIGHT_CHEEK -> CatTouchReaction(
                CatEmotion.TENDERNESS, "Policzek do policzka. Mrrr!", CatTouchAction.Nuzzle
            )
            CatTouchZone.BACK -> CatTouchReaction(
                if (calmValue >= 60) CatEmotion.RELIEF else CatEmotion.CALM,
                "Ooo, przyjemnie na grzbiecie.",
                CatTouchAction.STRETCH
            )
            CatTouchZone.PAWS -> CatTouchReaction(
                if (playValue >= 60) CatEmotion.EXCITEMENT else CatEmotion.AMUSEMENT,
                "Uwaga, łapki w trybie turbo!",
                CatTouchAction.PLAYFUL
            )
            CatTouchZone.TAIL -> CatTouchReaction(
                CatEmotion.SURPRISE, "Hej, mój neonowy ogonek!", CatTouchAction.PLAYFUL
            )
        }
    }
}
