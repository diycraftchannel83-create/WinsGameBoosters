package com.winsmediatama.winsgamebooster

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

private val Bg = Color(0xFF070D13)
private val Panel = Color(0xFF101B25)
private val Neon = Color(0xFF45E6BD)
private val Cyan = Color(0xFF36C9F2)

@Composable
fun WinsGameBoosterScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var network by remember { mutableStateOf(NetworkSnapshot(null, null, null, "Not tested")) }
    var device by remember { mutableStateOf(DeviceMonitor.read(context)) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Ready to play") }
    var session by remember { mutableStateOf(GamingSessionStore.state(context)) }

    LaunchedEffect(Unit) {
        while (true) {
            device = DeviceMonitor.read(context)
            session = GamingSessionStore.state(context)
            delay(1000L)
        }
    }

    LaunchedEffect(session.isRunning) {
        while (session.isRunning) {
            try { network = NetworkMonitor.measure(context) } catch (_: Exception) { }
            session = GamingSessionStore.state(context)
            delay(10_000L)
        }
    }

    Surface(Modifier.fillMaxSize(), color = Bg) {
        Column(
            Modifier.fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("WINS", color = Neon, fontSize = 26.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                    Text("GAME BOOSTER", color = Color.White, fontSize = 13.sp, letterSpacing = 2.sp)
                }
                AssistChip(onClick = {}, label = { Text("SYSTEM READY", color = Neon) })
            }

            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                Column(
                    Modifier.fillMaxWidth().padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text("GAMING PERFORMANCE", color = Neon, fontSize = 12.sp, letterSpacing = 2.sp)
                    Text("READY TO PLAY", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Box(
                        Modifier.size(96.dp).background(
                            Brush.linearGradient(listOf(Neon.copy(alpha = .25f), Cyan.copy(alpha = .12f))),
                            RoundedCornerShape(60.dp)
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Bolt, null, tint = Neon, modifier = Modifier.size(52.dp))
                    }
                    Text(message, color = Color.LightGray, fontSize = 11.sp)

                    Button(
                        onClick = {
                            if (!busy) {
                                busy = true
                                scope.launch {
                                    message = "Checking connection..."
                                    try {
                                        network = NetworkMonitor.measure(context)
                                        device = DeviceMonitor.read(context)
                                        message = "Diagnostics complete"
                                    } catch (_: Exception) {
                                        message = "Diagnostics unavailable. Check connection."
                                    } finally {
                                        busy = false
                                    }
                                }
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Neon, contentColor = Bg)
                    ) {
                        Text(if (busy) "CHECKING..." else "PRE-GAME CHECK", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                                val settingsIntent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:" + context.packageName)
                                )
                                context.startActivity(settingsIntent)
                                Toast.makeText(
                                    context,
                                    "Allow display over other apps, return here, then tap ENABLE FLOATING HUD again.",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                try {
                                    ContextCompat.startForegroundService(context, Intent(context, FloatingHudService::class.java))
                                    Toast.makeText(context, "Floating HUD enabled. Tap the HUD to close it.", Toast.LENGTH_SHORT).show()
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Unable to start Floating HUD. Reopen the app and try again.", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("ENABLE FLOATING HUD")
                    }

                    OutlinedButton(
                        onClick = {
                            val launchIntent = context.packageManager.getLaunchIntentForPackage(GameLauncher.MLBB_PACKAGE)
                            if (launchIntent != null) {
                                context.startActivity(launchIntent)
                                message = "Launching Mobile Legends..."
                            } else {
                                message = "Mobile Legends not found"
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Gamepad, null)
                        Spacer(Modifier.width(8.dp))
                        Text("LAUNCH MOBILE LEGENDS")
                    }
                }
            }

            AntiLagPanel(
                device = device,
                network = network,
                onNetworkSettings = { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) },
                onBatterySettings = { context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)) },
                onDisplaySettings = { context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS)) }
            )

            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GAMING SESSION", color = Neon, fontWeight = FontWeight.Bold)
                    Text(
                        if (session.isRunning) "SESSION ACTIVE · ${GamingSessionStore.formatDuration(session.elapsedMillis)}"
                        else "SESSION READY",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Last session: ${GamingSessionStore.formatDuration(session.lastSessionMillis)}",
                        color = Color.LightGray,
                        fontSize = 12.sp
                    )
                    Button(
                        onClick = {
                            if (session.isRunning) {
                                GamingSessionStore.stop(context)
                                session = GamingSessionStore.state(context)
                                message = "Gaming session saved"
                            } else {
                                GamingSessionStore.start(context)
                                session = GamingSessionStore.state(context)
                                message = "Gaming session started"
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (session.isRunning) Color(0xFFFF765E) else Neon,
                            contentColor = Bg
                        )
                    ) {
                        Text(if (session.isRunning) "END SESSION & SAVE" else "START GAMING SESSION")
                    }
                }
            }

            Text("LIVE DIAGNOSTICS", color = Cyan, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Metric("TCP LATENCY", network.latencyMs?.toString()?.plus(" ms") ?: "--", Icons.Default.NetworkCheck, Modifier.weight(1f))
                Metric("TCP JITTER", network.jitterMs?.toString()?.plus(" ms") ?: "--", Icons.Default.NetworkCheck, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Metric("RAM USED", device.ramUsedPercent.toString() + "%", Icons.Default.Bolt, Modifier.weight(1f))
                Metric("THERMAL", device.thermal, Icons.Default.Thermostat, Modifier.weight(1f))
            }

            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("NETWORK STATUS", color = Neon, fontWeight = FontWeight.Bold)
                    Text("Cloudflare TCP connection probe · not MLBB match ping", color = Color.Gray, fontSize = 10.sp)
                    Text("Connection: " + network.connection, color = Color.White)
                    Text(
                        "TCP probe failure estimate: " + (network.lossPercent?.toString()?.plus("%") ?: "Not tested"),
                        color = Color.LightGray,
                        fontSize = 12.sp
                    )
                    Text(
                        "Available RAM: " + device.ramAvailableMb + " MB · Display: " + device.refreshRate,
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )
                }
            }

            Text(
                "FPS: Not exposed universally for third-party apps on Android. No fabricated readings.",
                color = Color.Gray,
                fontSize = 10.sp
            )
            Text(
                "WINS MEDIATAMA • PERFORMANCE TOOLS",
                color = Color(0xFF607482),
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun Metric(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = Cyan, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, color = Color.LightGray, fontSize = 10.sp, letterSpacing = 1.sp)
            }
            Text(value, color = Neon, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        }
    }
}


