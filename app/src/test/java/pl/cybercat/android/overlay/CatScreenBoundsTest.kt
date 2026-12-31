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

    @Test fun smallLaserPointCanMoveCloserToDisplayEdgesThanTheCatWindow() {
        val insets = CatScreenInsets(left = 0, top = 72, right = 0, bottom = 96)
        val cat = CatScreenBounds.calculate(1080, 2400, 468, insets, 12)
        val laser = CatScreenBounds.calculate(1080, 2400, 90, insets, 12)
        assertEquals(true, laser.maxX > cat.maxX)
        assertEquals(true, laser.maxY > cat.maxY)
        assertEquals(cat.minX, laser.minX)
        assertEquals(cat.minY, laser.minY)
    }

}
