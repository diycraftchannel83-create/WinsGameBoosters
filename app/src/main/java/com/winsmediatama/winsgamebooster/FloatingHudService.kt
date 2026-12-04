package com.winsmediatama.winsgamebooster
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

class FloatingHudService : Service() {
 private lateinit var windowManager: WindowManager
 private var hudView: TextView? = null
 private val handler = Handler(Looper.getMainLooper())
 private val refreshTask = object : Runnable {
  override fun run() { refreshHud(); handler.postDelayed(this, 2000L) }
 }
 override fun onCreate() {
  super.onCreate()
  windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
  showHud()
  handler.post(refreshTask)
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
   if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
   else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
   WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
   PixelFormat.TRANSLUCENT
  ).apply { gravity = Gravity.TOP or Gravity.END; x = 16; y = 140 }
  view.setOnTouchListener(object : View.OnTouchListener {
   private var downX = 0f
   private var downY = 0f
   private var startX = 0
   private var startY = 0
   override fun onTouch(v: View, event: MotionEvent): Boolean {
    when (event.action) {
     MotionEvent.ACTION_DOWN -> {
      downX = event.rawX; downY = event.rawY
      startX = params.x; startY = params.y
      return true
     }
     MotionEvent.ACTION_MOVE -> {
      params.x = (startX + downX - event.rawX).toInt().coerceAtLeast(0)
      params.y = (startY + event.rawY - downY).toInt().coerceAtLeast(0)
      windowManager.updateViewLayout(view, params)
      return true
     }
     MotionEvent.ACTION_UP -> {
      if (kotlin.math.abs(event.rawX-downX)<8 && kotlin.math.abs(event.rawY-downY)<8) stopSelf()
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
  val snapshot = DeviceMonitor.read(this)
  view.text = "WINS HUD  •  TAP TO CLOSE\nRAM ${snapshot.ramUsedPercent}%  |  ${snapshot.ramAvailableMb} MB FREE\nTHERMAL ${snapshot.thermal}  |  ${snapshot.refreshRate}\nFPS N/A  •  Android API restriction"
 }
 override fun onDestroy() {
  handler.removeCallbacks(refreshTask)
  hudView?.let { runCatching { windowManager.removeView(it) } }
  hudView = null
  super.onDestroy()
 }
 override fun onBind(intent: Intent?): IBinder? = null
}
