package com.vishal.jarvis.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.vishal.jarvis.data.isOnline
import com.vishal.jarvis.ui.chat.ChatViewModel
import com.vishal.jarvis.ui.chat.UiMessage
import com.vishal.jarvis.ui.components.ChipLabel
import com.vishal.jarvis.ui.components.CommandComposer
import com.vishal.jarvis.ui.components.GlassPanel
import com.vishal.jarvis.ui.components.PrimaryButton
import com.vishal.jarvis.ui.components.timeLabel
import com.vishal.jarvis.ui.nav.Routes
import com.vishal.jarvis.ui.orb.PallyOrb
import com.vishal.jarvis.ui.orb.PallyOrbState
import com.vishal.jarvis.ui.theme.Palette
import kotlinx.coroutines.delay

@Composable
fun ChatScreen(nav: NavHostController, initialQuery: String?, reduceMotion: Boolean) {
    val ctx = LocalContext.current
    val vm: ChatViewModel = viewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    var online by remember { mutableStateOf(isOnline(ctx)) }
    var draft by rememberSaveable { mutableStateOf("") }
    var hint by remember { mutableStateOf<String?>(null) }
    var consumed by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        vm.refreshKey()
        while (true) {
            online = isOnline(ctx)
            delay(4000)
        }
    }
    LaunchedEffect(initialQuery, state.hasKey, online) {
        if (!consumed && !initialQuery.isNullOrBlank()) {
            consumed = true
            vm.send(initialQuery)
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

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Chat", style = MaterialTheme.typography.titleLarge, color = Palette.TextPrimary)
                Text(
                    if (online) (if (state.hasKey) "PALLY taiyar hai" else "AI setup baaki hai") else "Offline",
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
                    "Gemini API key Settings me AI connection me daalo. Tab tak chat jawab nahi de payegi.",
                    color = Palette.TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                PrimaryButton("AI connection kholo", onClick = { nav.navigate(Routes.SETTINGS_AI) })
            }
        }
        if (!online) {
            Spacer(Modifier.height(6.dp))
            ChipLabel("Offline, jawab internet aane par aayega", color = Palette.Warning)
        }

        if (state.messages.isEmpty() && !state.loading) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PallyOrb(
                        state = if (online) PallyOrbState.Idle else PallyOrbState.Offline,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.size(110.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("PALLY se kuch bhi poochho", style = MaterialTheme.typography.titleMedium, color = Palette.TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Voice (tap-to-talk) Phase 2 me aayega. Abhi likh kar bolo.",
                        color = Palette.TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                items(state.messages, key = { it.id }) { m ->
                    MessageBubble(m, onRetry = { vm.retry() })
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
            onMic = { hint = "Voice (tap-to-talk) Phase 2 me aayega" },
            onAttach = { hint = "Attachments Phase 3 me aayenge" },
            enabled = !state.loading
        )
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun MessageBubble(m: UiMessage, onRetry: () -> Unit) {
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
            }
            Text(timeLabel(m.ts), color = Palette.TextMuted, style = MaterialTheme.typography.labelSmall)
        }
    }
}
