package com.vishal.jarvis.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vishal.jarvis.ui.components.ChipLabel
import com.vishal.jarvis.ui.components.GlassPanel
import com.vishal.jarvis.ui.components.PrimaryButton
import com.vishal.jarvis.ui.theme.Palette

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(28.dp))
        Text("PALLY", style = MaterialTheme.typography.headlineLarge, color = Palette.Cyan)
        Text(
            "Aapka personal AI assistant, phone ke andar.",
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.TextSecondary
        )
        Spacer(Modifier.height(18.dp))

        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
            Text("PALLY kya hai", style = MaterialTheme.typography.titleMedium, color = Palette.TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                "Voice aur text se baat karo, kaam bolo. Abhi ye app shell hai: navigation, chat, memory center, device hub aur asli activity log. Voice, wake word aur multi-step tasks agle phases me aayenge.",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.TextSecondary
            )
        }

        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
            Text("Privacy pehle", style = MaterialTheme.typography.titleMedium, color = Palette.TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                "Chat, memory aur activity sirf is phone ki private storage me rehte hain. Cloud sync abhi nahi hai. Aap kabhi bhi export ya delete kar sakte ho. Passwords, OTP aur card numbers kabhi store nahi honge.",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.TextSecondary
            )
        }

        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
            Text("Permissions just-in-time", style = MaterialTheme.typography.titleMedium, color = Palette.TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                "Mic aur notification tabhi maange jayenge jab zarurat ho, wajah ke saath. Accessibility (phone control) default OFF hai aur app ise khud kabhi ON nahi karti.",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.TextSecondary
            )
        }

        GlassPanel(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RowBadge("Phase 1", "Chat, memory, activity, device hub")
                RowBadge("Phase 2", "Tap-to-talk voice, barge-in")
                RowBadge("Phase 3", "Pally backend, typed tools, reminders")
                RowBadge("Phase 6", "Hey Pally wake word (device par verify hone tak claim nahi)")
            }
        }

        Spacer(Modifier.height(18.dp))
        PrimaryButton(
            text = "Samajh gaya, shuru karo",
            onClick = onDone,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun RowBadge(tag: String, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ChipLabel(tag)
        Text(text, style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary)
    }
}