@Composable
private fun AntiLagPanel(
    device: DeviceSnapshot,
    network: NetworkSnapshot,
    onNetworkSettings: () -> Unit,
    onBatterySettings: () -> Unit,
    onDisplaySettings: () -> Unit
) {
    val advice = AntiLagEngine.evaluate(device, network)
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ANTI LAG ASSISTANT", color = Neon, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                AssistChip(onClick = {}, label = { Text(advice.status, color = advice.color) })
            }
            Text(advice.summary, color = Color.White, fontWeight = FontWeight.SemiBold)
            advice.tips.forEach { tip ->
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("•", color = Cyan)
                    Text(tip, color = Color.LightGray, fontSize = 12.sp)
                }
            }
            Text("Pengaturan dilakukan melalui menu Android. Aplikasi tidak mematikan proses lain atau mengubah clock CPU/GPU.", color = Color.Gray, fontSize = 10.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                OutlinedButton(onClick = onNetworkSettings, modifier = Modifier.weight(1f)) { Text("NETWORK", fontSize = 10.sp) }
                OutlinedButton(onClick = onBatterySettings, modifier = Modifier.weight(1f)) { Text("BATTERY", fontSize = 10.sp) }
                OutlinedButton(onClick = onDisplaySettings, modifier = Modifier.weight(1f)) { Text("DISPLAY", fontSize = 10.sp) }
            }
        }
    }
}
