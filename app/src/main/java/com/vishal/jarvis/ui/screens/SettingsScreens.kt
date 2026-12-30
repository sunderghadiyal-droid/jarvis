package com.vishal.jarvis.ui.screens

import android.content.Intent
import android.os.Build
import android.speech.SpeechRecognizer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vishal.jarvis.Prefs
import com.vishal.jarvis.data.ActivityLog
import com.vishal.jarvis.data.ChatResult
import com.vishal.jarvis.data.ChatStore
import com.vishal.jarvis.data.MemoryStore
import com.vishal.jarvis.data.PallyChatClient
import com.vishal.jarvis.ui.components.BackHeader
import com.vishal.jarvis.ui.components.ChipLabel
import com.vishal.jarvis.ui.components.GhostButton
import com.vishal.jarvis.ui.components.GlassPanel
import com.vishal.jarvis.ui.components.PrimaryButton
import com.vishal.jarvis.ui.components.SettingRow
import com.vishal.jarvis.ui.components.pallyFieldColors
import com.vishal.jarvis.ui.nav.Routes
import com.vishal.jarvis.ui.theme.Palette
import com.vishal.jarvis.voice.VoiceController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(nav: NavHostController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        BackHeader(title = "Settings", onBack = { nav.popBackStack() })
        SettingRow("Voice", "Tap-to-talk, barge-in, awaaz test") { nav.navigate(Routes.SETTINGS_VOICE) }
        SettingRow("AI connection", "Gemini key (encrypted on phone), model, test") { nav.navigate(Routes.SETTINGS_AI) }
        SettingRow("Appearance", "Reduce motion, orb states preview") { nav.navigate(Routes.SETTINGS_APPEARANCE) }
        SettingRow("Privacy & security", "Export, delete, retention") { nav.navigate(Routes.SETTINGS_PRIVACY) }
        SettingRow("About & diagnostics", "Version, models, limits") { nav.navigate(Routes.SETTINGS_ABOUT) }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun VoiceSettingsScreen(nav: NavHostController) {
    val ctx = LocalContext.current
    val sttOk = remember { SpeechRecognizer.isRecognitionAvailable(ctx) }
    val tester = remember { VoiceController(ctx) }
    var testMsg by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        tester.onError = { e -> testMsg = e }
        onDispose { tester.shutdown() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        BackHeader(title = "Voice", onBack = { nav.popBackStack() })
        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Tap-to-talk", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                ChipLabel("Ready", Palette.Success)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Chat me orb ya mic par tap karke bolo. Rukte hi Pally samajh kar jawab degi.",
                color = Palette.TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Barge-in", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                ChipLabel("Ready", Palette.Success)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Pally bol rahi ho (orb / mic par tap karo) to aawaz ruk jati hai aur turant sunna shuru ho jata hai.",
                color = Palette.TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Speech service (mic)", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                ChipLabel(if (sttOk) "Mil gaya" else "Nahi mila", if (sttOk) Palette.Success else Palette.Warning)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                if (sttOk) "Google speech recognition (hi-IN) phone par available hai."
                else "Phone me Google speech service nahi mili. Settings → Apps → Google → Speech recognition on karo, ya Play Store se 'Speech Recognition & Synthesis' install karo. Tab tak likh kar baat karo.",
                color = Palette.TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text("Awaaz (Text-to-Speech)", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Jawab phone ki Text-to-Speech engine se Hindi (hi-IN) me sunaya jayega; Hindi voice na mile to English fallback chalega. Neeche button se test karo.",
                color = Palette.TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))
            GhostButton("Awaaz test karo", onClick = {
                testMsg = null
                tester.speak("Namaste Vishal, main Pally hoon. Aaap kaise ho?")
            })
            if (testMsg != null) {
                Spacer(Modifier.height(6.dp))
                Text(testMsg ?: "", color = Palette.Error, style = MaterialTheme.typography.bodySmall)
            }
        }
        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Wake phrase 'Hey Pally'", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                ChipLabel("Phase 6", color = Palette.Warning)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Selected-assistant role aur on-device hotword par depend karta hai. Device par verify hone tak supported nahi maana jayega. Fallback: app shortcut, quick tile, notification action aur tap-to-talk.",
                color = Palette.TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun AppearanceSettingsScreen(
    nav: NavHostController,
    reduceMotion: Boolean,
    onReduceMotionChange: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        BackHeader(title = "Appearance", onBack = { nav.popBackStack() })
        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Reduce motion", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Orb ki ambient movement band, transitions shaant. Battery aur accessibility ke liye.",
                        color = Palette.TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(
                    checked = reduceMotion,
                    onCheckedChange = onReduceMotionChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Palette.Bg0,
                        checkedTrackColor = Palette.Cyan,
                        uncheckedThumbColor = Palette.TextMuted,
                        uncheckedTrackColor = Palette.SurfaceGlass
                    )
                )
            }
        }
        SettingRow("Orb states preview (demo)", "8 states ka canvas orb, labelled demo") { nav.navigate(Routes.ORB_PREVIEW) }
        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text("Palette", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(Palette.Cyan, Palette.Blue, Palette.Violet, Palette.Success, Palette.Warning, Palette.Error).forEach { c ->
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(50))
                            .background(c)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Obsidian Aurora Glass. Contrast ratios unit tests me check hote hain.",
                color = Palette.TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun PrivacySettingsScreen(nav: NavHostController) {
    val ctx = LocalContext.current
    var confirmTarget by remember { mutableStateOf<String?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        BackHeader(title = "Privacy & security", onBack = { nav.popBackStack() })
        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text("Data kahan hai", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Chat, memory aur activity sirf is phone ki private storage me hain. Cloud sync abhi nahi hai (Phase 4 me opt-in hoga). Network request sirf Gemini chat ke liye jaati hai jab aap bhejte ho.",
                color = Palette.TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text("Export", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Chat, memory aur activity ka JSON text share sheet me khulega. Aap khud choose karo kahan bhejna hai.",
                color = Palette.TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Mera data export karo", onClick = {
                val payload = buildString {
                    appendLine("PALLY DATA EXPORT")
                    appendLine("time: " + SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date()))
                    appendLine()
                    appendLine("== CHAT ==")
                    appendLine(ChatStore(ctx).exportJson())
                    appendLine("== MEMORY ==")
                    appendLine(MemoryStore(ctx).exportJson())
                    appendLine("== ACTIVITY ==")
                    appendLine(ActivityLog.exportJson(ctx))
                }
                try {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, payload)
                    }
                    ctx.startActivity(Intent.createChooser(intent, "Pally data export"))
                    ActivityLog.add(ctx, "Data export kiya", "Share sheet", "system")
                } catch (e: Exception) {
                    msg = "Share sheet nahi khula"
                }
            })
        }
        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text("Delete", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            GhostButton("Chat history delete karo", onClick = { confirmTarget = "chat" })
            Spacer(Modifier.height(8.dp))
            GhostButton("Saari memories delete karo", onClick = { confirmTarget = "memories" })
            Spacer(Modifier.height(8.dp))
            GhostButton("Activity log delete karo", onClick = { confirmTarget = "activity" })
            if (msg != null) {
                Spacer(Modifier.height(6.dp))
                Text(msg ?: "", color = Palette.Warning, style = MaterialTheme.typography.bodySmall)
            }
        }
        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text("Secrets", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Passwords, OTP, card numbers kabhi store nahi hote, memory me bhi nahi. API key Android Keystore se encrypted hoti hai.",
                color = Palette.TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(20.dp))
    }

    val target = confirmTarget
    if (target != null) {
        val title = when (target) {
            "chat" -> "Chat history delete karein?"
            "memories" -> "Saari memories delete karein?"
            else -> "Activity log delete karein?"
        }
        AlertDialog(
            onDismissRequest = { confirmTarget = null },
            title = { Text(title) },
            text = { Text("Ye wapas nahi aayega.") },
            confirmButton = {
                TextButton(onClick = {
                    when (target) {
                        "chat" -> {
                            ChatStore(ctx).clear()
                            ActivityLog.add(ctx, "Chat history delete ki", "", "system")
                            confirmTarget = null
                            nav.navigate(Routes.CHAT) {
                                popUpTo(Routes.HOME) { inclusive = false }
                                launchSingleTop = true
                            }
                            return@TextButton
                        }
                        "memories" -> MemoryStore(ctx).deleteAll()
                        else -> ActivityLog.clear(ctx)
                    }
                    ActivityLog.add(ctx, "Data delete kiya", target, "system")
                    msg = "Delete ho gaya"
                    confirmTarget = null
                }) {
                    Text("Delete", color = Palette.Error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun AiSettingsScreen(nav: NavHostController) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var model by remember { mutableStateOf(Prefs.model(ctx)) }
    var keyInput by remember { mutableStateOf("") }
    var savedMsg by remember { mutableStateOf<String?>(null) }
    var hasKey by remember { mutableStateOf(Prefs.hasApiKey(ctx)) }
    var testing by remember { mutableStateOf(false) }
    var testMsg by remember { mutableStateOf<String?>(null) }
    var testOk by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        BackHeader(title = "AI connection", onBack = { nav.popBackStack() })
        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text("Gemini API key", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                if (hasKey) "Key saved hai, Android Keystore se encrypted." else "Abhi key set nahi hai. Free key: aistudio.google.com/apikey",
                color = if (hasKey) Palette.Success else Palette.Warning,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                label = { Text("Nayi key (optional)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                colors = pallyFieldColors()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("Model (khaali = default: " + Prefs.DEFAULT_MODEL + ")") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = pallyFieldColors()
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton("Save", onClick = {
                    if (keyInput.isNotBlank()) Prefs.setApiKey(ctx, keyInput.trim())
                    Prefs.setModel(ctx, model)
                    model = Prefs.model(ctx)
                    keyInput = ""
                    hasKey = Prefs.hasApiKey(ctx)
                    savedMsg = "Save ho gaya"
                    testMsg = null
                    ActivityLog.add(ctx, "AI connection save", "Model: " + Prefs.model(ctx), "system")
                })
                GhostButton("Key hatao", enabled = hasKey, onClick = {
                    Prefs.setApiKey(ctx, "")
                    hasKey = Prefs.hasApiKey(ctx)
                    savedMsg = "Key hata di"
                    testMsg = null
                    ActivityLog.add(ctx, "API key hatayi", "", "system")
                })
            }
            if (savedMsg != null) {
                Spacer(Modifier.height(6.dp))
                Text(savedMsg ?: "", color = Palette.Success, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(8.dp))
            GhostButton(
                if (testing) "Test ho raha hai…" else "Connection test karo",
                enabled = !testing && (hasKey || keyInput.isNotBlank()),
                onClick = {
                    val key = if (keyInput.isNotBlank()) keyInput.trim() else Prefs.apiKey(ctx)
                    val m = model.trim().ifBlank { Prefs.DEFAULT_MODEL }
                    if (key.isBlank()) {
                        testOk = false
                        testMsg = "Pehle API key daalo."
                        return@GhostButton
                    }
                    testing = true
                    testMsg = null
                    scope.launch {
                        val res = withContext(Dispatchers.IO) {
                            PallyChatClient(ctx).ask(
                                emptyList(),
                                "Ek chhote vaakya me Hindi me likho: Pally taiyaar hai.",
                                keyOverride = key,
                                modelOverride = m
                            )
                        }
                        testing = false
                        when (res) {
                            is ChatResult.Ok -> {
                                testOk = true
                                testMsg = "Connected! Model: " + res.model + ". Jawab: " + res.text.take(80)
                            }
                            is ChatResult.Err -> {
                                testOk = false
                                testMsg = res.message
                            }
                        }
                    }
                }
            )
            if (testMsg != null) {
                Spacer(Modifier.height(6.dp))
                Text(testMsg ?: "", color = if (testOk) Palette.Success else Palette.Error, style = MaterialTheme.typography.bodySmall)
            }
        }
        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text("Models", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Default: " + Prefs.DEFAULT_MODEL + " (free tier ~500 requests/din). Agar wo busy ho ya band ho jaye to app khud " + PallyChatClient.FALLBACK_CHAIN.drop(1).joinToString(", ") + " par try karti hai. Settings me model ka naam likh kar badal bhi sakte ho.",
                color = Palette.TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text("Note", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Phase 1-2 me key is phone par hi rehti hai (Keystore encrypted; repo me kabhi nahi). Phase 3 me key backend par shift hogi aur app sirf Pally backend se baat karegi. Chat ko phone ke tools ya web search nahi mile hain.",
                color = Palette.TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun AboutScreen(nav: NavHostController) {
    val ctx = LocalContext.current
    val pkg = remember { ctx.packageManager.getPackageInfo(ctx.packageName, 0) }
    val versionCode: Long = if (Build.VERSION.SDK_INT >= 28) {
        pkg.longVersionCode
    } else {
        @Suppress("DEPRECATION")
        val c = pkg.versionCode.toLong()
        c
    }
    val chatCount = remember { ChatStore(ctx).load().size }
    val memCount = remember { MemoryStore(ctx).count() }
    val actCount = remember { ActivityLog.load(ctx).size }
    val hasKey = remember { Prefs.hasApiKey(ctx) }
    val sttOk = remember { SpeechRecognizer.isRecognitionAvailable(ctx) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        BackHeader(title = "About & diagnostics", onBack = { nav.popBackStack() })
        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            AboutRow("App", "Pally (PALLY)")
            AboutRow("Package", ctx.packageName)
            AboutRow("Version", (pkg.versionName ?: "?") + " (" + versionCode + ")")
            AboutRow("Backend", "Not connected, Phase 3")
            AboutRow("Wake word", "Not verified on device, Phase 6")
            AboutRow("Default model", Prefs.DEFAULT_MODEL)
            AboutRow("Chat model", Prefs.model(ctx))
            AboutRow("Speech service", if (sttOk) "Available" else "Not available")
        }
        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text("Diagnostics", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            AboutRow("Chat messages", chatCount.toString())
            AboutRow("Memories", memCount.toString())
            AboutRow("Activity events", actCount.toString())
            AboutRow("API key", if (hasKey) "Set (encrypted)" else "Not set")
        }
        Text(
            "Pally ek AI assistant hai. Ye app sirf apne phone ke liye hai, Play Store par publish nahi hoti.",
            color = Palette.TextMuted,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 8.dp)
        )
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, color = Palette.TextSecondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Text(value, color = Palette.TextPrimary, style = MaterialTheme.typography.bodySmall)
    }
}
