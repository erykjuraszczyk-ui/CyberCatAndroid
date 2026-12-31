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
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import pl.cybercat.android.MainActivity
import pl.cybercat.android.R
import pl.cybercat.android.behavior.CatEmotion
import pl.cybercat.android.behavior.CatMotionEngine
import pl.cybercat.android.behavior.EmotionEngine
import pl.cybercat.android.behavior.EmotionSource
import pl.cybercat.android.pet.PetAction
import pl.cybercat.android.pet.PetStateStore
import pl.cybercat.android.personality.PersonalityEngine
import pl.cybercat.android.personality.PersonalityMemoryStore
import kotlin.math.max
import kotlin.math.min

class CyberCatOverlayService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private val emotionEngine = EmotionEngine()
    private lateinit var petStore: PetStateStore
    private lateinit var personalityStore: PersonalityMemoryStore
    private val personalityEngine = PersonalityEngine()
    private val emotions = CatEmotion.values()

    private lateinit var windowManager: WindowManager
    private var overlayView: CatOverlayView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var motionEngine: CatMotionEngine? = null

    private var screenWidth = 0
    private var screenHeight = 0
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

            if (!isUserDragging) {
                val maxX = max(0, screenWidth - params.width)
                val frame = motion.step(0, maxX, now, delta)
                params.x = frame.x
                params.y = frame.y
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

        if (intent?.action == ACTION_SET_EMOTION) {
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
        val metrics = resources.displayMetrics
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels

        val size = dp(112)
        val initialX = (screenWidth * 0.56f).toInt().coerceIn(0, max(0, screenWidth - size))
        val initialY = (screenHeight - size - dp(150)).coerceAtLeast(dp(30))

        val view = CatOverlayView(this).apply {
            windowX = initialX
            windowY = initialY
            onTap = { handlePetTap() }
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
        motionEngine = CatMotionEngine(initialX, initialY, metrics.density)

        lastFrameAt = 0L
        handler.removeCallbacks(frameLoop)
        if (screenActive) handler.post(frameLoop)
    }

    private fun moveByUser(x: Int, y: Int, dragging: Boolean) {
        val view = overlayView ?: return
        val params = layoutParams ?: return

        isUserDragging = dragging
        val maxX = max(0, screenWidth - params.width)
        val maxY = max(0, screenHeight - params.height)
        params.x = min(max(x, 0), maxX)
        params.y = min(max(y, 0), maxY)

        try {
            windowManager.updateViewLayout(view, params)
            view.setWindowPosition(params.x, params.y)
            motionEngine?.moveTo(params.x, params.y)
        } catch (_: Exception) {
            stopOverlay()
            stopSelf()
        }
    }



    private fun applyPetMood() {
        val state = petStore.getState()
        val snapshot = personalityStore.snapshot()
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

    private fun handlePetTap() {
        // A tap is a petting event saved in the local personality journal.
        val state = petStore.perform(PetAction.PET)
        val snapshot = personalityStore.recordAction(PetAction.PET)
        val emotion = personalityEngine.emotionFor(PetAction.PET, snapshot.profile, state)
        emotionEngine.request(emotion, EmotionSource.PET_INTERACTION)
        overlayView?.setEmotion(emotion)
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
        const val EXTRA_EMOTION = "emotion_name"
        const val EXTRA_DURATION_MS = "emotion_duration_ms"

        private const val CHANNEL_ID = "cyber_cat_overlay"
        private const val NOTIFICATION_ID = 7301
        private const val FRAME_DELAY_MS = 33L
    }
}
