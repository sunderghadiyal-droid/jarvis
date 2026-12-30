package com.vishal.jarvis.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vishal.jarvis.data.ActivityLog
import com.vishal.jarvis.ui.components.ChipLabel
import com.vishal.jarvis.ui.components.GlassPanel
import com.vishal.jarvis.ui.theme.Palette

@Composable
fun ActivityScreen(nav: NavHostController) {
    val ctx = LocalContext.current
    var events by remember { mutableStateOf(ActivityLog.load(ctx)) }
    var confirmClear by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Text("Activity", style = MaterialTheme.typography.titleLarge, color = Palette.TextPrimary)
        Text(
            "PALLY ne is phone par kya kiya, asli local record. Demo data nahi.",
            color = Palette.TextSecondary,
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(10.dp))
        GlassPanel(Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ChipLabel("Phase 3")
                Text("Task planner", style = MaterialTheme.typography.titleMedium, color = Palette.TextPrimary)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Multi-step tasks (plan, approval, result, recovery) backend planner ke saath aayenge. Tab tak yahan har asli system event dikhta hai.",
                color = Palette.TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(10.dp))
        if (events.isEmpty()) {
            GlassPanel(Modifier.fillMaxWidth()) {
                Text("Abhi koi activity nahi", color = Palette.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Chat me sawaal bhejo, memory add karo ya settings badlo, phir yahan record dikhega.",
                    color = Palette.TextMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Ab tak (" + events.size + ")",
                    style = MaterialTheme.typography.titleMedium,
                    color = Palette.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { confirmClear = true }) {
                    Text("Log clear karo", color = Palette.Error)
                }
            }
            events.forEach { e -> ActivityRow(e) }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Activity log clear karein?") },
            text = { Text("Ye local record delete ho jayega.") },
            confirmButton = {
                TextButton(onClick = {
                    ActivityLog.clear(ctx)
                    events = ActivityLog.load(ctx)
                    confirmClear = false
                }) {
                    Text("Clear", color = Palette.Error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
