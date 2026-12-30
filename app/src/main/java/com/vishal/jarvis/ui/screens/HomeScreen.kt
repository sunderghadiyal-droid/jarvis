package com.vishal.jarvis.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vishal.jarvis.Prefs
import com.vishal.jarvis.data.ActivityEvent
import com.vishal.jarvis.data.ActivityLog
import com.vishal.jarvis.data.isOnline
import com.vishal.jarvis.ui.components.CommandComposer
import com.vishal.jarvis.ui.components.GlassPanel
import com.vishal.jarvis.ui.components.PrimaryButton
import com.vishal.jarvis.ui.components.timeLabel
import com.vishal.jarvis.ui.nav.Routes
import com.vishal.jarvis.ui.orb.PallyOrb
import com.vishal.jarvis.ui.orb.PallyOrbState
import com.vishal.jarvis.ui.theme.Palette
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
fun HomeScreen(nav: NavHostController, reduceMotion: Boolean) {
    val ctx = LocalContext.current
    var online by remember { mutableStateOf(isOnline(ctx)) }
    var hasKey by remember { mutableStateOf(Prefs.hasApiKey(ctx)) }
    var hint by remember { mutableStateOf<String?>(null) }
    var draft by rememberSaveable { mutableStateOf("") }
    val events = remember { ActivityLog.tail(ctx, 3) }

    val openVoice: () -> Unit = { nav.navigate(Routes.chat(null, true)) }

    LaunchedEffect(Unit) {
        while (true) {
            online = isOnline(ctx)
            hasKey = Prefs.hasApiKey(ctx)
            delay(4000)
        }
    }
    LaunchedEffect(hint) {
        if (hint != null) {
            delay(2600)
            hint = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(greeting(), style = MaterialTheme.typography.headlineLarge, color = Palette.TextPrimary)
                Text(statusLine(online, hasKey), style = MaterialTheme.typography.bodyMedium, color = Palette.TextSecondary)
            }
            IconButton(onClick = { nav.navigate(Routes.SETTINGS) }) {
                Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = Palette.TextSecondary)
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            PallyOrb(
                state = if (online) PallyOrbState.Idle else PallyOrbState.Offline,
                reduceMotion = reduceMotion,
                modifier = Modifier.size(230.dp).clickable { openVoice() }
            )
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                if (online) "Orb par tap karke bolo ya neeche likho." else "Internet nahi hai. Chat offline rahegi.",
                color = Palette.TextMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
        if (!hasKey) {
            Spacer(Modifier.height(10.dp))
            GlassPanel(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
                Text("Ek baar setup baaki", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Gemini API key daalo (aistudio.google.com/apikey se free milti hai). Ek baar daalne ke baad Pally bol kar jawab degi.",
                    color = Palette.TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                PrimaryButton("Gemini key daalo", onClick = { nav.navigate(Routes.SETTINGS_AI) })
            }
        }
        Spacer(Modifier.height(14.dp))
        CommandComposer(
            value = draft,
            onValueChange = { draft = it },
            onSend = {
                val text = draft.trim()
                if (text.isNotEmpty()) {
                    draft = ""
                    nav.navigate(Routes.chat(text))
                }
            },
            onMic = { openVoice() },
            onAttach = { hint = "Attachments Phase 3 me aayenge" }
        )
        if (hint != null) {
            Spacer(Modifier.height(6.dp))
            Text(hint ?: "", color = Palette.Warning, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickAction("Bol kar poocho") { openVoice() }
            QuickAction("My Day") { nav.navigate(Routes.ACTIVITY) }
            QuickAction("Research") { hint = "Deep research Phase 3 (backend + web search) ke saath aayega" }
            QuickAction("Create Reminder") { hint = "Reminder tool Phase 3 (typed tool registry) me aayega" }
            QuickAction("Device Hub") { nav.navigate(Routes.HUB) }
        }
        Spacer(Modifier.height(20.dp))
        Text("Recent activity", style = MaterialTheme.typography.titleMedium, color = Palette.TextPrimary)
        Spacer(Modifier.height(8.dp))
        if (events.isEmpty()) {
            GlassPanel(Modifier.fillMaxWidth()) {
                Text("Abhi koi activity nahi", color = Palette.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Chat ya memory me kuch karne par asli record yahan dikhega.",
                    color = Palette.TextMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            events.forEach { e -> ActivityRow(e) }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun QuickAction(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, Palette.Hairline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Palette.TextPrimary),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun ActivityRow(e: ActivityEvent) {
    val dotColor = when (e.kind) {
        "error" -> Palette.Error
        "chat" -> Palette.Cyan
        "memory" -> Palette.Violet
        "system" -> Palette.Success
        else -> Palette.TextMuted
    }
    GlassPanel(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        padding = PaddingValues(12.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .padding(top = 6.dp)
                    .size(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(dotColor)
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(e.title, color = Palette.TextPrimary, style = MaterialTheme.typography.bodyMedium)
                if (e.detail.isNotBlank()) {
                    Text(e.detail, color = Palette.TextSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(timeLabel(e.ts), color = Palette.TextMuted, style = MaterialTheme.typography.labelSmall)
        }
    }
}

private fun greeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> "Subah bakhair, Vishal"
        in 12..16 -> "Namaste, Vishal"
        in 17..20 -> "Shaam bakhair, Vishal"
        else -> "Shubh ratri, Vishal"
    }
}

private fun statusLine(online: Boolean, hasKey: Boolean): String {
    return when {
        !online -> "Offline, internet nahi hai"
        hasKey -> "Online, AI connected"
        else -> "Online, AI setup baaki hai"
    }
}
