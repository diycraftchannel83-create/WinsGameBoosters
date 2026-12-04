package com.winsmediatama.winsgamebooster

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class FloatingHudService : Service() {
    private lateinit var windowManager: WindowManager
    private var hudView: TextView? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val handler = Handler(Looper.getMainLooper())
    private var networkSnapshot = NetworkSnapshot(null, null, null, "Checking")
    private val deviceRefreshTask = object : Runnable {
        override fun run() {
            refreshHud()
            handler.postDelayed(this, 2000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        try {
            showHud()
            handler.post(deviceRefreshTask)
            serviceScope.launch {
                while (isActive) {
                    try {
                        networkSnapshot = NetworkMonitor.measure(this@FloatingHudService)
                    } catch (_: Exception) {
                        networkSnapshot = NetworkSnapshot(null, null, null, "Unavailable")
                    }
                    refreshHud()
                    delay(10_000L)
                }
            }
        } catch (_: Exception) {
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY\n\n    private fun startAsForeground() {
        val channelId = "wins_game_hud"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Gaming HUD monitor",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Keeps the user-enabled floating gaming monitor active." }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Wins Game Booster is active")
            .setContentText("Floating performance monitor is running. Tap the HUD to close.")
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                42,
                notification,
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(42, notification)
        }
    }

    private fun showHud() {
        if (hudView != null) return
        val view = TextView(this).apply {
            text = "WINS HUD\nPreparing diagnostics..."
            textSize = 11f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(18, 12, 18, 12)
            background = GradientDrawable().apply {
                setColor(Color.argb(235, 8, 20, 28))
                setStroke(2, Color.rgb(69, 230, 189))
                cornerRadius = 24f
            }
            contentDescription = "Wins Game Booster floating monitor. Tap to close."
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 16
            y = 140
        }

        view.setOnTouchListener(object : View.OnTouchListener {
            private var downX = 0f
            private var downY = 0f
            private var startX = 0
            private var startY = 0

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.rawX
                        downY = event.rawY
                        startX = params.x
                        startY = params.y
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = (startX + downX - event.rawX).toInt().coerceAtLeast(0)
                        params.y = (startY + event.rawY - downY).toInt().coerceAtLeast(0)
                        windowManager.updateViewLayout(view, params)
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (kotlin.math.abs(event.rawX - downX) < 8 &&
                            kotlin.math.abs(event.rawY - downY) < 8
                        ) stopSelf()
                        return true
                    }
                }
                return false
            }
        })
        windowManager.addView(view, params)
        hudView = view
    }

    private fun refreshHud() {
        val view = hudView ?: return
        val device = DeviceMonitor.read(this)
        val thermalWarning = device.thermal in listOf("Severe", "Critical", "Emergency", "Shutdown")
        val networkText = networkSnapshot.latencyMs?.let { "${it} ms" } ?: "--"
        val jitterText = networkSnapshot.jitterMs?.let { "${it} ms" } ?: "--"
        view.text = buildString {
            append("WINS HUD  •  TAP TO CLOSE\n")
            append("TCP ${networkText}  |  JITTER ${jitterText}\n")
            append("RAM ${device.ramUsedPercent}%  |  ${device.ramAvailableMb} MB FREE\n")
            append("THERMAL ${device.thermal}  |  ${device.refreshRate}")
            if (thermalWarning) append("\nWARNING: DEVICE HOT - TAKE A BREAK")
        }
        view.setTextColor(if (thermalWarning) Color.rgb(255, 115, 90) else Color.WHITE)
    }

    override fun onDestroy() {
        handler.removeCallbacks(deviceRefreshTask)
        serviceScope.cancel()
        hudView?.let { runCatching { windowManager.removeView(it) } }
        hudView = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) stopForeground(STOP_FOREGROUND_REMOVE)
        else stopForeground(true)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
