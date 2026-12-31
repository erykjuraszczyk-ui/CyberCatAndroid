package pl.cybercat.android.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.MotionEvent
import android.view.View
import pl.cybercat.android.world.CatWorldObjectType
import kotlin.math.PI
import kotlin.math.sin

/** Small, self-contained touch target for world discoveries. */
class CatWorldObjectView(context: Context, private val objectType: CatWorldObjectType) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    var onDiscovered: (() -> Unit)? = null
    private var startAtMs = System.currentTimeMillis()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val pulse = (sin((System.currentTimeMillis() - startAtMs) / 360.0 * 2.0 * PI).toFloat() + 1f) / 2f
        val radius = minOf(width, height) * (0.25f + pulse * 0.035f)
        val color = when (objectType) {
            CatWorldObjectType.NEON_FLOWER -> Color.rgb(255, 70, 190)
            CatWorldObjectType.DATA_ORB -> Color.rgb(50, 225, 255)
            CatWorldObjectType.ICE_CRYSTAL -> Color.rgb(135, 205, 255)
            CatWorldObjectType.STAR -> Color.rgb(255, 220, 95)
            CatWorldObjectType.RAIN_DROP -> Color.rgb(75, 170, 255)
        }

        paint.style = Paint.Style.FILL
        paint.color = Color.argb(28, Color.red(color), Color.green(color), Color.blue(color))
        canvas.drawCircle(cx, cy, radius * 2.7f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = (width * 0.045f).coerceAtLeast(1.5f)
        paint.color = color
        canvas.drawCircle(cx, cy, radius * 1.65f, paint)

        paint.style = Paint.Style.FILL
        paint.color = color
        when (objectType) {
            CatWorldObjectType.NEON_FLOWER -> drawFlower(canvas, cx, cy, radius)
            CatWorldObjectType.DATA_ORB -> {
                canvas.drawCircle(cx, cy, radius, paint)
                paint.color = Color.WHITE
                canvas.drawCircle(cx - radius * 0.28f, cy - radius * 0.3f, radius * 0.25f, paint)
            }
            CatWorldObjectType.ICE_CRYSTAL -> drawCrystal(canvas, cx, cy, radius)
            CatWorldObjectType.STAR -> drawStar(canvas, cx, cy, radius)
            CatWorldObjectType.RAIN_DROP -> {
                val drop = Path().apply {
                    moveTo(cx, cy - radius * 1.4f)
                    cubicTo(cx - radius * 0.2f, cy - radius * 0.5f, cx - radius * 1.1f, cy + radius * 0.4f, cx, cy + radius)
                    cubicTo(cx + radius * 1.1f, cy + radius * 0.4f, cx + radius * 0.2f, cy - radius * 0.5f, cx, cy - radius * 1.4f)
                    close()
                }
                canvas.drawPath(drop, paint)
            }
        }
        postInvalidateOnAnimation()
    }

    private fun drawFlower(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        for (i in 0 until 6) {
            val angle = i * (2.0 * PI / 6.0)
            canvas.drawCircle(cx + sin(angle).toFloat() * r * 0.82f, cy + kotlin.math.cos(angle).toFloat() * r * 0.82f, r * 0.42f, paint)
        }
        paint.color = Color.WHITE
        canvas.drawCircle(cx, cy, r * 0.35f, paint)
    }

    private fun drawCrystal(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val crystal = Path().apply {
            moveTo(cx, cy - r * 1.35f)
            lineTo(cx + r * 0.9f, cy - r * 0.25f)
            lineTo(cx + r * 0.55f, cy + r)
            lineTo(cx - r * 0.55f, cy + r)
            lineTo(cx - r * 0.9f, cy - r * 0.25f)
            close()
        }
        canvas.drawPath(crystal, paint)
        paint.color = Color.WHITE
        paint.strokeWidth = r * 0.12f
        canvas.drawLine(cx, cy - r, cx, cy + r * 0.65f, paint)
    }

    private fun drawStar(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val path = Path()
        for (i in 0 until 10) {
            val angle = -PI / 2.0 + i * PI / 5.0
            val radius = if (i % 2 == 0) r * 1.25f else r * 0.52f
            val x = cx + kotlin.math.cos(angle).toFloat() * radius
            val y = cy + sin(angle).toFloat() * radius
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        canvas.drawPath(path, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_UP) {
            performClick()
            onDiscovered?.invoke()
            return true
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
