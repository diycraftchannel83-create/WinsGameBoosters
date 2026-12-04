package com.winsmediatama.winsgamebooster
import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.view.WindowManager
data class DeviceSnapshot(val ramUsedPercent:Int,val ramAvailableMb:Long,val thermal:String,val refreshRate:String)
object DeviceMonitor {
 fun read(context:Context):DeviceSnapshot {
  val am=context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
  val info=ActivityManager.MemoryInfo()
  am.getMemoryInfo(info)
  val total=info.totalMem.coerceAtLeast(1L)
  val used=(((total-info.availMem).toDouble()/total)*100).toInt().coerceIn(0,100)
  val thermal=if(Build.VERSION.SDK_INT>=29) {
   val pm=context.getSystemService(Context.POWER_SERVICE) as PowerManager
   when(pm.currentThermalStatus) {
    PowerManager.THERMAL_STATUS_NONE -> "Normal"
    PowerManager.THERMAL_STATUS_LIGHT -> "Light"
    PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
    PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
    PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
    PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
    PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
    else -> "Unknown"
   }
  } else "Unsupported"
  val displayManager=context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
  @Suppress("DEPRECATION")
  val hz=displayManager.defaultDisplay.refreshRate.toInt().toString()+" Hz"
  return DeviceSnapshot(used,info.availMem/(1024*1024),thermal,hz)
 }
}
