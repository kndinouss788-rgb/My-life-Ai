package com.mylifeai.app.companion

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.setViewTreeLifecycleOwner
import com.mylifeai.app.BuildConfig
import com.mylifeai.app.voice.CompanionVoiceEngine
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.random.Random

/**
 * User-started, permission-gated floating companion.
 * The small overlay window follows a slow 2D wander path and remains draggable.
 */
class CompanionOverlayService : LifecycleService() {
    private lateinit var windowManager: WindowManager
    private lateinit var voiceEngine: CompanionVoiceEngine
    private lateinit var windowParams: WindowManager.LayoutParams
    private var overlayRoot: TouchOverlayFrameLayout? = null
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var touchStartX = 0f
    private var touchStartY = 0f
    private var windowStartX = 0
    private var windowStartY = 0
    private var dragging = false
    private var facing by mutableStateOf(1f)
    private var mood by mutableStateOf(CompanionMood.IDLE)
    private var targetX = 0
    private var targetY = 0
    private var lastTick = 0L
    private var pauseUntilMs = 0L

    private val handler = Handler(Looper.getMainLooper())
    private val wander = object : Runnable {
        override fun run() {
            moveTowardTarget()
            handler.postDelayed(this, FRAME_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        voiceEngine = CompanionVoiceEngine(this, BuildConfig.VOICE_API_URL)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_STOP) {
            stopOverlay()
            stopSelf()
            return START_NOT_STICKY
        }
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        startCompanionForeground()
        if (overlayRoot == null) attachOverlay()
        return START_STICKY
    }

    private fun startCompanionForeground() {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("MY LIFE AI — compagnon actif")
            .setContentText("Ton compagnon se promène sur l'écran. Fais-le glisser pour le déplacer.")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun attachOverlay() {
        val width = dp(178)
        val height = dp(190)
        windowParams = WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(12)
            y = dp(92)
        }

        val root = TouchOverlayFrameLayout(this) { event -> handleTouch(event) }
        val composeView = ComposeView(this)
        composeView.setViewTreeLifecycleOwner(this)
        composeView.setContent {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CompanionCreature(
                    mood = mood,
                    modifier = Modifier.graphicsLayer(scaleX = facing).size(154.dp),
                    size = 154.dp,
                    onTap = { celebrateTap() }
                )
            }
        }
        root.addView(
            composeView,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )

        try {
            windowManager.addView(root, windowParams)
            overlayRoot = root
            chooseNextDestination()
            lastTick = SystemClock.uptimeMillis()
            handler.post(wander)
            isRunning = true
        } catch (_: WindowManager.BadTokenException) {
            overlayRoot = null
            stopSelf()
        } catch (_: SecurityException) {
            overlayRoot = null
            stopSelf()
        }
    }

    private fun handleTouch(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.rawX
                lastTouchY = event.rawY
                touchStartX = event.rawX
                touchStartY = event.rawY
                windowStartX = windowParams.x
                windowStartY = windowParams.y
                dragging = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - touchStartX
                val dy = event.rawY - touchStartY
                if (!dragging && hypot(dx, dy) > dp(7)) dragging = true
                if (dragging) {
                    val bounds = movementBounds()
                    windowParams.x = (windowStartX + dx.toInt()).coerceIn(0, bounds.first)
                    windowParams.y = (windowStartY + dy.toInt()).coerceIn(bounds.second.first, bounds.second.second)
                    try {
                        overlayRoot?.let { windowManager.updateViewLayout(it, windowParams) }
                    } catch (_: IllegalArgumentException) {
                        stopOverlay()
                    }
                }
                lastTouchX = event.rawX
                lastTouchY = event.rawY
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!dragging) celebrateTap()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                dragging = false
                return true
            }
        }
        return true
    }

    private fun celebrateTap() {
        mood = CompanionMood.HAPPY
        voiceEngine.speak("Hé ! Tu m'as trouvé. On explore ton écran ?")
        handler.postDelayed({
            if (overlayRoot != null && mood == CompanionMood.HAPPY) mood = CompanionMood.IDLE
        }, 1600L)
    }

    private fun moveTowardTarget() {
        if (overlayRoot == null || dragging) {
            lastTick = SystemClock.uptimeMillis()
            return
        }

        val now = SystemClock.uptimeMillis()
        if (now < pauseUntilMs) {
            mood = CompanionMood.IDLE
            lastTick = now
            return
        }
        val deltaMs = (now - lastTick).coerceIn(1L, 90L)
        lastTick = now
        val dx = (targetX - windowParams.x).toFloat()
        val dy = (targetY - windowParams.y).toFloat()
        val distance = hypot(dx, dy)

        if (distance < dp(16)) {
            chooseNextDestination()
            mood = CompanionMood.IDLE
            pauseUntilMs = now + Random.nextLong(900L, 2400L)
            return
        }

        val speed = dp(38).toFloat() * (deltaMs / 1000f)
        val step = min(speed, distance)
        windowParams.x += (dx / distance * step).toInt()
        windowParams.y += (dy / distance * step).toInt()
        facing = if (dx >= 0f) 1f else -1f
        if (mood != CompanionMood.HAPPY) mood = CompanionMood.WALKING

        try {
            overlayRoot?.let { windowManager.updateViewLayout(it, windowParams) }
        } catch (_: IllegalArgumentException) {
            stopOverlay()
        }
    }

    private fun chooseNextDestination() {
        val bounds = movementBounds()
        targetX = Random.nextInt(0, bounds.first + 1)
        targetY = Random.nextInt(bounds.second.first, bounds.second.second + 1)
    }

    private fun movementBounds(): Pair<Int, Pair<Int, Int>> {
        val metrics = resources.displayMetrics
        val maxX = (metrics.widthPixels - dp(178)).coerceAtLeast(0)
        val minY = dp(42)
        val maxY = (metrics.heightPixels - dp(190) - dp(56)).coerceAtLeast(minY)
        return maxX to (minY to maxY)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun stopOverlay() {
        handler.removeCallbacks(wander)
        overlayRoot?.let {
            try {
                windowManager.removeView(it)
            } catch (_: IllegalArgumentException) {
                // The system may already have detached the overlay.
            }
        }
        overlayRoot = null
        isRunning = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Compagnon flottant",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        stopOverlay()
        if (::voiceEngine.isInitialized) voiceEngine.close()
        super.onDestroy()
    }

    override fun onBind(intent: Intent): IBinder? = super.onBind(intent)

    private class TouchOverlayFrameLayout(
        context: android.content.Context,
        private val handle: (MotionEvent) -> Boolean
    ) : FrameLayout(context) {
        override fun dispatchTouchEvent(event: MotionEvent): Boolean = handle(event)
    }

    companion object {
        const val ACTION_START = "com.mylifeai.app.action.START_COMPANION_OVERLAY"
        const val ACTION_STOP = "com.mylifeai.app.action.STOP_COMPANION_OVERLAY"
        @Volatile var isRunning: Boolean = false
            private set
        private const val CHANNEL_ID = "mylife_companion_overlay"
        private const val NOTIFICATION_ID = 6102
        private const val FRAME_MS = 40L
    }
}
