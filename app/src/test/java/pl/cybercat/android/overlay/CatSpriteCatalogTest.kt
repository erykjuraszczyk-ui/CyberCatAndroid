package pl.cybercat.android.overlay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.cybercat.android.behavior.CatEmotion

class CatSpriteCatalogTest {
    @Test fun everyCanonicalEmotionResolvesToAnExistingSprite() {
        CatEmotion.values().forEach { emotion ->
            assertTrue("${emotion.name} maps outside the 16-image pack",
                CatSpriteCatalog.spriteIndex(emotion) in 1..16)
        }
    }

    @Test fun primaryEmotionsKeepTheirIntendedArtwork() {
        assertEquals(1, CatSpriteCatalog.spriteIndex(CatEmotion.JOY))
        assertEquals(7, CatSpriteCatalog.spriteIndex(CatEmotion.ANGER))
        assertEquals(3, CatSpriteCatalog.spriteIndex(CatEmotion.CALM))
        assertEquals(14, CatSpriteCatalog.spriteIndex(CatEmotion.SURPRISE))
        assertEquals(13, CatSpriteCatalog.spriteIndex(CatEmotion.SLEEPINESS))
    }
}
