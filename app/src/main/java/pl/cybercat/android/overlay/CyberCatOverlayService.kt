package pl.cybercat.android.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.util.DisplayMetrics
import android.view.WindowInsets
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import java.util.Calendar
import kotlin.math.sqrt
import pl.cybercat.android.MainActivity
import pl.cybercat.android.R
import pl.cybercat.android.behavior.CatAutonomySettingsStore
import pl.cybercat.android.behavior.CatEmotion
import pl.cybercat.android.behavior.CatMotionEngine
import pl.cybercat.android.behavior.CatMotionState
import pl.cybercat.android.behavior.CatRoutineBehavior
import pl.cybercat.android.behavior.CatRoutineContext
import pl.cybercat.android.behavior.CatRoutineEngine
import pl.cybercat.android.behavior.CatRoamingSettingsStore
import pl.cybercat.android.behavior.CatTouchAction
import pl.cybercat.android.behavior.CatTouchReactionEngine
import pl.cybercat.android.behavior.CatTouchZone
import pl.cybercat.android.behavior.EmotionEngine
import pl.cybercat.android.behavior.EmotionSource
import pl.cybercat.android.pet.PetAction
import pl.cybercat.android.pet.PetStateStore
import pl.cybercat.android.personality.CatHabitEngine
import pl.cybercat.android.personality.PersonalityEngine
import pl.cybercat.android.personality.PersonalityMemoryStore
import pl.cybercat.android.world.CatWorldEngine
import pl.cybercat.android.world.CatWorldEventType
import pl.cybercat.android.world.CatWorldObjectType
import pl.cybercat.android.world.CatWorldSettingsStore
import pl.cybercat.android.world.CatWorldState

