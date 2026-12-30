package com.vishal.jarvis.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.vishal.jarvis.data.isOnline
import com.vishal.jarvis.ui.chat.ChatViewModel
import com.vishal.jarvis.ui.chat.UiMessage
import com.vishal.jarvis.ui.components.ChipLabel
import com.vishal.jarvis.ui.components.CommandComposer
import com.vishal.jarvis.ui.components.GhostButton
import com.vishal.jarvis.ui.components.GlassPanel
import com.vishal.jarvis.ui.components.PrimaryButton
import com.vishal.jarvis.ui.components.timeLabel
import com.vishal.jarvis.ui.nav.Routes
import com.vishal.jarvis.ui.orb.PallyOrb
import com.vishal.jarvis.ui.orb.PallyOrbState
import com.vishal.jarvis.ui.theme.Palette
import kotlinx.coroutines.delay

@Composable
fun ChatScreen(
    nav: NavHostController,
    initialQuery: String?,
    initialVoice: Boolean,
    reduceMotion: Boolean
) {
    val ctx = LocalContext.current
    val vm: ChatViewModel = viewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    var online by remember { mutableStateOf(isOnline(ctx)) }
    var draft by rememberSaveable { mutableStateOf("") }
    var hint by remember { mutableStateOf<String?>(null) }
    var consumed by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.onMicTap() else vm.micDenied()
    }
    val askForVoice: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) vm.onMicTap() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    LaunchedEffect(Unit) {
        vm.refreshKey()
        while (true) {
            online = isOnline(ctx)
            delay(4000)
        }
    }
    LaunchedEffect(initialQuery) {
        if (!consumed && !initialQuery.isNullOrBlank()) {
            consumed = true
            vm.send(initialQuery)
        }
    }
    LaunchedEffect(initialVoice, state.hasKey) {
        if (!consumed && initialVoice) {
            consumed = true
            val granted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (granted && state.hasKey && online) vm.onMicTap()
        }
    }
    LaunchedEffect(hint) {
        if (hint != null) {
            delay(2500)
            hint = null
        }
    }
    LaunchedEffect(state.messages.size, state.loading) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size - 1)
        }
    }

    val orbState = if (!online) PallyOrbState.Offline else state.orb

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Chat", style = MaterialTheme.typography.titleLarge, color = Palette.TextPrimary)
                Text(
                    when {
                        !state.sttAvailable -> "Likho — phone me speech service nahi mili"
                        !online -> "Offline"
                        !state.hasKey -> "AI setup baaki hai"
                        else -> "Taiyaar — orb ya mic par tap karke bolo"
                    },
                    color = if (online) Palette.TextSecondary else Palette.Warning,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            IconButton(onClick = { vm.newChat() }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Nayi chat", tint = Palette.TextSecondary)
            }
        }

        if (!state.hasKey) {
            Spacer(Modifier.height(6.dp))
            GlassPanel(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
                Text("AI connection setup chahiye", color = Palette.TextPrimary, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Gemini API key Settings → AI connection me daalo (ek baar). Tab tak sirf likh kar bhej sakte ho.",
                    color = Palette.TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                PrimaryButton("AI connection kholo", onClick = { nav.navigate(Routes.SETTINGS_AI) })
            }
        }
        if (!online) {
            Spacer(Modifier.height(4.dp))
            ChipLabel("Offline, jawab internet aane par aayega", color = Palette.Warning)
        }

        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PallyOrb(
                    state = orbState,
                    amplitude = state.amplitude,
                    reduceMotion = reduceMotion,
                    modifier = Modifier.size(104.dp).clickable { askForVoice() },
                    onErrorTimeout = { vm.onOrbErrorTimeout() }
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    when {
                        !online -> "Internet nahi hai"
                        state.orb == PallyOrbState.Listening -> "Sun raha hoon… bolo, khatam karne ke liye tap karo"
                        state.orb == PallyOrbState.Transcribing -> "Samajh raha hoon…"
                        state.loading -> "Soch raha hoon…"
                        state.orb == PallyOrbState.Speaking -> "Bol raha hoon… rokne ke liye tap karo"
                        state.orb == PallyOrbState.Error -> "Kuch galat hua — neeche wala message padho"
                        !state.sttAvailable -> "Speech service nahi mili — likh kar bolo"
                        else -> "Orb ya mic par tap karke bolo"
                    },
                    color = Palette.TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
                if (state.partial.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "\"" + state.partial + "\"",
                        color = Palette.Cyan,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }
                if (state.orb == PallyOrbState.Speaking) {
                    Spacer(Modifier.height(4.dp))
                    GhostButton("Awaaz band karo", onClick = { vm.cancelSpeaking() })
                } else if (state.orb == PallyOrbState.Listening) {
                    Spacer(Modifier.height(4.dp))
                    GhostButton("Bhej do", onClick = { vm.onMicTap() })
                }
            }
        }

        val banner = state.banner
        if (banner != null) {
            Spacer(Modifier.height(6.dp))
            GlassPanel(Modifier.fillMaxWidth(), padding = PaddingValues(12.dp)) {
                Text(banner, color = Palette.Warning, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(2.dp))
                TextButton(
                    onClick = { vm.clearBanner() },
                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp)
                ) {
                    Text("Theek hai", color = Palette.Cyan)
                }
            }
        }

        if (state.messages.isEmpty() && !state.loading) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "PALLY se kuch bhi poochho — bol kar ya likh kar.",
                    color = Palette.TextMuted,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                items(state.messages, key = { it.id }) { m ->
                    MessageBubble(m, onRetry = { vm.retry() }, onSpeak = { vm.speakAgain(m.text) })
                }
                if (state.loading) {
                    item(key = "loading") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PallyOrb(
                                state = PallyOrbState.Thinking,
                                reduceMotion = reduceMotion,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Soch raha hoon...", color = Palette.TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        if (hint != null) {
            Text(hint ?: "", color = Palette.Warning, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(4.dp))
        }
        CommandComposer(
            value = draft,
            onValueChange = { draft = it },
            onSend = {
                val text = draft.trim()
                if (text.isNotEmpty()) {
                    draft = ""
                    vm.send(text)
                }
            },
            onMic = { askForVoice() },
            onAttach = { hint = "Attachments Phase 3 me aayenge" },
            enabled = !state.loading
        )
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun MessageBubble(m: UiMessage, onRetry: () -> Unit, onSpeak: () -> Unit) {
    val isUser = m.role == "user"
    val shape = RoundedCornerShape(18.dp)
    val bg = when {
        isUser -> Palette.Cyan.copy(alpha = 0.16f)
        m.isError -> Palette.Error.copy(alpha = 0.14f)
        else -> Palette.SurfaceElevated
    }
    val border = when {
        isUser -> Palette.Cyan.copy(alpha = 0.35f)
        m.isError -> Palette.Error.copy(alpha = 0.40f)
        else -> Palette.Hairline
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clip(shape)
                .background(bg)
                .border(1.dp, border, shape)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = m.text,
                color = if (m.isError) Palette.Error else Palette.TextPrimary,
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.height(4.dp))
            if (m.isError) {
                TextButton(
                    onClick = onRetry,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Text("Phir try karo", color = Palette.Cyan)
                }
            } else if (!isUser) {
                TextButton(
                    onClick = onSpeak,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Text("Awaaz me suno", color = Palette.Cyan, style = MaterialTheme.typography.labelMedium)
                }
            }
            Text(timeLabel(m.ts), color = Palette.TextMuted, style = MaterialTheme.typography.labelSmall)
        }
    }
}
