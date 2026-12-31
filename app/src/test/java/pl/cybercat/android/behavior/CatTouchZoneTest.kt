package pl.cybercat.android.behavior

import org.junit.Assert.assertEquals
import org.junit.Test

class CatTouchZoneTest {
    @Test fun upperCenterIsTheHead() {
        assertEquals(CatTouchZone.HEAD, CatTouchZone.fromPoint(50f, 20f, 100, 100))
    }

    @Test fun upperLeftAndRightSidesAreSeparateCheeks() {
        assertEquals(CatTouchZone.LEFT_CHEEK, CatTouchZone.fromPoint(10f, 30f, 100, 100))
        assertEquals(CatTouchZone.RIGHT_CHEEK, CatTouchZone.fromPoint(90f, 30f, 100, 100))
    }

    @Test fun torsoLowerSideAndBottomMapToBackTailAndPaws() {
        assertEquals(CatTouchZone.BACK, CatTouchZone.fromPoint(50f, 60f, 100, 100))
        assertEquals(CatTouchZone.TAIL, CatTouchZone.fromPoint(90f, 60f, 100, 100))
        assertEquals(CatTouchZone.PAWS, CatTouchZone.fromPoint(50f, 90f, 100, 100))
    }

    @Test fun invalidViewSizeFallsBackToHead() {
        assertEquals(CatTouchZone.HEAD, CatTouchZone.fromPoint(30f, 30f, 0, 0))
    }

    @Test fun coordinatesOutsideTheViewAreClampedToAnEdgeZone() {
        assertEquals(CatTouchZone.PAWS, CatTouchZone.fromPoint(50f, 500f, 100, 100))
        assertEquals(CatTouchZone.HEAD, CatTouchZone.fromPoint(50f, -20f, 100, 100))
    }
}
