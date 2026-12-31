package pl.cybercat.android.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.abs

/**
 * Small draggable laser target. Only this compact window receives touch,
 * leaving the rest of the phone screen fully interactive.
 */
class LaserPointerView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    var windowX: Int = 0
    var windowY: Int = 0
    var onPositionChanged: ((x: Int, y: Int, dragging: Boolean) -> Unit)? = null
    var onTap: (() -> Unit)? = null

    private var downRawX = 0f
    private var downRawY = 0f
    private var downWindowX = 0
    private var downWindowY = 0
    private var dragging = false

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = minOf(width, height) * 0.34f

        paint.shader = RadialGradient(
            cx, cy, radius * 2.2f,
            intArrayOf(Color.argb(150, 255, 40, 90), Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, radius * 2.2f, paint)
        paint.shader = null

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = (radius * 0.28f).coerceAtLeast(1.5f)
        paint.color = Color.rgb(255, 65, 110)
        canvas.drawCircle(cx, cy, radius * 1.22f, paint)

        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        canvas.drawCircle(cx, cy, radius * 0.58f, paint)
        paint.color = Color.rgb(255, 45, 98)
        canvas.drawCircle(cx, cy, radius * 0.34f, paint)
    }

    fun setWindowPosition(x: Int, y: Int) {
        windowX = x
        windowY = y
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                downWindowX = windowX
                downWindowY = windowY
                dragging = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downRawX
                val dy = event.rawY - downRawY
                if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                    dragging = true
                }
                if (dragging) {
                    onPositionChanged?.invoke(
                        downWindowX + dx.toInt(),
                        downWindowY + dy.toInt(),
                        true
                    )
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (dragging) {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    onPositionChanged?.invoke(
                        downWindowX + dx.toInt(),
                        downWindowY + dy.toInt(),
                        false
                    )
                } else {
                    performClick()
                    onTap?.invoke()
                }
                dragging = false
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                if (dragging) onPositionChanged?.invoke(windowX, windowY, false)
                dragging = false
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
