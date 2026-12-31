package pl.cybercat.android.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

class CatScreenBoundsTest {
    @Test fun keepsTheWholeCatInsideTheUsableDisplay() {
        val bounds = CatScreenBounds.calculate(
            screenWidth = 1080,
            screenHeight = 2400,
            catSize = 468,
            insets = CatScreenInsets(left = 0, top = 72, right = 0, bottom = 96),
            margin = 12
        )
        assertEquals(12, bounds.minX)
        assertEquals(600, bounds.maxX)
        assertEquals(84, bounds.minY)
        assertEquals(1_824, bounds.maxY)
    }

    @Test fun tinyDisplayStillProducesAValidSinglePointRange() {
        val bounds = CatScreenBounds.calculate(
            screenWidth = 200,
            screenHeight = 220,
            catSize = 300,
            insets = CatScreenInsets(top = 20, bottom = 20),
            margin = 8
        )
        assertEquals(bounds.minX, bounds.maxX)
        assertEquals(bounds.minY, bounds.maxY)
    }
}