class CyberCatOverlayService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private val emotionEngine = EmotionEngine()
    private val routineEngine = CatRoutineEngine()
    private val habitEngine = CatHabitEngine()
    private val touchReactionEngine = CatTouchReactionEngine()
    private val worldEngine = CatWorldEngine()
    private lateinit var petStore: PetStateStore
    private lateinit var personalityStore: PersonalityMemoryStore
    private lateinit var autonomySettingsStore: CatAutonomySettingsStore
    private lateinit var roamingSettingsStore: CatRoamingSettingsStore
    private lateinit var laserSettingsStore: LaserGameSettingsStore
    private lateinit var worldSettingsStore: CatWorldSettingsStore

    private var lastUserInteractionAtMs = 0L
    private var lastRoutineEvaluationAtMs = 0L
    private var motionEnergy = 85
    private var motionPlayfulness = 50
    private var motionCalmness = 50
    private val personalityEngine = PersonalityEngine()
    private val emotions = CatEmotion.values()

    private lateinit var windowManager: WindowManager
    private var overlayView: CatOverlayView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var motionEngine: CatMotionEngine? = null
    private var laserPointerView: LaserPointerView? = null
    private var laserLayoutParams: WindowManager.LayoutParams? = null
    private var laserCaught = false
    private var worldObjectView: CatWorldObjectView? = null
    private var worldObjectLayoutParams: WindowManager.LayoutParams? = null
    private var worldObjectExpiresAtMs = 0L
    private var nextWorldObjectAtMs = 0L
    private var lastWorldRefreshAtMs = 0L
    private var worldState = worldEngine.stateAt()

    private var screenWidth = 0
    private var screenHeight = 0
    private var safeMinX = 0
    private var safeMaxX = 0
    private var safeMinY = 0
    private var safeMaxY = 0
    private var laserMinX = 0
    private var laserMaxX = 0
    private var laserMinY = 0
    private var laserMaxY = 0
    private var worldMinX = 0
    private var worldMaxX = 0
    private var worldMinY = 0
    private var worldMaxY = 0
    private var lastBoundsRefreshAtMs = 0L
    private var isUserDragging = false
    private var lastFrameAt = 0L
    private var emotionIndex = -1
    private var lastDisplayedEmotion: CatEmotion? = null
    private var screenActive = true
    private var screenReceiverRegistered = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenActive = false
                    handler.removeCallbacks(frameLoop)
                }
                Intent.ACTION_SCREEN_ON -> {
                    screenActive = true
                    noteUserInteraction()
                    if (overlayView != null) {
                        lastFrameAt = 0L
                        handler.removeCallbacks(frameLoop)
                        handler.post(frameLoop)
                    }
                }
            }
        }
    }

    private val frameLoop = object : Runnable {
        override fun run() {
            val view = overlayView ?: return
            val params = layoutParams ?: return
            val motion = motionEngine ?: return

            val now = SystemClock.elapsedRealtime()
            val delta = if (lastFrameAt == 0L) FRAME_DELAY_MS else now - lastFrameAt
            lastFrameAt = now

            if (now - lastBoundsRefreshAtMs >= BOUNDS_REFRESH_INTERVAL_MS) {
                refreshScreenBounds(params.width)
                lastBoundsRefreshAtMs = now
                val clampedX = params.x.coerceIn(safeMinX, safeMaxX)
                val clampedY = params.y.coerceIn(safeMinY, safeMaxY)
                if (clampedX != params.x || clampedY != params.y) {
                    params.x = clampedX
                    params.y = clampedY
                    motion.moveTo(params.x, params.y)
                    try {
                        windowManager.updateViewLayout(view, params)
                    } catch (_: Exception) {
                        stopOverlay()
                        stopSelf()
                        return
                    }
                }
                worldObjectLayoutParams?.let { objectParams ->
                    val oldX = objectParams.x
                    val oldY = objectParams.y
                    objectParams.x = objectParams.x.coerceIn(worldMinX, worldMaxX)
                    objectParams.y = objectParams.y.coerceIn(worldMinY, worldMaxY)
                    if (oldX != objectParams.x || oldY != objectParams.y) {
                        worldObjectView?.let { objectView ->
                            runCatching { windowManager.updateViewLayout(objectView, objectParams) }
                        }
                    }
                }
                laserLayoutParams?.let { laserParams ->
                    val oldX = laserParams.x
                    val oldY = laserParams.y
                    laserParams.x = laserParams.x.coerceIn(laserMinX, laserMaxX)
                    laserParams.y = laserParams.y.coerceIn(laserMinY, laserMaxY)
                    if (oldX != laserParams.x || oldY != laserParams.y) {
                        laserPointerView?.let { dot ->
                            runCatching { windowManager.updateViewLayout(dot, laserParams) }
                            dot.setWindowPosition(laserParams.x, laserParams.y)
                        }
                    }
                }
            }

            if (!isUserDragging) {
                val laserActive = laserPointerView != null
                if (!laserActive && now - lastRoutineEvaluationAtMs >= ROUTINE_EVALUATION_INTERVAL_MS) {
                    lastRoutineEvaluationAtMs = now
                    evaluateAutonomousRoutine(now)
                }
                if (now - lastWorldRefreshAtMs >= WORLD_STATE_REFRESH_INTERVAL_MS) {
                    refreshWorldState(showMessage = false)
                }
                if (!laserActive) updateWorldObject(now, params)

                val roamingEnabled = roamingSettingsStore.isEnabled()
                val frame = motion.step(
                    minX = safeMinX,
                    maxX = safeMaxX,
                    nowMs = now,
                    deltaMs = delta,
                    energy = motionEnergy,
                    playfulness = motionPlayfulness,
                    calmness = motionCalmness,
                    minY = if (roamingEnabled || laserActive) safeMinY else params.y,
                    maxY = if (roamingEnabled || laserActive) safeMaxY else params.y
                )
                params.x = frame.x
                params.y = frame.y
                if (laserActive && !laserCaught) {
                    val laserParams = laserLayoutParams
                    if (laserParams != null) {
                        val catCenterX = params.x + params.width / 2
                        val catCenterY = params.y + params.height / 2
                        val laserCenterX = laserParams.x + laserParams.width / 2
                        val laserCenterY = laserParams.y + laserParams.height / 2
                        val dx = (catCenterX - laserCenterX).toFloat()
                        val dy = (catCenterY - laserCenterY).toFloat()
                        if (sqrt(dx * dx + dy * dy) <= dp(laserSettingsStore.current().catchRadiusDp)) {
                            laserCaught = true
                            motion.holdPosition()
                            view.showSpeech("Mam cię!")
                            view.playAction(CatExpressiveAction.POUNCE, 900L)
                            val caughtEmotion = CatEmotion.AMAZEMENT
                            emotionEngine.request(caughtEmotion, EmotionSource.PET_INTERACTION)
                            view.setEmotion(caughtEmotion)
                            lastDisplayedEmotion = caughtEmotion
                        }
                    }
                }
                try {
                    windowManager.updateViewLayout(view, params)
                    view.setWindowPosition(params.x, params.y)
                    view.setMotion(frame.state, frame.direction)
                } catch (_: Exception) {
                    stopOverlay()
                    stopSelf()
                    return
                }
            }

            val activeEmotion = emotionEngine.current()
            if (activeEmotion != lastDisplayedEmotion) {
                lastDisplayedEmotion = activeEmotion
                view.setEmotion(activeEmotion)
            }
            view.invalidate()
            if (screenActive) handler.postDelayed(this, FRAME_DELAY_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        petStore = PetStateStore(applicationContext)
        personalityStore = PersonalityMemoryStore(applicationContext)
        autonomySettingsStore = CatAutonomySettingsStore(applicationContext)
        roamingSettingsStore = CatRoamingSettingsStore(applicationContext)
        laserSettingsStore = LaserGameSettingsStore(applicationContext)
        worldSettingsStore = CatWorldSettingsStore(applicationContext)
        lastUserInteractionAtMs = SystemClock.elapsedRealtime()
        refreshMotionTuning()
        createNotificationChannel()
        screenActive = (getSystemService(POWER_SERVICE) as PowerManager).isInteractive
        registerScreenReceiver()
    }

    private fun registerScreenReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(screenReceiver, filter)
        }
        screenReceiverRegistered = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopOverlay()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        startAsForegroundService()

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (intent?.action == ACTION_REFRESH_PET) {
            if (overlayView != null) {
                applyPetMood()
                return START_STICKY
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        if (intent?.action == ACTION_RELOAD_SPRITES) {
            overlayView?.reloadSpritePack()
            if (overlayView == null) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            return START_NOT_STICKY
        }

        if (intent?.action == ACTION_REFRESH_WORLD) {
            if (overlayView != null) {
                refreshWorldState(showMessage = true)
                noteUserInteraction()
                return START_STICKY
            }
            worldState = worldEngine.stateAt(System.currentTimeMillis(), worldSettingsStore.weatherMode())
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        if (overlayView == null) {
            try {
                createOverlay()
            } catch (_: SecurityException) {
                stopSelf()
                return START_NOT_STICKY
            } catch (_: Exception) {
                stopSelf()
                return START_NOT_STICKY
            }
        }

        if (intent?.action == ACTION_TOGGLE_LASER) {
            toggleLaserPointer()
            return START_STICKY
        }

        if (intent?.action == ACTION_SET_EMOTION) {
            noteUserInteraction()
            val selected = intent.getStringExtra(EXTRA_EMOTION)
                ?.let { name -> CatEmotion.values().firstOrNull { it.name == name } }
            if (selected != null) {
                val duration = intent.getLongExtra(EXTRA_DURATION_MS, selected.defaultDurationMs)
                    .coerceAtLeast(0L)
                val accepted = emotionEngine.request(selected, EmotionSource.ASSISTANT, duration)
                if (accepted) {
                    overlayView?.setEmotion(selected)
                    lastDisplayedEmotion = selected
                }
            }
        }

        if (intent?.action == ACTION_NEXT_EMOTION) {
            noteUserInteraction()
            showNextEmotion()
        }

        return START_STICKY
    }

    private fun startAsForegroundService() {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }.setContentTitle("Cyber Kotek jest aktywny")
            .setContentText("Dotknij powiadomienia, aby otworzyć ustawienia kotka.")
            .setSmallIcon(android.R.drawable.sym_def_app_icon)
            .setContentIntent(openApp)
            .setOngoing(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    private fun createOverlay() {
        val size = dp(156)
        refreshScreenBounds(size)
        lastBoundsRefreshAtMs = SystemClock.elapsedRealtime()

        val initialX = (safeMinX + (safeMaxX - safeMinX) * 0.62f)
            .toInt().coerceIn(safeMinX, safeMaxX)
        val initialY = (safeMinY + (safeMaxY - safeMinY) * 0.58f)
            .toInt().coerceIn(safeMinY, safeMaxY)

        val view = CatOverlayView(this).apply {
            setWorldState(worldEngine.stateAt(System.currentTimeMillis(), worldSettingsStore.weatherMode()))
            windowX = initialX
            windowY = initialY
            onTouchZone = { zone -> handlePetTap(zone) }
            onDoubleTap = { handleDoubleTap() }
            onLongPress = { handleLongPress() }
            onSwipeGesture = { dx, dy -> handleSwipeGesture(dx, dy) }
            onUserDrag = { x, y, dragging -> moveByUser(x, y, dragging) }
        }

        val params = WindowManager.LayoutParams(
            size,
            size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = initialX
            y = initialY
        }

        windowManager.addView(view, params)
        overlayView = view
        layoutParams = params
        motionEngine = CatMotionEngine(initialX, initialY, resources.displayMetrics.density)
        lastUserInteractionAtMs = SystemClock.elapsedRealtime()
        worldState = worldEngine.stateAt(System.currentTimeMillis(), worldSettingsStore.weatherMode())
        lastWorldRefreshAtMs = SystemClock.elapsedRealtime()
        nextWorldObjectAtMs = SystemClock.elapsedRealtime() + WORLD_OBJECT_FIRST_DELAY_MS

        lastFrameAt = 0L
        handler.removeCallbacks(frameLoop)
        if (screenActive) handler.post(frameLoop)
    }

    /** Keeps the complete overlay window inside the visible display, excluding bars and cutouts. */
    private fun refreshScreenBounds(catSizePx: Int) {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels

        var left = 0
        var top = 0
        var right = 0
        var bottom = 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val insets = windowManager.currentWindowMetrics.windowInsets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                left = insets.left
                top = insets.top
                right = insets.right
                bottom = insets.bottom
            }
        }
        if (top == 0) top = systemDimension("status_bar_height")
        if (bottom == 0) bottom = systemDimension("navigation_bar_height")

        val screenInsets = CatScreenInsets(left, top, right, bottom)
        val bounds = CatScreenBounds.calculate(
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            catSize = catSizePx,
            insets = screenInsets,
            margin = dp(6)
        )
        val worldBounds = CatScreenBounds.calculate(
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            catSize = dp(42),
            insets = screenInsets,
            margin = dp(6)
        )
        val laserBounds = CatScreenBounds.calculate(
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            catSize = dp(36),
            insets = screenInsets,
            margin = dp(6)
        )
        safeMinX = bounds.minX
        safeMaxX = bounds.maxX
        safeMinY = bounds.minY
        safeMaxY = bounds.maxY
        worldMinX = worldBounds.minX
        worldMaxX = worldBounds.maxX
        worldMinY = worldBounds.minY
        worldMaxY = worldBounds.maxY
        laserMinX = laserBounds.minX
        laserMaxX = laserBounds.maxX
        laserMinY = laserBounds.minY
        laserMaxY = laserBounds.maxY
    }

    private fun systemDimension(name: String): Int {
        val resourceId = resources.getIdentifier(name, "dimen", "android")
        return if (resourceId != 0) {
            runCatching { resources.getDimensionPixelSize(resourceId) }.getOrDefault(0)
        } else 0
    }

    private fun refreshWorldState(showMessage: Boolean) {
        worldState = worldEngine.stateAt(
            System.currentTimeMillis(),
            worldSettingsStore.weatherMode()
        )
        lastWorldRefreshAtMs = SystemClock.elapsedRealtime()
        overlayView?.setWorldState(worldState)
        if (showMessage) overlayView?.showSpeech(worldState.caption)
    }

    private fun updateWorldObject(nowElapsedMs: Long, catParams: WindowManager.LayoutParams) {
        if (worldObjectView != null) {
            if (nowElapsedMs >= worldObjectExpiresAtMs) removeWorldObject()
            return
        }
        if (nowElapsedMs < nextWorldObjectAtMs) return
        if (nowElapsedMs - lastUserInteractionAtMs < WORLD_OBJECT_MIN_IDLE_MS) return

        val size = dp(42)
        val rightCandidate = catParams.x + catParams.width + dp(5)
        val leftCandidate = catParams.x - size - dp(5)
        val objectX = if (rightCandidate + size <= worldMaxX) {
            rightCandidate
        } else {
            leftCandidate
        }.coerceIn(worldMinX, worldMaxX)
        val objectY = (catParams.y + dp(12)).coerceIn(worldMinY, worldMaxY)
        val type = worldState.objectType
        val objectView = CatWorldObjectView(this, type).apply {
            onDiscovered = { handleWorldObjectDiscovered(type) }
        }
        val params = WindowManager.LayoutParams(
            size,
            size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = objectX
            y = objectY
        }

        try {
            windowManager.addView(objectView, params)
            worldObjectView = objectView
            worldObjectLayoutParams = params
            worldObjectExpiresAtMs = nowElapsedMs + WORLD_OBJECT_LIFETIME_MS
            nextWorldObjectAtMs = nowElapsedMs + WORLD_OBJECT_INTERVAL_MS
        } catch (_: Exception) {
            worldObjectView = null
            worldObjectLayoutParams = null
            worldObjectExpiresAtMs = 0L
            nextWorldObjectAtMs = nowElapsedMs + WORLD_OBJECT_RETRY_MS
        }
    }

    private fun handleWorldObjectDiscovered(type: CatWorldObjectType) {
        val params = worldObjectLayoutParams
        removeWorldObject()
        noteUserInteraction()

        val event = worldEngine.eventFor(type)
        personalityStore.recordWorldEvent(event)
        val catParams = layoutParams
        if (params != null && catParams != null) {
            val targetX = params.x + params.width / 2 - catParams.width / 2
            val targetY = params.y + params.height / 2 - catParams.height / 2
            motionEngine?.chaseTo(
                targetX,
                targetY,
                safeMinX,
                safeMaxX,
                safeMinY,
                safeMaxY,
                speedDpPerSecond = WORLD_OBJECT_CHASE_SPEED_DP_PER_SECOND
            )
            overlayView?.setMotion(
                CatMotionState.RUN,
                if (targetX < catParams.x) -1 else 1
            )
        }

        val emotion = when (type) {
            CatWorldObjectType.NEON_FLOWER -> CatEmotion.CURIOSITY
            CatWorldObjectType.DATA_ORB -> CatEmotion.AMAZEMENT
            CatWorldObjectType.ICE_CRYSTAL -> CatEmotion.SURPRISE
            CatWorldObjectType.STAR -> CatEmotion.AMAZEMENT
            CatWorldObjectType.RAIN_DROP -> CatEmotion.CURIOSITY
        }
        overlayView?.setEmotion(emotion)
        overlayView?.showSpeech(
            when (type) {
                CatWorldObjectType.NEON_FLOWER -> "Znalazłem neonowy kwiat!"
                CatWorldObjectType.DATA_ORB -> "O! Kula danych!"
                CatWorldObjectType.ICE_CRYSTAL -> "Ale piękny kryształ!"
                CatWorldObjectType.STAR -> "Złapałem gwiazdkę!"
                CatWorldObjectType.RAIN_DROP -> "Kap, kap! Co to?"
            }
        )
        overlayView?.playAction(CatExpressiveAction.POUNCE, 1_100L)
        emotionEngine.request(emotion, EmotionSource.PET_INTERACTION)
        lastDisplayedEmotion = emotion
    }

    private fun removeWorldObject() {
        worldObjectView?.let { objectView ->
            try {
                windowManager.removeViewImmediate(objectView)
            } catch (_: Exception) {
                // The system may already have removed this small overlay window.
            }
        }
        worldObjectView = null
        worldObjectLayoutParams = null
        worldObjectExpiresAtMs = 0L
    }

    private fun toggleLaserPointer() {
        if (laserPointerView != null) {
            removeLaserPointer()
            layoutParams?.let { params -> motionEngine?.moveTo(params.x, params.y) }
            overlayView?.showSpeech("Koniec polowania.")
            overlayView?.playAction(CatExpressiveAction.SIT, 900L)
            noteUserInteraction()
            return
        }

        removeWorldObject()
        val catParams = layoutParams ?: return
        val difficulty = laserSettingsStore.current()
        val dotSize = dp(difficulty.targetSizeDp)
        val startX = (catParams.x + dp(190)).coerceIn(laserMinX, laserMaxX)
        val startY = (catParams.y + dp(65)).coerceIn(laserMinY, laserMaxY)
        val dot = LaserPointerView(this).apply {
            setWindowPosition(startX, startY)
            onPositionChanged = { x, y, dragging -> moveLaserPointer(x, y, dragging) }
            onTap = {
                removeLaserPointer()
                this@CyberCatOverlayService.layoutParams?.let { catWindowParams ->
                    motionEngine?.moveTo(catWindowParams.x, catWindowParams.y)
                }
                overlayView?.showSpeech("Zabawa była super!")
                overlayView?.playAction(CatExpressiveAction.GREET, 1_000L)
                noteUserInteraction()
            }
        }
        val params = WindowManager.LayoutParams(
            dotSize,
            dotSize,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = startX
            y = startY
        }

        try {
            windowManager.addView(dot, params)
            laserPointerView = dot
            laserLayoutParams = params
            laserCaught = false
            chaseLaserTarget(startX, startY, dotSize)
            overlayView?.showSpeech("Złap światełko!")
            overlayView?.playAction(CatExpressiveAction.PLAY, 1_000L)
            noteUserInteraction()
        } catch (_: Exception) {
            laserPointerView = null
            laserLayoutParams = null
            laserCaught = false
        }
    }

    private fun moveLaserPointer(x: Int, y: Int, dragging: Boolean) {
        val dot = laserPointerView ?: return
        val params = laserLayoutParams ?: return
        params.x = x.coerceIn(laserMinX, laserMaxX)
        params.y = y.coerceIn(laserMinY, laserMaxY)
        try {
            windowManager.updateViewLayout(dot, params)
            dot.setWindowPosition(params.x, params.y)
            laserCaught = false
            chaseLaserTarget(params.x, params.y, params.width)
            if (!dragging) noteUserInteraction()
        } catch (_: Exception) {
            removeLaserPointer()
        }
    }

    private fun chaseLaserTarget(pointerX: Int, pointerY: Int, pointerSize: Int) {
        val catParams = layoutParams ?: return
        val targetCatX = pointerX + pointerSize / 2 - catParams.width / 2
        val targetCatY = pointerY + pointerSize / 2 - catParams.height / 2
        val difficulty = laserSettingsStore.current()
        motionEngine?.chaseTo(
            targetCatX,
            targetCatY,
            safeMinX,
            safeMaxX,
            safeMinY,
            safeMaxY,
            speedDpPerSecond = difficulty.chaseSpeedDpPerSecond
        )
        overlayView?.setMotion(
            CatMotionState.RUN,
            if (targetCatX < catParams.x) -1 else 1
        )
    }

    private fun removeLaserPointer() {
        laserPointerView?.let { dot ->
            try {
                windowManager.removeViewImmediate(dot)
            } catch (_: Exception) {
                // The system may already have removed the dot window.
            }
        }
        laserPointerView = null
        laserLayoutParams = null
        laserCaught = false
    }

    private fun moveByUser(x: Int, y: Int, dragging: Boolean) {
        val view = overlayView ?: return
        val params = layoutParams ?: return

        isUserDragging = dragging
        if (!dragging) noteUserInteraction()
        params.x = x.coerceIn(safeMinX, safeMaxX)
        params.y = y.coerceIn(safeMinY, safeMaxY)

        try {
            windowManager.updateViewLayout(view, params)
            view.setWindowPosition(params.x, params.y)
            motionEngine?.moveTo(params.x, params.y)
        } catch (_: Exception) {
            stopOverlay()
            stopSelf()
        }
    }



    private fun evaluateAutonomousRoutine(nowElapsedMs: Long) {
        if (!autonomySettingsStore.isEnabled() || isUserDragging) return

        val pet = petStore.getState()
        val personalitySnapshot = personalityStore.snapshot()
        val personality = personalitySnapshot.profile
        val habits = habitEngine.evaluate(personalitySnapshot, personalityStore.touchZoneCounts())
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val behavior = routineEngine.decide(
            nowElapsedMs,
            CatRoutineContext(
                hourOfDay = hour,
                inactiveForMs = nowElapsedMs - lastUserInteractionAtMs,
                energy = pet.energy,
                happiness = pet.happiness,
                curiosity = personality.curiosity,
                affection = personality.affection,
                playfulness = personality.playfulness,
                calmness = personality.calmness,
                independence = personality.independence,
                preferredAction = habits.preferredAction,
                habitConfidence = habits.confidence
            )
        ) ?: return

        val accepted = emotionEngine.request(
            behavior.emotion,
            EmotionSource.AUTONOMOUS,
            AUTONOMOUS_EMOTION_DURATION_MS
        )
        if (accepted) {
            val view = overlayView
            view?.setEmotion(behavior.emotion)
            lastDisplayedEmotion = behavior.emotion

            when (behavior) {
                CatRoutineBehavior.GREET -> {
                    view?.showSpeech("Dzień dobry!")
                    view?.playAction(CatExpressiveAction.GREET, 1_200L)
                }
                CatRoutineBehavior.PLAY -> {
                    view?.showSpeech("Pobawmy się!")
                    view?.playAction(CatExpressiveAction.PLAY, 1_600L)
                }
                CatRoutineBehavior.GROOM -> {
                    view?.showSpeech("Chwila na pielęgnację.")
                    view?.playAction(CatExpressiveAction.GROOM, 3_200L)
                }
                CatRoutineBehavior.REST -> {
                    view?.showSpeech("Odpocznę chwilkę.")
                    view?.playAction(CatExpressiveAction.SIT, 3_600L)
                }
                CatRoutineBehavior.NAP -> {
                    view?.showSpeech("Mrr... pora na drzemkę.")
                    view?.playAction(CatExpressiveAction.SLEEP, 6_000L)
                }
                CatRoutineBehavior.WATCH -> {
                    view?.showSpeech("Obserwuję otoczenie.")
                    view?.playAction(CatExpressiveAction.SIT, 2_800L)
                }
                CatRoutineBehavior.EXPLORE -> view?.playAction(CatExpressiveAction.NONE, 400L)
            }

            if (personalityStore.recordRoutineBehavior(behavior)) {
                refreshMotionTuning()
            }
        }
    }

    private fun noteUserInteraction() {
        val now = SystemClock.elapsedRealtime()
        lastUserInteractionAtMs = now
        routineEngine.resetCooldown(now)
    }

    private fun refreshMotionTuning() {
        val pet = petStore.getState()
        val profile = personalityStore.snapshot().profile
        refreshMotionTuning(pet, profile)
    }

    private fun refreshMotionTuning(
        pet: pl.cybercat.android.pet.PetState,
        profile: pl.cybercat.android.personality.PersonalityProfile
    ) {
        motionEnergy = pet.energy
        motionPlayfulness = profile.playfulness
        motionCalmness = profile.calmness
    }

    private fun applyPetMood() {
        noteUserInteraction()
        val state = petStore.getState()
        val snapshot = personalityStore.snapshot()
        refreshMotionTuning(state, snapshot.profile)
        val latestAction = snapshot.recentMemories.firstOrNull()?.action
        val mood = if (latestAction == null) {
            personalityEngine.idleEmotion(snapshot.profile, state)
        } else {
            personalityEngine.emotionFor(latestAction, snapshot.profile, state)
        }
        emotionEngine.request(mood, EmotionSource.PET_INTERACTION)
        overlayView?.setEmotion(mood)
        lastDisplayedEmotion = mood
    }

    private fun handlePetTap(zone: CatTouchZone) {
        noteUserInteraction()
        val state = petStore.perform(PetAction.PET)
        val snapshot = personalityStore.recordAction(PetAction.PET)
        personalityStore.recordTouchZone(zone)
        refreshMotionTuning(state, snapshot.profile)
        val reaction = touchReactionEngine.react(
            zone,
            snapshot.profile.affection,
            snapshot.profile.playfulness,
            snapshot.profile.calmness
        )
        emotionEngine.request(reaction.emotion, EmotionSource.PET_INTERACTION)
        overlayView?.setEmotion(reaction.emotion)
        overlayView?.showSpeech(reaction.message)
        val animation = when (reaction.action) {
            CatTouchAction.GREET -> CatExpressiveAction.GREET
            CatTouchAction.Nuzzle -> CatExpressiveAction.NUZZLE
            CatTouchAction.STRETCH -> CatExpressiveAction.STRETCH
            CatTouchAction.PLAYFUL -> CatExpressiveAction.PLAY
        }
        overlayView?.playAction(animation, 1_150L)
        lastDisplayedEmotion = reaction.emotion
    }

    private fun handleDoubleTap() {
        noteUserInteraction()
        val state = petStore.perform(PetAction.PLAY)
        val snapshot = personalityStore.recordAction(PetAction.PLAY)
        refreshMotionTuning(state, snapshot.profile)
        val emotion = personalityEngine.emotionFor(PetAction.PLAY, snapshot.profile, state)
        emotionEngine.request(emotion, EmotionSource.PET_INTERACTION)
        overlayView?.setEmotion(emotion)
        overlayView?.showSpeech("Ale zabawa!")
        overlayView?.playAction(CatExpressiveAction.PLAY, 1_300L)
        lastDisplayedEmotion = emotion
    }

    private fun handleLongPress() {
        noteUserInteraction()
        val state = petStore.perform(PetAction.PET)
        val snapshot = personalityStore.recordAction(PetAction.PET)
        refreshMotionTuning(state, snapshot.profile)
        val emotion = CatEmotion.TENDERNESS
        emotionEngine.request(emotion, EmotionSource.PET_INTERACTION)
        overlayView?.setEmotion(emotion)
        overlayView?.showSpeech("Lubię takie głaskanie.")
        overlayView?.playAction(CatExpressiveAction.STRETCH, 1_450L)
        lastDisplayedEmotion = emotion
    }

    private fun handleSwipeGesture(deltaX: Float, deltaY: Float) {
        noteUserInteraction()
        val params = layoutParams ?: return
        val view = overlayView ?: return
        val length = sqrt(deltaX * deltaX + deltaY * deltaY).coerceAtLeast(1f)
        val targetX = (params.x + deltaX / length * dp(190)).toInt()
        val targetY = (params.y + deltaY / length * dp(150)).toInt()
        motionEngine?.chaseTo(
            targetX,
            targetY,
            safeMinX,
            safeMaxX,
            safeMinY,
            safeMaxY
        )
        val facing = if (deltaX < 0f) -1 else 1
        view.setMotion(CatMotionState.RUN, facing)
        view.showSpeech("Złap mnie!")
        view.playAction(CatExpressiveAction.PLAY, 1_100L)
        val emotion = CatEmotion.EXCITEMENT
        emotionEngine.request(emotion, EmotionSource.PET_INTERACTION)
        view.setEmotion(emotion)
        lastDisplayedEmotion = emotion
    }

    private fun showNextEmotion() {
        emotionIndex = (emotionIndex + 1) % emotions.size
        val selected = emotions[emotionIndex]
        emotionEngine.request(selected, EmotionSource.DIRECT_USER)
        overlayView?.setEmotion(selected)
        lastDisplayedEmotion = selected
    }

    private fun stopOverlay() {
        handler.removeCallbacks(frameLoop)
        removeLaserPointer()
        removeWorldObject()
        overlayView?.let { view ->
            try {
                windowManager.removeViewImmediate(view)
            } catch (_: Exception) {
                // The system may already have removed the overlay window.
            }
        }
        overlayView = null
        layoutParams = null
        motionEngine = null
        isUserDragging = false
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Cyber Cat",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Informuje, że wirtualny kotek jest aktywny."
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        stopOverlay()
        if (screenReceiverRegistered) {
            try {
                unregisterReceiver(screenReceiver)
            } catch (_: IllegalArgumentException) {
                // Already unregistered.
            }
            screenReceiverRegistered = false
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_SHOW = "pl.cybercat.android.action.SHOW"
        const val ACTION_NEXT_EMOTION = "pl.cybercat.android.action.NEXT_EMOTION"
        const val ACTION_STOP = "pl.cybercat.android.action.STOP"
        const val ACTION_REFRESH_PET = "pl.cybercat.android.action.REFRESH_PET"
        const val ACTION_SET_EMOTION = "pl.cybercat.android.action.SET_EMOTION"
        const val ACTION_RELOAD_SPRITES = "pl.cybercat.android.action.RELOAD_SPRITES"
        const val ACTION_TOGGLE_LASER = "pl.cybercat.android.action.TOGGLE_LASER"
        const val ACTION_REFRESH_WORLD = "pl.cybercat.android.action.REFRESH_WORLD"
        const val WORLD_STATE_REFRESH_INTERVAL_MS = 60_000L
        const val WORLD_OBJECT_FIRST_DELAY_MS = 42_000L
        const val WORLD_OBJECT_MIN_IDLE_MS = 35_000L
        const val WORLD_OBJECT_INTERVAL_MS = 82_000L
        const val WORLD_OBJECT_RETRY_MS = 24_000L
        const val WORLD_OBJECT_LIFETIME_MS = 16_000L
        const val WORLD_OBJECT_CHASE_SPEED_DP_PER_SECOND = 92f
        const val EXTRA_EMOTION = "emotion_name"
        const val EXTRA_DURATION_MS = "emotion_duration_ms"

        private const val CHANNEL_ID = "cyber_cat_overlay"
        private const val NOTIFICATION_ID = 7301
        private const val FRAME_DELAY_MS = 33L
        private const val ROUTINE_EVALUATION_INTERVAL_MS = 5_000L
        private const val BOUNDS_REFRESH_INTERVAL_MS = 1_000L
        private const val AUTONOMOUS_EMOTION_DURATION_MS = 4_500L
    }
}
