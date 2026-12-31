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
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import pl.cybercat.android.behavior.CatEmotion
import pl.cybercat.android.behavior.CatTouchZone
import pl.cybercat.android.behavior.CatMotionState
import pl.cybercat.android.world.CatDayPhase
import pl.cybercat.android.world.CatWorldEngine
import pl.cybercat.android.world.CatWorldState
import pl.cybercat.android.world.CatWorldWeather

/**
 * High-detail neon cyber-cat overlay.
 *
 * The renderer keeps the 32-emotion bitmap hook, but its built-in renderer is
 * now the primary visual: plated dark shell, heterochromia, neon circuitry and
 * a segmented tail. All animation is local and frame-time based.
 */
class CatOverlayView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val bitmapCache = mutableMapOf<CatEmotion, Bitmap?>()
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val animation = CatAnimationEngine()
    private var renderSize = 0f
    private var speechText: String? = null
    private var speechUntilMs = 0L
    private var activeAction = CatExpressiveAction.NONE
    private var actionStartedAtMs = 0L
    private var actionUntilMs = 0L
    private val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val worldPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var worldState: CatWorldState = CatWorldEngine().stateAt()
    private val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(event: MotionEvent): Boolean = true
        override fun onSingleTapConfirmed(event: MotionEvent): Boolean {
            val zone = detectTouchZone()
            if (this@CatOverlayView.onTouchZone != null) this@CatOverlayView.onTouchZone?.invoke(zone)
            else this@CatOverlayView.onTap?.invoke()
            return true
        }
        override fun onDoubleTap(event: MotionEvent): Boolean {
            this@CatOverlayView.onDoubleTap?.invoke()
            return true
        }
        override fun onLongPress(event: MotionEvent) { this@CatOverlayView.onLongPress?.invoke() }
    })
    private val spritePackStore = CatSpritePackStore(context)
    private val spriteCache = mutableMapOf<Int, Bitmap?>()
    private var previousSpriteIndex = CatSpriteCatalog.spriteIndex(CatEmotion.CALM)

    var emotion: CatEmotion = CatEmotion.CALM
        private set
    var motionState: CatMotionState = CatMotionState.IDLE
        private set
    var direction: Int = 1
        private set

    var windowX: Int = 0
    var windowY: Int = 0
    var onTap: (() -> Unit)? = null
    var onTouchZone: ((CatTouchZone) -> Unit)? = null
    var onDoubleTap: (() -> Unit)? = null
    var onLongPress: (() -> Unit)? = null
    var onSwipeGesture: ((Float, Float) -> Unit)? = null
    var onUserDrag: ((x: Int, y: Int, dragging: Boolean) -> Unit)? = null

    private var emotionTransitionStartedAtMs = 0L
    private var touchDownX = 0f
    private var touchDownY = 0f
    private var downRawX = 0f
    private var downRawY = 0f
    private var downWindowX = 0
    private var downWindowY = 0
    private var dragging = false

    private fun detectTouchZone(): CatTouchZone {
        if (speechText != null && SystemClock.uptimeMillis() >= speechUntilMs) speechText = null
        val bubbleHeight = if (speechText != null) dp(38).toFloat() else 0f
        val characterSize = minOf(width.toFloat(), (height.toFloat() - bubbleHeight).coerceAtLeast(1f))
        val characterLeft = (width - characterSize) / 2f
        var localX = touchDownX - characterLeft
        val localY = touchDownY - bubbleHeight
        if (direction < 0) localX = characterSize - localX
        return CatTouchZone.fromPoint(
            localX,
            localY,
            characterSize.toInt().coerceAtLeast(1),
            characterSize.toInt().coerceAtLeast(1)
        )
    }

    fun showSpeech(message: String, durationMs: Long = 2_400L) {
        speechText = message.trim().take(56).takeIf { it.isNotBlank() }
        speechUntilMs = SystemClock.uptimeMillis() + durationMs.coerceAtLeast(500L)
        invalidate()
    }

    fun playAction(action: CatExpressiveAction, durationMs: Long = 900L) {
        activeAction = action
        actionStartedAtMs = SystemClock.uptimeMillis()
        actionUntilMs = actionStartedAtMs + durationMs.coerceAtLeast(250L)
        invalidate()
    }

    fun setEmotion(value: CatEmotion) {
        if (emotion != value) {
            previousSpriteIndex = CatSpriteCatalog.spriteIndex(emotion)
            emotion = value
            emotionTransitionStartedAtMs = SystemClock.uptimeMillis()
            invalidate()
        }
    }

    fun setWorldState(value: CatWorldState) {
        if (worldState != value) {
            worldState = value
            invalidate()
        }
    }

    fun setMotion(state: CatMotionState, facing: Int) {
        motionState = state
        direction = if (facing < 0) -1 else 1
    }

    fun setWindowPosition(x: Int, y: Int) {
        windowX = x
        windowY = y
    }

    /** Clears cached images after a new local sprite pack is imported. */
    fun reloadSpritePack() {
        spriteCache.values.filterNotNull().forEach { bitmap ->
            if (!bitmap.isRecycled) bitmap.recycle()
        }
        spriteCache.clear()
        previousSpriteIndex = CatSpriteCatalog.spriteIndex(emotion)
        invalidate()
    }

    private fun loadSpriteBitmap(index: Int): Bitmap? {
        if (spriteCache.containsKey(index)) return spriteCache[index]
        val bitmap = spritePackStore.spriteFile(index)?.let { file ->
            BitmapFactory.decodeFile(file.absolutePath)
        }
        spriteCache[index] = bitmap
        return bitmap
    }

    private fun drawSprite(canvas: Canvas, bitmap: Bitmap, pose: CatAnimationFrame, alpha: Int) {
        val target = RectF(0f, 0f, renderSize, renderSize)
        canvas.save()
        canvas.translate(0f, pose.bodyOffsetY * (renderSize / 128f))
        canvas.rotate(
            pose.bodyRotation + pose.headTilt * 0.25f,
            renderSize / 2f,
            renderSize * 0.62f
        )
        canvas.scale(
            pose.bodyScale,
            pose.bodyScale * pose.bodyScaleY,
            renderSize / 2f,
            renderSize * 0.62f
        )
        paint.alpha = alpha.coerceIn(0, 255)
        canvas.drawBitmap(bitmap, null, target, paint)
        paint.alpha = 255
        canvas.restore()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        val now = SystemClock.uptimeMillis()
        if (activeAction != CatExpressiveAction.NONE && now >= actionUntilMs) {
            activeAction = CatExpressiveAction.NONE
        }
        if (speechText != null && now >= speechUntilMs) speechText = null

        val bubbleHeight = if (speechText != null) dp(38).toFloat() else 0f
        renderSize = minOf(width.toFloat(), (height.toFloat() - bubbleHeight).coerceAtLeast(1f))
        val renderLeft = (width - renderSize) / 2f

        val elapsed = now - emotionTransitionStartedAtMs
        val progress = if (emotionTransitionStartedAtMs == 0L) 1f
            else (elapsed.toFloat() / EMOTION_TRANSITION_MS).coerceIn(0f, 1f)
        val eased = progress * progress * (3f - 2f * progress)
        val alpha = (150 + 105 * eased).toInt().coerceIn(0, 255)
        val actionProgress = if (activeAction == CatExpressiveAction.NONE) 0f else {
            ((now - actionStartedAtMs).toFloat() /
                (actionUntilMs - actionStartedAtMs).coerceAtLeast(1L)).coerceIn(0f, 1f)
        }
        val pose = animation.frameAt(now, motionState, activeAction, actionProgress)

        canvas.save()
        canvas.translate(renderLeft, bubbleHeight)
        canvas.scale(renderSize / 128f, renderSize / 128f)
        drawWorldAtmosphere(canvas, now)
        canvas.restore()

        canvas.save()
        canvas.translate(renderLeft, bubbleHeight)
        canvas.scale(
            0.94f + 0.06f * eased,
            0.94f + 0.06f * eased,
            renderSize / 2f,
            renderSize / 2f
        )
        if (direction < 0) canvas.scale(-1f, 1f, renderSize / 2f, renderSize / 2f)

        val target = RectF(0f, 0f, renderSize, renderSize)
        val spriteIndex = CatSpriteCatalog.spriteIndex(emotion)
        val sprite = loadSpriteBitmap(spriteIndex)
        if (sprite != null) {
            val hasPrevious = previousSpriteIndex != spriteIndex && progress < 1f
            if (hasPrevious) {
                loadSpriteBitmap(previousSpriteIndex)?.let { previous ->
                    drawSprite(canvas, previous, pose, (255f * (1f - eased)).toInt())
                }
                drawSprite(canvas, sprite, pose, (255f * eased).toInt())
            } else {
                drawSprite(canvas, sprite, pose, alpha)
            }
        } else {
            val bitmap = loadEmotionBitmap(emotion)
            if (bitmap != null) {
                paint.alpha = alpha
                canvas.drawBitmap(bitmap, null, target, paint)
                paint.alpha = 255
            } else {
                val layer = canvas.saveLayerAlpha(target, alpha)
                drawCyberCat(canvas, pose)
                canvas.restoreToCount(layer)
            }
        }
        canvas.restore()

        if (speechText != null) drawSpeechBubble(canvas, speechText.orEmpty())
        postInvalidateOnAnimation()
    }

    private fun drawSpeechBubble(canvas: Canvas, message: String) {
        val margin = dp(6).toFloat()
        val top = dp(3).toFloat()
        val bottom = dp(35).toFloat()
        val bubble = RectF(margin, top, width - margin, bottom)
        bubblePaint.style = Paint.Style.FILL
        bubblePaint.color = Color.argb(238, 13, 21, 38)
        canvas.drawRoundRect(bubble, dp(11).toFloat(), dp(11).toFloat(), bubblePaint)
        bubblePaint.style = Paint.Style.STROKE
        bubblePaint.strokeWidth = dp(1.3f)
        bubblePaint.color = CYAN
        canvas.drawRoundRect(bubble, dp(11).toFloat(), dp(11).toFloat(), bubblePaint)

        val available = bubble.width() - dp(14)
        bubblePaint.style = Paint.Style.FILL
        bubblePaint.color = Color.WHITE
        bubblePaint.textAlign = Paint.Align.CENTER
        bubblePaint.textSize = dp(11).toFloat()
        bubblePaint.typeface = android.graphics.Typeface.create(
            "sans-serif-medium",
            android.graphics.Typeface.NORMAL
        )

        val first = StringBuilder()
        val second = StringBuilder()
        message.split(Regex("\\s+")).forEach { word ->
            val candidate = if (first.isEmpty()) word else first.toString() + " " + word
            if (bubblePaint.measureText(candidate) <= available && second.isEmpty()) {
                first.clear()
                first.append(candidate)
            } else if (second.isEmpty()) {
                second.append(word)
            } else {
                val candidateSecond = second.toString() + " " + word
                if (bubblePaint.measureText(candidateSecond) <= available) {
                    second.clear()
                    second.append(candidateSecond)
                }
            }
        }

        val centerX = bubble.centerX()
        if (second.isEmpty()) {
            val baseline = bubble.centerY() - (bubblePaint.ascent() + bubblePaint.descent()) / 2f
            canvas.drawText(first.toString(), centerX, baseline, bubblePaint)
        } else {
            canvas.drawText(first.toString(), centerX, bubble.centerY() - dp(4).toFloat(), bubblePaint)
            canvas.drawText(second.toString(), centerX, bubble.centerY() + dp(9).toFloat(), bubblePaint)
        }

        val pointer = Path().apply {
            moveTo(width / 2f - dp(5), bottom - dp(1))
            lineTo(width / 2f, bottom + dp(4))
            lineTo(width / 2f + dp(5), bottom - dp(1))
            close()
        }
        bubblePaint.style = Paint.Style.FILL
        bubblePaint.color = Color.rgb(13, 21, 38)
        canvas.drawPath(pointer, bubblePaint)
        bubblePaint.style = Paint.Style.STROKE
        bubblePaint.color = CYAN
        bubblePaint.strokeWidth = dp(1.2f)
        canvas.drawPath(pointer, bubblePaint)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun dp(value: Float): Float = value * resources.displayMetrics.density


    private fun loadEmotionBitmap(value: CatEmotion): Bitmap? {
        if (bitmapCache.containsKey(value)) return bitmapCache[value]
        val bitmap = try {
            context.assets.open(value.assetPath).use { BitmapFactory.decodeStream(it) }
        } catch (_: Exception) {
            null
        }
        bitmapCache[value] = bitmap
        return bitmap
    }

    private fun drawWorldAtmosphere(canvas: Canvas, nowMs: Long) {
        val phaseColor = when (worldState.dayPhase) {
            CatDayPhase.DAWN -> Color.rgb(255, 155, 110)
            CatDayPhase.DAY -> Color.rgb(60, 210, 245)
            CatDayPhase.DUSK -> Color.rgb(255, 105, 165)
            CatDayPhase.NIGHT -> Color.rgb(112, 115, 255)
        }
        worldPaint.style = Paint.Style.FILL
        worldPaint.color = Color.argb(20, Color.red(phaseColor), Color.green(phaseColor), Color.blue(phaseColor))
        canvas.drawCircle(64f, 64f, 59f, worldPaint)

        val pulse = (kotlin.math.sin(nowMs / 530.0).toFloat() + 1f) * 0.5f
        val twinkle = (110 + pulse * 120).toInt().coerceIn(0, 230)
        val sparklePoints = arrayOf(
            12f to 18f, 116f to 17f, 10f to 108f, 117f to 106f
        )
        when (worldState.weather) {
            CatWorldWeather.CLEAR -> {
                sparklePoints.forEachIndexed { index, point ->
                    worldPaint.color = Color.argb(
                        (twinkle - index * 12).coerceIn(30, 230),
                        Color.red(phaseColor), Color.green(phaseColor), Color.blue(phaseColor)
                    )
                    canvas.drawCircle(point.first, point.second, 1.1f + pulse * 0.9f, worldPaint)
                }
            }
            CatWorldWeather.CLOUDY -> {
                worldPaint.color = Color.argb(42, 140, 170, 205)
                canvas.drawCircle(13f, 27f, 5f, worldPaint)
                canvas.drawCircle(19f, 25f, 6f, worldPaint)
                canvas.drawCircle(25f, 28f, 4f, worldPaint)
                canvas.drawCircle(102f, 24f, 4f, worldPaint)
                canvas.drawCircle(108f, 22f, 6f, worldPaint)
                canvas.drawCircle(114f, 25f, 4f, worldPaint)
            }
            CatWorldWeather.RAIN -> {
                worldPaint.style = Paint.Style.STROKE
                worldPaint.strokeWidth = 1.3f
                worldPaint.strokeCap = Paint.Cap.ROUND
                worldPaint.color = Color.argb(155, 65, 175, 255)
                val drift = (nowMs / 70L) % 18L
                for (i in 0..5) {
                    val y = ((i * 23L + drift) % 128L).toFloat()
                    val x = if (i % 2 == 0) 7f + (i % 3) * 4f else 111f + (i % 3) * 4f
                    canvas.drawLine(x, y, x - 2f, y + 6f, worldPaint)
                }
                worldPaint.style = Paint.Style.FILL
            }
            CatWorldWeather.SNOW -> {
                worldPaint.color = Color.argb(185, 190, 235, 255)
                val drift = (nowMs / 95L) % 24L
                for (i in 0..5) {
                    val y = ((i * 21L + drift) % 128L).toFloat()
                    val x = if (i % 2 == 0) 9f + (i % 3) * 3f else 109f + (i % 3) * 4f
                    canvas.drawCircle(x, y, 1.5f + pulse, worldPaint)
                }
            }
        }

        if (worldState.dayPhase == CatDayPhase.NIGHT) {
            worldPaint.color = Color.argb(210, 255, 225, 125)
            canvas.drawCircle(110f, 12f, 4.2f, worldPaint)
            worldPaint.color = Color.rgb(25, 30, 54)
            canvas.drawCircle(112f, 10f, 3.8f, worldPaint)
            worldPaint.color = Color.argb(180, 160, 185, 255)
            sparklePoints.take(3).forEach { (x, y) ->
                canvas.drawCircle(x, y, 1.5f + pulse, worldPaint)
            }
        } else if (worldState.dayPhase == CatDayPhase.DAWN || worldState.dayPhase == CatDayPhase.DUSK) {
            worldPaint.color = Color.argb(110, 255, 175, 120)
            canvas.drawCircle(12f, 12f, 5f, worldPaint)
            canvas.drawCircle(116f, 115f, 3.5f, worldPaint)
        }
    }

    private fun drawCyberCat(canvas: Canvas, pose: CatAnimationFrame) {
        canvas.save()
        canvas.scale(renderSize / 128f, renderSize / 128f)
        canvas.translate(0f, pose.bodyOffsetY)
        canvas.rotate(pose.bodyRotation, 64f, 76f)
        canvas.scale(pose.bodyScale, pose.bodyScale * pose.bodyScaleY, 64f, 76f)

        drawTail(canvas, pose.tailAngle)
        drawBody(canvas, pose)
        canvas.save()
        canvas.rotate(pose.headTilt, 64f, 62f)
        drawHead(canvas, pose)
        drawFace(canvas, pose)
        canvas.restore()
        drawCircuitDetails(canvas)
        canvas.restore()
    }

    private fun drawTail(canvas: Canvas, angle: Float) {
        canvas.save()
        canvas.rotate(angle, 83f, 91f)
        val tail = Path().apply {
            moveTo(82f, 91f)
            cubicTo(106f, 106f, 119f, 82f, 104f, 69f)
            cubicTo(96f, 62f, 96f, 54f, 104f, 51f)
        }
        stroke(canvas, tail, Color.rgb(7, 10, 20), 12f)
        stroke(canvas, tail, STEEL, 8f)
        stroke(canvas, tail, CYAN, 2.5f)
        // Segmented armor rings along the curved tail.
        for (i in 0..3) {
            val x = 91f + i * 4.1f
            val y = 94f - i * 10.1f
            canvas.save()
            canvas.rotate(-28f + i * 10f, x, y)
            strokeLine(canvas, x - 3f, y, x + 3f, y, if (i % 2 == 0) MAGENTA else CYAN, 3f)
            canvas.restore()
        }
        circle(canvas, 104f, 51f, 4f, MAGENTA)
        circle(canvas, 103f, 50f, 1.5f, Color.WHITE)
        canvas.restore()
    }

    private fun drawBody(canvas: Canvas, pose: CatAnimationFrame) {
        // Rear legs are drawn behind the body; their phase is opposite to the front pair.
        canvas.save()
        canvas.rotate(pose.rearPawSwing, 43f, 103f)
        oval(canvas, RectF(34f, 87f, 51f, 111f), ARMOR, STEEL, 1.6f)
        oval(canvas, RectF(29f, 105f, 55f, 120f), BODY, CYAN, 1.8f)
        strokeLine(canvas, 36f, 113f, 38f, 117f, STEEL, 1f)
        strokeLine(canvas, 43f, 114f, 44f, 118f, STEEL, 1f)
        canvas.restore()

        canvas.save()
        canvas.rotate(-pose.rearPawSwing, 85f, 103f)
        oval(canvas, RectF(77f, 87f, 94f, 111f), ARMOR, STEEL, 1.6f)
        oval(canvas, RectF(73f, 105f, 99f, 120f), BODY, MAGENTA, 1.8f)
        strokeLine(canvas, 82f, 114f, 83f, 118f, STEEL, 1f)
        strokeLine(canvas, 89f, 113f, 91f, 117f, STEEL, 1f)
        canvas.restore()

        // Main torso shell and layered shoulder / hip armor.
        oval(canvas, RectF(37f, 68f, 91f, 119f), BODY, STEEL, 2.4f)
        oval(canvas, RectF(31f, 76f, 53f, 103f), ARMOR, CYAN_DARK, 2f)
        oval(canvas, RectF(75f, 76f, 97f, 103f), ARMOR, MAGENTA_DARK, 2f)

        val chest = Path().apply {
            moveTo(49f, 72f); lineTo(64f, 88f); lineTo(79f, 72f)
            lineTo(72f, 91f); lineTo(56f, 91f); close()
        }
        fillPath(canvas, chest, Color.rgb(8, 24, 40), CYAN, 1.5f)
        strokeLine(canvas, 56f, 81f, 64f, 87f, CYAN, 2f)
        strokeLine(canvas, 64f, 87f, 72f, 81f, CYAN, 2f)
        circle(canvas, 64f, 96f, 2.2f, MAGENTA)

        // Front paws: alternating swing; the hind pair follows the opposite phase.
        canvas.save()
        canvas.rotate(-pose.pawSwing, 50f, 104f)
        oval(canvas, RectF(43f, 91f, 58f, 115f), ARMOR, STEEL, 1.5f)
        oval(canvas, RectF(36f, 108f, 62f, 122f), BODY, CYAN, 1.8f)
        for (x in listOf(43f, 50f, 57f)) {
            strokeLine(canvas, x, 114f, x + 1f, 118f, Color.rgb(137, 158, 183), 1f)
        }
        canvas.restore()

        canvas.save()
        canvas.rotate(pose.pawSwing, 78f, 104f)
        oval(canvas, RectF(69f, 91f, 84f, 115f), ARMOR, STEEL, 1.5f)
        oval(canvas, RectF(66f, 108f, 92f, 122f), BODY, MAGENTA, 1.8f)
        for (x in listOf(73f, 80f, 87f)) {
            strokeLine(canvas, x, 114f, x + 1f, 118f, Color.rgb(137, 158, 183), 1f)
        }
        canvas.restore()
    }

    private fun drawHead(canvas: Canvas, pose: CatAnimationFrame) {
        // Ears with inner neon panels.
        val leftEar = Path().apply {
            moveTo(29f, 43f); lineTo(34f, 5f); lineTo(61f, 31f); close()
        }
        val rightEar = Path().apply {
            moveTo(67f, 31f); lineTo(94f, 5f); lineTo(99f, 43f); close()
        }
        canvas.save()
        canvas.rotate(pose.earTilt, 38f, 31f)
        fillPath(canvas, leftEar, ARMOR, CYAN, 2.5f)
        val innerLeft = Path().apply {
            moveTo(39f, 29f); lineTo(38f, 15f); lineTo(53f, 30f); close()
        }
        fillPath(canvas, innerLeft, CYAN_DARK, CYAN, 1f)
        canvas.restore()
        canvas.save()
        canvas.rotate(-pose.earTilt, 90f, 31f)
        fillPath(canvas, rightEar, ARMOR, MAGENTA, 2.5f)
        val innerRight = Path().apply {
            moveTo(76f, 30f); lineTo(91f, 15f); lineTo(90f, 29f); close()
        }
        fillPath(canvas, innerRight, MAGENTA_DARK, MAGENTA, 1f)
        canvas.restore()

        // Head silhouette, cheek plates and crown armor.
        oval(canvas, RectF(25f, 24f, 103f, 91f), BODY, STEEL, 2.5f)
        oval(canvas, RectF(28f, 57f, 43f, 77f), ARMOR, CYAN_DARK, 1.2f)
        oval(canvas, RectF(85f, 57f, 100f, 77f), ARMOR, MAGENTA_DARK, 1.2f)

        val crown = Path().apply {
            moveTo(38f, 37f); quadTo(48f, 20f, 64f, 29f)
            quadTo(81f, 20f, 91f, 37f)
            lineTo(82f, 42f); quadTo(64f, 34f, 47f, 42f); close()
        }
        fillPath(canvas, crown, ARMOR, Color.rgb(82, 101, 129), 1.2f)
        strokeLine(canvas, 64f, 29f, 64f, 39f, CYAN, 1.8f)

        // Side-mounted circular cybernetic ear modules.
        circle(canvas, 29f, 59f, 7f, BODY)
        circle(canvas, 29f, 59f, 5f, CYAN_DARK)
        circle(canvas, 29f, 59f, 2.2f, CYAN)
        circle(canvas, 99f, 59f, 7f, BODY)
        circle(canvas, 99f, 59f, 5f, MAGENTA_DARK)
        circle(canvas, 99f, 59f, 2.2f, MAGENTA)
    }

    private fun drawFace(canvas: Canvas, pose: CatAnimationFrame) {
        val closed = activeAction == CatExpressiveAction.SLEEP || emotion in setOf(
            CatEmotion.CALM, CatEmotion.SLEEPINESS, CatEmotion.BOREDOM,
            CatEmotion.RELIEF, CatEmotion.TENDERNESS
        )
        val angry = emotion in setOf(
            CatEmotion.ANGER, CatEmotion.IRRITATION,
            CatEmotion.FRUSTRATION, CatEmotion.IMPATIENCE
        )
        val surprised = emotion in setOf(CatEmotion.SURPRISE, CatEmotion.FEAR, CatEmotion.AMAZEMENT)
        val blink = if (closed) 1f else pose.blink
        if (blink > 0.82f) {
            val left = Path().apply { moveTo(41f, 57f); quadTo(51f, 65f, 60f, 56f) }
            val right = Path().apply { moveTo(68f, 56f); quadTo(77f, 65f, 87f, 57f) }
            stroke(canvas, left, AMBER, 3f)
            stroke(canvas, right, PINK_EYE, 3f)
        } else {
            val eyeH = (if (surprised) 18f else if (angry) 10f else 15f) * (1f - blink * 0.88f)
            oval(canvas, RectF(40f, 48f, 61f, 48f + eyeH), Color.rgb(10, 13, 24), CYAN_DARK, 1.2f)
            oval(canvas, RectF(67f, 48f, 88f, 48f + eyeH), Color.rgb(10, 13, 24), MAGENTA_DARK, 1.2f)
            circle(canvas, 51f, 55f, 7f * (1f - blink * 0.7f), AMBER)
            circle(canvas, 77f, 55f, 7f * (1f - blink * 0.7f), PINK_EYE)
            circle(canvas, 52f, 55f, 3f, Color.rgb(7, 11, 20))
            circle(canvas, 78f, 55f, 3f, Color.rgb(7, 11, 20))
            circle(canvas, 54f, 52f, 1.8f, Color.WHITE)
            circle(canvas, 80f, 52f, 1.8f, Color.WHITE)
            if (angry) {
                strokeLine(canvas, 40f, 46f, 60f, 50f, MAGENTA, 2.8f)
                strokeLine(canvas, 68f, 50f, 88f, 46f, CYAN, 2.8f)
            }
        }

        // Nose, muzzle and emotion-shaped mouth.
        circle(canvas, 64f, 69f, 2.2f, MAGENTA)
        val mouth = Path().apply {
            when (emotion) {
                CatEmotion.ANGER, CatEmotion.IRRITATION, CatEmotion.FRUSTRATION -> {
                    moveTo(56f, 78f); lineTo(64f, 73f); lineTo(72f, 78f)
                }
                CatEmotion.SADNESS, CatEmotion.LONGING, CatEmotion.FEAR -> {
                    moveTo(56f, 80f); quadTo(64f, 70f, 72f, 80f)
                }
                CatEmotion.SURPRISE, CatEmotion.AMAZEMENT -> {
                    moveTo(60f, 75f); quadTo(64f, 85f, 68f, 75f)
                }
                else -> {
                    moveTo(56f, 74f); quadTo(64f, 83f, 72f, 74f)
                }
            }
        }
        stroke(canvas, mouth, Color.WHITE, 2f)
        strokeLine(canvas, 35f, 70f, 43f, 68f, CYAN, 1.4f)
        strokeLine(canvas, 85f, 68f, 93f, 70f, MAGENTA, 1.4f)
        // Fine whiskers.
        strokeLine(canvas, 30f, 72f, 15f, 69f, STEEL, 0.9f)
        strokeLine(canvas, 31f, 76f, 16f, 78f, STEEL, 0.9f)
        strokeLine(canvas, 98f, 72f, 113f, 69f, STEEL, 0.9f)
        strokeLine(canvas, 97f, 76f, 112f, 78f, STEEL, 0.9f)
    }

    private fun drawCircuitDetails(canvas: Canvas) {
        // Glowing seams and small armor rivets.
        strokeLine(canvas, 39f, 84f, 48f, 91f, CYAN, 1.4f)
        strokeLine(canvas, 89f, 84f, 80f, 91f, MAGENTA, 1.4f)
        strokeLine(canvas, 44f, 94f, 48f, 105f, CYAN, 1.6f)
        strokeLine(canvas, 84f, 94f, 80f, 105f, MAGENTA, 1.6f)
        circle(canvas, 37f, 84f, 1.5f, CYAN)
        circle(canvas, 91f, 84f, 1.5f, MAGENTA)
        strokeLine(canvas, 47f, 32f, 53f, 29f, CYAN, 1.5f)
        strokeLine(canvas, 75f, 29f, 81f, 32f, MAGENTA, 1.5f)
        circle(canvas, 64f, 24f, 2.1f, Color.rgb(154, 177, 205))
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

    private fun strokeLine(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, color: Int, width: Float) {
        paint.style = Paint.Style.STROKE
        paint.color = color
        paint.strokeWidth = width
        canvas.drawLine(x1, y1, x2, y2, paint)
    }

    private fun fillPath(canvas: Canvas, path: Path, fill: Int, edge: Int, strokeWidth: Float) {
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
        gestureDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                touchDownX = event.x
                touchDownY = event.y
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
                if (!dragging && (kotlin.math.abs(dx) > touchSlop || kotlin.math.abs(dy) > touchSlop)) {
                    dragging = true
                }
                if (dragging) {
                    onUserDrag?.invoke(downWindowX + dx.toInt(), downWindowY + dy.toInt(), true)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (dragging) {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    onUserDrag?.invoke(downWindowX + dx.toInt(), downWindowY + dy.toInt(), false)
                    if (kotlin.math.abs(dx) + kotlin.math.abs(dy) >= touchSlop * 3f) {
                        onSwipeGesture?.invoke(dx, dy)
                    }
                } else {
                    performClick()
                }
                dragging = false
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
        private const val EMOTION_TRANSITION_MS = 260f
        private const val CYAN = 0xFF00E5FF.toInt()
        private const val CYAN_DARK = 0xFF07516B.toInt()
        private const val MAGENTA = 0xFFFF36C9.toInt()
        private const val MAGENTA_DARK = 0xFF6D1B68.toInt()
        private const val AMBER = 0xFFFFA52E.toInt()
        private const val PINK_EYE = 0xFFFF4AD8.toInt()
        private const val BODY = 0xFF151B2A.toInt()
        private const val ARMOR = 0xFF222B3D.toInt()
        private const val STEEL = 0xFF8193AA.toInt()
    }
}
