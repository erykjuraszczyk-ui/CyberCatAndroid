package pl.cybercat.android.overlay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LaserGameDifficultyTest {
    @Test fun difficultyCyclesInAStableOrder() {
        assertEquals(LaserGameDifficulty.STANDARD, LaserGameDifficulty.RELAXED.next())
        assertEquals(LaserGameDifficulty.QUICK, LaserGameDifficulty.STANDARD.next())
        assertEquals(LaserGameDifficulty.RELAXED, LaserGameDifficulty.QUICK.next())
    }

    @Test fun harderModesUseSmallerTargetsAndTighterCatchRadius() {
        assertTrue(LaserGameDifficulty.RELAXED.targetSizeDp > LaserGameDifficulty.STANDARD.targetSizeDp)
        assertTrue(LaserGameDifficulty.STANDARD.targetSizeDp > LaserGameDifficulty.QUICK.targetSizeDp)
        assertTrue(LaserGameDifficulty.RELAXED.catchRadiusDp > LaserGameDifficulty.QUICK.catchRadiusDp)
    }

    @Test fun harderModesIncreaseChaseSpeed() {
        assertTrue(LaserGameDifficulty.RELAXED.chaseSpeedDpPerSecond < LaserGameDifficulty.STANDARD.chaseSpeedDpPerSecond)
        assertTrue(LaserGameDifficulty.STANDARD.chaseSpeedDpPerSecond < LaserGameDifficulty.QUICK.chaseSpeedDpPerSecond)
    }
}
