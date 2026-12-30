package com.vishal.jarvis

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun isAccessibilityOn(ctx: Context): Boolean {
    val expected = ctx.packageName + "/" + JarvisAccessibilityService::class.java.name
    val enabled = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
    return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF22D3EE),
                    background = Color(0xFF04070D),
                    surface = Color(0xFF0B1220)
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF04070D)) {
                    JarvisScreen()
                }
            }
        }
    }
}

@Composable
fun JarvisScreen() {
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var refresh by remember { mutableIntStateOf(0) }
    var accOn by remember { mutableStateOf(false) }
    var micOn by remember { mutableStateOf(false) }
    var notifOn by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }
    var ctrlOn by remember { mutableStateOf(false) }

    var apiKey by remember { mutableStateOf(Prefs.apiKey(ctx)) }
    var model by remember { mutableStateOf(Prefs.model(ctx)) }
    var wake by remember { mutableStateOf(Prefs.wakeWord(ctx)) }
    var savedMsg by remember { mutableStateOf("") }

    var testText by remember { mutableStateOf("") }
    var reply by remember { mutableStateOf("") }
    var thinking by remember { mutableStateOf(false) }

    fun loadStatus() {
        accOn = isAccessibilityOn(ctx)
        micOn = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        notifOn = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        running = JarvisService.running
        ctrlOn = PhoneController.isReady()
    }

    LaunchedEffect(refresh) { loadStatus() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun startJarvis(action: String) {
        val i = Intent(ctx, JarvisService::class.java).setAction(action)
        try {
            ContextCompat.startForegroundService(ctx, i)
        } catch (e: Exception) {
            reply = "Service start nahi hui: " + (e.message ?: "")
        }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
        refresh++
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("JARVIS", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color(0xFF22D3EE))
        Text("Vishal ka phone assistant", color = Color(0xFF7D92AD), fontSize = 13.sp)

        StatusLine("Accessibility (phone control)", accOn)
        StatusLine("Phone control ready", ctrlOn)
        StatusLine("Mic permission", micOn)
        StatusLine("Notification permission", notifOn)
        StatusLine("Listening service", running)

        Button(
            onClick = {
                ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("1. Accessibility on karo") }

        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = { Text("Gemini API key") },
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true
        )
        OutlinedTextField(
            value = model,
            onValueChange = { model = it },
            label = { Text("Model") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Button(
            onClick = {
                Prefs.setApiKey(ctx, apiKey)
                Prefs.setModel(ctx, model)
                savedMsg = "Key aur model save ho gaya"
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("2. Key save karo") }
        if (savedMsg.isNotEmpty()) Text(savedMsg, color = Color(0xFF34D399), fontSize = 13.sp)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = wake, onCheckedChange = {
                wake = it
                Prefs.setWakeWord(ctx, it)
            })
            Spacer(Modifier.width(8.dp))
            Text("\"Hello Jarvis\" bolkar jagao", color = Color(0xFFE6F1FF), fontSize = 14.sp)
        }

        Button(
            onClick = {
                val needed = ArrayList<String>()
                if (!micOn) needed.add(Manifest.permission.RECORD_AUDIO)
                if (Build.VERSION.SDK_INT >= 33 && !notifOn) needed.add(Manifest.permission.POST_NOTIFICATIONS)
                if (needed.isNotEmpty()) {
                    permLauncher.launch(needed.toTypedArray())
                } else {
                    startJarvis(JarvisService.ACTION_START)
                    refresh++
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("3. Jarvis sunna shuru karo") }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { startJarvis(JarvisService.ACTION_LISTEN) }, modifier = Modifier.weight(1f)) {
                Text("Ab bolo")
            }
            Button(
                onClick = {
                    ctx.stopService(Intent(ctx, JarvisService::class.java))
                    refresh++
                },
                modifier = Modifier.weight(1f)
            ) { Text("Band karo") }
        }

        Text("Bina bole test karo", color = Color(0xFF7D92AD), fontSize = 13.sp)
        OutlinedTextField(
            value = testText,
            onValueChange = { testText = it },
            label = { Text("Yahan likho...") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                if (testText.isBlank() || thinking) return@Button
                thinking = true
                reply = "Soch raha hun..."
                val question = testText
                testText = ""
                scope.launch {
                    val r = withContext(Dispatchers.IO) {
                        try {
                            GeminiClient(ctx).ask(question)
                        } catch (e: Exception) {
                            "Error: " + (e.message ?: "")
                        }
                    }
                    reply = r
                    thinking = false
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Test bhejo") }

        if (reply.isNotEmpty()) {
            Text(reply, color = Color(0xFFE6F1FF), fontSize = 14.sp)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun StatusLine(label: String, on: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(if (on) Color(0xFF34D399) else Color(0xFF64748B), RoundedCornerShape(50))
        )
        Spacer(Modifier.width(8.dp))
        Text(label, color = Color(0xFFE6F1FF), fontSize = 14.sp)
        Spacer(Modifier.weight(1f))
        Text(if (on) "ON" else "OFF", color = if (on) Color(0xFF34D399) else Color(0xFF64748B), fontSize = 12.sp)
    }
}
