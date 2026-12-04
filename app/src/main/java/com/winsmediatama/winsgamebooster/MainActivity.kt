package com.winsmediatama.winsgamebooster
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  WindowCompat.setDecorFitsSystemWindows(window, false)
  window.statusBarColor = android.graphics.Color.rgb(7,13,19)
  window.navigationBarColor = android.graphics.Color.rgb(7,13,19)
  setContent {
   MaterialTheme(colorScheme = darkColorScheme(primary=Color(0xFF45E6BD), secondary=Color(0xFF36C9F2), background=Color(0xFF070D13), surface=Color(0xFF101B25), onSurface=Color.White)) {
    WinsGameBoosterScreen()
   }
  }
 }
}
