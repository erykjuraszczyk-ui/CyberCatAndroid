package pl.cybercat.android.overlay

import pl.cybercat.android.behavior.CatEmotion

/** Maps the 32 canonical feelings to the closest matching artwork in the 16-image pack. */
object CatSpriteCatalog {
    fun spriteIndex(emotion: CatEmotion): Int = when (emotion) {
        CatEmotion.JOY -> 1
        CatEmotion.SADNESS -> 6
        CatEmotion.ANGER -> 7
        CatEmotion.FEAR -> 14
        CatEmotion.CALM -> 3
        CatEmotion.DETERMINATION -> 15
        CatEmotion.EMBARRASSMENT -> 6
        CatEmotion.AMAZEMENT -> 12
        CatEmotion.PRIDE -> 16
        CatEmotion.SHAME -> 6
        CatEmotion.BOREDOM -> 13
        CatEmotion.EXCITEMENT -> 1
        CatEmotion.SURPRISE -> 14
        CatEmotion.LOVE -> 4
        CatEmotion.CURIOSITY -> 9
        CatEmotion.SLEEPINESS -> 13
        CatEmotion.GRATITUDE -> 4
        CatEmotion.TRUST -> 2
        CatEmotion.TENDERNESS -> 10
        CatEmotion.AMUSEMENT -> 5
        CatEmotion.MISCHIEF -> 4
        CatEmotion.SHYNESS -> 6
        CatEmotion.FRUSTRATION -> 7
        CatEmotion.IRRITATION -> 8
        CatEmotion.UNCERTAINTY -> 12
        CatEmotion.CONFUSION -> 9
        CatEmotion.FOCUS -> 15
        CatEmotion.ANTICIPATION -> 12
        CatEmotion.IMPATIENCE -> 8
        CatEmotion.RELIEF -> 3
        CatEmotion.LONGING -> 2
        CatEmotion.COMPASSION -> 10
    }
}
