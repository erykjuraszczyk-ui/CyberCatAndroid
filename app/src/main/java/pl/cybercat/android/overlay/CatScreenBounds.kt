package pl.cybercat.android.overlay

/** System UI / cutout insets measured in physical display pixels. */
data class CatScreenInsets(
    val left: Int = 0,
    val top: Int = 0,
    val right: Int = 0,
    val bottom: Int = 0
)

/** Safe area in which the full floating cat window can move without clipping. */
data class CatScreenBounds(
    val minX: Int,
    val maxX: Int,
    val minY: Int,
    val maxY: Int
) {
    companion object {
        fun calculate(
            screenWidth: Int,
            screenHeight: Int,
            catSize: Int,
            insets: CatScreenInsets,
            margin: Int
        ): CatScreenBounds {
            val safeMinX = (insets.left + margin).coerceAtLeast(0)
            val safeMinY = (insets.top + margin).coerceAtLeast(0)
            val safeMaxX = (screenWidth - insets.right - margin - catSize).coerceAtLeast(safeMinX)
            val safeMaxY = (screenHeight - insets.bottom - margin - catSize).coerceAtLeast(safeMinY)
            return CatScreenBounds(safeMinX, safeMaxX, safeMinY, safeMaxY)
        }
    }
}
