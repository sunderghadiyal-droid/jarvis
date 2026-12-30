package com.vishal.jarvis.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavHostController
import com.vishal.jarvis.JarvisService
import com.vishal.jarvis.data.isOnline
import com.vishal.jarvis.ui.components.BackHeader
import com.vishal.jarvis.ui.components.ChipLabel
import com.vishal.jarvis.ui.components.GhostButton
import com.vishal.jarvis.ui.components.GlassPanel
import com.vishal.jarvis.ui.components.PrimaryButton
import com.vishal.jarvis.ui.theme.Palette
import com.vishal.jarvis.util.isAccessibilityOn

@Composable
fun DeviceHubScreen(nav: NavHostController) {
    val ctx = LocalContext.current
    var refresh by remember { mutableStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh++
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(obs)
        }
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        refresh++
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        BackHeader(title = "Device Hub", onBack = { nav.popBackStack() })
        Text(
            "Permissions aur integrations, alag-alag aur transparent. Pally kuch bhi khud se on nahi karti.",
            color = Palette.TextSecondary,
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(10.dp))

        key(refresh) {
            val micOn = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            val notifOn = Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            val accOn = isAccessibilityOn(ctx)
            val running = JarvisService.running
            val online = isOnline(ctx)

            GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Microphone", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Voice (tap-to-talk) Phase 2 me. Mic sirf bolne par on hoga, background me record nahi.",
                            color = Palette.TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    ChipLabel(if (micOn) "ON" else "OFF", color = if (micOn) Palette.Success else Palette.TextMuted)
                }
                if (!micOn) {
                    Spacer(Modifier.height(8.dp))
                    PrimaryButton("Mic permission do", onClick = {
                        permLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                    })
                }
            }

            GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Notifications", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Foreground service aur reminders ka status dikhane ke liye.",
                            color = Palette.TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    ChipLabel(if (notifOn) "ON" else "OFF", color = if (notifOn) Palette.Success else Palette.TextMuted)
                }
                if (!notifOn) {
                    Spacer(Modifier.height(8.dp))
                    PrimaryButton("Notification permission do", onClick = {
                        if (Build.VERSION.SDK_INT >= 33) {
                            permLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                        }
                    })
                }
            }

            GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Phone control (Accessibility), legacy", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Purani Jarvis engine: aapke bolne par screen padhna, tap, type ya scroll. Default OFF hai; app ise khud kabhi ON nahi karti. Poori screen access milti hai, isliye sirf zarurat par on karo.",
                            color = Palette.TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    ChipLabel(if (accOn) "ON" else "OFF", color = if (accOn) Palette.Warning else Palette.TextMuted)
                }
                Spacer(Modifier.height(8.dp))
                GhostButton("Accessibility settings kholo", onClick = {
                    try {
                        ctx.startActivity(
                            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (e: Exception) {
                    }
                })
            }

            GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Legacy Jarvis engine", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (running) "Chal raha hai: 'Hello Jarvis' ya 'Pally' bolkar jagao." else "Abhi band hai. Ye purana voice engine hai; naya voice system Phase 2 me aayega.",
                            color = Palette.TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    ChipLabel(if (running) "RUNNING" else "STOPPED", color = if (running) Palette.Success else Palette.TextMuted)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton("Sunna shuru karo", enabled = !running, onClick = {
                        val need = ArrayList<String>()
                        if (!micOn) need.add(Manifest.permission.RECORD_AUDIO)
                        if (Build.VERSION.SDK_INT >= 33 && !notifOn) need.add(Manifest.permission.POST_NOTIFICATIONS)
                        if (need.isNotEmpty()) {
                            permLauncher.launch(need.toTypedArray())
                        } else {
                            try {
                                val i = Intent(ctx, JarvisService::class.java).setAction(JarvisService.ACTION_START)
                                ContextCompat.startForegroundService(ctx, i)
                                refresh++
                            } catch (e: Exception) {
                            }
                        }
                    })
                    GhostButton("Band karo", enabled = running, onClick = {
                        try {
                            ctx.stopService(Intent(ctx, JarvisService::class.java))
                        } catch (e: Exception) {
                        }
                        refresh++
                    })
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Mic aur notification permission chahiye. Ye service sirf tab chalti hai jab aap khud start karo.",
                    color = Palette.TextMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Network", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
                        Text("Sach me check kiya gaya current status.", color = Palette.TextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                    ChipLabel(if (online) "Online" else "Offline", color = if (online) Palette.Success else Palette.Error)
                }
            }

            GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text("Aage ke integrations (Phase 5)", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "App launch, share sheet, alarms/timers, calendar aur contacts, sirf documented Android APIs aur permission ke saath. Abhi ye connected nahi hain aur Pally inka dawa nahi karti.",
                    color = Palette.TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}
