package pl.cybercat.android.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import pl.cybercat.android.behavior.CatEmotion
import pl.cybercat.android.behavior.CatMotionState

/**
 * Compact, transparent overlay surface.
 *
 * When emotion PNGs are installed in assets/cybercat/emotions/, the renderer
 * displays them. Until then it draws a lightweight vector-style fallback cat.
 */
class CatOverlayView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val bitmapCache = mutableMapOf<CatEmotion, Bitmap?>()
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    var emotion: CatEmotion = CatEmotion.CALM
        private set
    var motionState: CatMotionState = CatMotionState.IDLE
        private set
    var direction: Int = 1
        private set

    var windowX: Int = 0
    var windowY: Int = 0
    var onTap: (() -> Unit)? = null
    var onUserDrag: ((x: Int, y: Int, dragging: Boolean) -> Unit)? = null

    private var emotionTransitionStartedAtMs = 0L
    private var downRawX = 0f
    private var downRawY = 0f
    private var downWindowX = 0
    private var downWindowY = 0
    private var dragging = false

    fun setEmotion(value: CatEmotion) {
        if (emotion != value) {
            emotion = value
            emotionTransitionStartedAtMs = SystemClock.uptimeMillis()
            invalidate()
        }
    }

    fun setMotion(state: CatMotionState, facing: Int) {
        motionState = state
        direction = if (facing < 0) -1 else 1
        invalidate()
    }

    fun setWindowPosition(x: Int, y: Int) {
        windowX = x
        windowY = y
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val target = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val elapsed = SystemClock.uptimeMillis() - emotionTransitionStartedAtMs
        val progress = if (emotionTransitionStartedAtMs == 0L) 1f
            else (elapsed.toFloat() / EMOTION_TRANSITION_MS).coerceIn(0f, 1f)
        val eased = progress * progress * (3f - 2f * progress)
        val scale = 0.94f + (0.06f * eased)

        canvas.save()
        canvas.scale(scale, scale, width / 2f, height / 2f)
        if (direction < 0) canvas.scale(-1f, 1f, width / 2f, height / 2f)

        val bitmap = loadEmotionBitmap(emotion)
        if (bitmap != null) {
            paint.alpha = (135 + 120 * eased).toInt().coerceIn(0, 255)
            canvas.drawBitmap(bitmap, null, target, paint)
            paint.alpha = 255
        } else {
            val layer = canvas.saveLayerAlpha(target, (135 + 120 * eased).toInt().coerceIn(0, 255))
            drawFallbackCat(canvas)
            canvas.restoreToCount(layer)
        }
        canvas.restore()
    }

    private fun loadEmotionBitmap(value: CatEmotion): Bitmap? {
        if (bitmapCache.containsKey(value)) return bitmapCache[value]

        val bitmap = try {
            context.assets.open(value.assetPath).use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (_: Exception) {
            null
        }
        bitmapCache[value] = bitmap
        return bitmap
    }

    private fun drawFallbackCat(canvas: Canvas) {
        if (width <= 0 || height <= 0) return

        val now = SystemClock.uptimeMillis()
        val livelyEmotion = emotion in setOf(
            CatEmotion.JOY,
            CatEmotion.EXCITEMENT,
            CatEmotion.AMUSEMENT,
            CatEmotion.MISCHIEF,
            CatEmotion.CURIOSITY,
            CatEmotion.ANTICIPATION
        )
        val bob = if (motionState == CatMotionState.IDLE && !livelyEmotion) {
            0f
        } else {
            kotlin.math.sin(now / 115.0).toFloat() * if (livelyEmotion) 3.2f else 2.2f
        }

        canvas.save()
        canvas.scale(width / 128f, height / 128f)
        if (direction < 0) canvas.scale(-1f, 1f, 64f, 64f)
        canvas.translate(0f, bob)

        // Segmented tail, drawn behind the body.
        val tail = Path().apply {
            moveTo(83f, 91f)
            cubicTo(111f, 105f, 116f, 76f, 98f, 69f)
            cubicTo(91f, 65f, 94f, 56f, 101f, 57f)
        }
        stroke(canvas, tail, Color.rgb(24, 31, 48), 11f)
        stroke(canvas, tail, CYAN, 3f)
        circle(canvas, 101f, 57f, 3.2f, MAGENTA)

        // Body and paws.
        oval(canvas, RectF(39f, 76f, 89f, 119f), DARK, CYAN, 2.2f)
        oval(canvas, RectF(37f, 101f, 61f, 119f), DARK, CYAN, 1.5f)
        oval(canvas, RectF(67f, 101f, 91f, 119f), DARK, MAGENTA, 1.5f)

        // Ears.
        val leftEar = Path().apply {
            moveTo(34f, 43f)
            lineTo(38f, 7f)
            lineTo(61f, 31f)
            close()
        }
        val rightEar = Path().apply {
            moveTo(67f, 31f)
            lineTo(92f, 7f)
            lineTo(96f, 44f)
            close()
        }
        fillPath(canvas, leftEar, DARK, CYAN, 2.5f)
        fillPath(canvas, rightEar, DARK, MAGENTA, 2.5f)

        val leftInner = Path().apply {
            moveTo(41f, 31f)
            lineTo(41f, 17f)
            lineTo(53f, 31f)
            close()
        }
        val rightInner = Path().apply {
            moveTo(77f, 31f)
            lineTo(89f, 17f)
            lineTo(90f, 31f)
            close()
        }
        fillPath(canvas, leftInner, Color.rgb(0, 112, 145), CYAN, 1f)
        fillPath(canvas, rightInner, Color.rgb(119, 22, 111), MAGENTA, 1f)

        // Head shell.
        oval(canvas, RectF(29f, 25f, 99f, 91f), DARK, Color.rgb(76, 91, 116), 2.2f)
        strokeLine(canvas, 64f, 28f, 64f, 40f, CYAN, 1.4f)

        drawEyes(canvas, now)
        drawMouth(canvas)

        // Small cyber cheek marks.
        strokeLine(canvas, 33f, 68f, 40f, 65f, CYAN, 1.6f)
        strokeLine(canvas, 88f, 65f, 95f, 68f, MAGENTA, 1.6f)

        canvas.restore()
    }

    private fun drawEyes(canvas: Canvas, now: Long) {
        val closedByEmotion = emotion in setOf(
            CatEmotion.CALM,
            CatEmotion.SLEEPINESS,
            CatEmotion.BOREDOM,
            CatEmotion.RELIEF,
            CatEmotion.TENDERNESS
        )
        val angry = emotion in setOf(
            CatEmotion.ANGER,
            CatEmotion.IRRITATION,
            CatEmotion.FRUSTRATION,
            CatEmotion.IMPATIENCE
        )
        val surprised = emotion in setOf(
            CatEmotion.SURPRISE,
            CatEmotion.FEAR,
            CatEmotion.AMAZEMENT
        )
        val blinking = now % 3900L in 0L..115L

        if (closedByEmotion || blinking) {
            val left = Path().apply {
                moveTo(43f, 57f)
                quadTo(51f, 64f, 59f, 56f)
            }
            val right = Path().apply {
                moveTo(69f, 56f)
                quadTo(77f, 64f, 85f, 57f)
            }
            stroke(canvas, left, CYAN, 3f)
            stroke(canvas, right, MAGENTA, 3f)
            return
        }

        val eyeHeight = if (angry) 9f else if (surprised) 17f else 14f
        val leftEye = RectF(42f, 49f, 60f, 49f + eyeHeight)
        val rightEye = RectF(68f, 49f, 86f, 49f + eyeHeight)

        fillOval(canvas, leftEye, CYAN)
        fillOval(canvas, rightEye, MAGENTA)
        circle(canvas, 52f, 56f, if (surprised) 4f else 3.3f, Color.rgb(10, 16, 29))
        circle(canvas, 78f, 56f, if (surprised) 4f else 3.3f, Color.rgb(10, 16, 29))
        circle(canvas, 53f, 53f, 1.8f, Color.WHITE)
        circle(canvas, 79f, 53f, 1.8f, Color.WHITE)

        if (angry) {
            strokeLine(canvas, 42f, 47f, 59f, 51f, MAGENTA, 2.8f)
            strokeLine(canvas, 69f, 51f, 86f, 47f, CYAN, 2.8f)
        }
    }

    private fun drawMouth(canvas: Canvas) {
        val path = Path().apply {
            when (emotion) {
                CatEmotion.ANGER, CatEmotion.IRRITATION, CatEmotion.FRUSTRATION -> {
                    moveTo(57f, 76f)
                    lineTo(64f, 72f)
                    lineTo(71f, 76f)
                }
                CatEmotion.SADNESS, CatEmotion.LONGING, CatEmotion.FEAR -> {
                    moveTo(56f, 78f)
                    quadTo(64f, 69f, 72f, 78f)
                }
                CatEmotion.SURPRISE, CatEmotion.AMAZEMENT -> {
                    moveTo(60f, 73f)
                    quadTo(64f, 84f, 68f, 73f)
                }
                else -> {
                    moveTo(56f, 73f)
                    quadTo(64f, 81f, 72f, 73f)
                }
            }
        }
        stroke(canvas, path, Color.WHITE, 2f)
        val nose = Path().apply {
            moveTo(61f, 68f)
            lineTo(67f, 68f)
            lineTo(64f, 72f)
            close()
        }
        fillPath(canvas, nose, MAGENTA, MAGENTA, 0f)
    }

    private fun oval(canvas: Canvas, rect: RectF, fill: Int, edge: Int, strokeWidth: Float) {
        paint.style = Paint.Style.FILL
        paint.color = fill
        canvas.drawOval(rect, paint)
        if (strokeWidth > 0f) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = strokeWidth
            paint.color = edge
            canvas.drawOval(rect, paint)
        }
    }

    private fun fillOval(canvas: Canvas, rect: RectF, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        canvas.drawOval(rect, paint)
    }

    private fun circle(canvas: Canvas, x: Float, y: Float, radius: Float, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        canvas.drawCircle(x, y, radius, paint)
    }

    private fun stroke(canvas: Canvas, path: Path, color: Int, width: Float) {
        paint.style = Paint.Style.STROKE
        paint.color = color
        paint.strokeWidth = width
        canvas.drawPath(path, paint)
    }

    private fun strokeLine(
        canvas: Canvas,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        color: Int,
        width: Float
    ) {
        paint.style = Paint.Style.STROKE
        paint.color = color
        paint.strokeWidth = width
        canvas.drawLine(x1, y1, x2, y2, paint)
    }

    private fun fillPath(
        canvas: Canvas,
        path: Path,
        fill: Int,
        edge: Int,
        strokeWidth: Float
    ) {
        paint.style = Paint.Style.FILL
        paint.color = fill
        canvas.drawPath(path, paint)
        if (strokeWidth > 0f) {
            paint.style = Paint.Style.STROKE
            paint.color = edge
            paint.strokeWidth = strokeWidth
            canvas.drawPath(path, paint)
        }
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
                if (!dragging && (kotlin.math.abs(dx) > touchSlop ||
                            kotlin.math.abs(dy) > touchSlop)
                ) {
                    dragging = true
                }
                if (dragging) {
                    onUserDrag?.invoke(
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
                    onUserDrag?.invoke(
                        downWindowX + dx.toInt(),
                        downWindowY + dy.toInt(),
                        false
                    )
                } else {
                    performClick()
                    onTap?.invoke()
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                if (dragging) onUserDrag?.invoke(windowX, windowY, false)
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

    companion object {
        private const val EMOTION_TRANSITION_MS = 220f
        private const val CYAN = 0xFF00E5FF.toInt()
        private const val MAGENTA = 0xFFFF36C9.toInt()
        private const val DARK = 0xFF171C2A.toInt()
    }
}
