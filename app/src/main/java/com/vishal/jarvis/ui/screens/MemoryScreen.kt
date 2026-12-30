package com.vishal.jarvis.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vishal.jarvis.data.ActivityLog
import com.vishal.jarvis.data.MemoryItem
import com.vishal.jarvis.data.MemoryKinds
import com.vishal.jarvis.data.MemoryStore
import com.vishal.jarvis.ui.components.ChipLabel
import com.vishal.jarvis.ui.components.GhostButton
import com.vishal.jarvis.ui.components.GlassPanel
import com.vishal.jarvis.ui.components.pallyFieldColors
import com.vishal.jarvis.ui.components.timeLabel
import com.vishal.jarvis.ui.theme.Palette

@Composable
fun MemoryScreen(nav: NavHostController) {
    val ctx = LocalContext.current
    val store = remember { MemoryStore(ctx) }
    var items by remember { mutableStateOf(store.load()) }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<MemoryItem?>(null) }
    var confirmDeleteAll by remember { mutableStateOf(false) }

    fun reload() {
        items = store.load()
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Memory center", style = MaterialTheme.typography.titleLarge, color = Palette.TextPrimary)
                Text(
                    "Sirf is phone par. Aap dekho, badlo ya delete karo.",
                    color = Palette.TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            GhostButton("Add", onClick = { showAdd = true })
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ChipLabel("Saved fact")
            ChipLabel("Inferred", Palette.Violet)
            ChipLabel("Temporary", Palette.Warning)
        }
        if (items.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Memory khaali hai", style = MaterialTheme.typography.titleMedium, color = Palette.TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Saved fact, inferred preference ya temporary context add karo. PALLY inhe alag-alag dikhati hai taaki aapko pata rahe kya aapne bataya aur kya PALLY ne samjha.",
                        color = Palette.TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(items, key = { it.id }) { item ->
                    MemoryCard(
                        item = item,
                        onToggle = { v ->
                            store.toggle(item.id, v)
                            reload()
                            ActivityLog.add(ctx, if (v) "Memory on ki" else "Memory off ki", item.text.take(60), "memory")
                        },
                        onEdit = { editing = item },
                        onDelete = {
                            store.delete(item.id)
                            reload()
                            ActivityLog.add(ctx, "Memory delete ki", item.text.take(60), "memory")
                        }
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { confirmDeleteAll = true }) {
                    Text("Sab delete karo", color = Palette.Error)
                }
            }
        }
    }

    if (showAdd) {
        MemoryDialog(
            initial = null,
            onDismiss = { showAdd = false },
            onSave = { text, kind, source ->
                store.add(text, kind, source)
                reload()
                ActivityLog.add(ctx, "Memory add ki", text.take(60), "memory")
                showAdd = false
            }
        )
    }
    val editItem = editing
    if (editItem != null) {
        MemoryDialog(
            initial = editItem,
            onDismiss = { editing = null },
            onSave = { text, kind, source ->
                store.update(editItem.copy(text = text.trim(), kind = kind, source = source.trim()))
                reload()
                ActivityLog.add(ctx, "Memory edit ki", text.take(60), "memory")
                editing = null
            }
        )
    }
    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            title = { Text("Saari memories delete karein?") },
            text = { Text("Ye wapas nahi aayengi.") },
            confirmButton = {
                TextButton(onClick = {
                    store.deleteAll()
                    reload()
                    ActivityLog.add(ctx, "Saari memories delete", "", "memory")
                    confirmDeleteAll = false
                }) {
                    Text("Delete", color = Palette.Error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAll = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MemoryCard(item: MemoryItem, onToggle: (Boolean) -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val kindColor = when (item.kind) {
        MemoryKinds.INFERRED -> Palette.Violet
        MemoryKinds.TEMPORARY -> Palette.Warning
        else -> Palette.Cyan
    }
    GlassPanel(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ChipLabel(MemoryKinds.label(item.kind), color = kindColor)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        timeLabel(item.createdAt) + if (item.source.isNotBlank()) "  " + item.source else "",
                        color = Palette.TextMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    item.text,
                    color = if (item.enabled) Palette.TextPrimary else Palette.TextMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
                Row {
                    TextButton(onClick = onEdit, contentPadding = PaddingValues(horizontal = 4.dp)) {
                        Text("Edit", color = Palette.Cyan)
                    }
                    TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 4.dp)) {
                        Text("Delete", color = Palette.Error)
                    }
                }
            }
            Switch(
                checked = item.enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Palette.Bg0,
                    checkedTrackColor = Palette.Cyan,
                    uncheckedThumbColor = Palette.TextMuted,
                    uncheckedTrackColor = Palette.SurfaceGlass
                )
            )
        }
    }
}

@Composable
private fun MemoryDialog(
    initial: MemoryItem?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var text by remember { mutableStateOf(initial?.text ?: "") }
    var source by remember { mutableStateOf(initial?.source ?: "") }
    var kind by remember { mutableStateOf(initial?.kind ?: MemoryKinds.FACT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nayi memory" else "Memory edit karo") },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Kya yaad rakhna hai?") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = pallyFieldColors()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = source,
                    onValueChange = { source = it },
                    label = { Text("Source (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = pallyFieldColors()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    KindChip("Fact", kind == MemoryKinds.FACT) { kind = MemoryKinds.FACT }
                    KindChip("Inferred", kind == MemoryKinds.INFERRED) { kind = MemoryKinds.INFERRED }
                    KindChip("Temp", kind == MemoryKinds.TEMPORARY) { kind = MemoryKinds.TEMPORARY }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (text.isNotBlank()) onSave(text, kind, source) }) {
                Text("Save", color = Palette.Cyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun KindChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) Palette.Cyan.copy(alpha = 0.22f) else Palette.SurfaceGlass)
            .border(1.dp, if (selected) Palette.Cyan else Palette.Hairline, shape)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            label,
            color = if (selected) Palette.Cyan else Palette.TextSecondary,
            style = MaterialTheme.typography.labelSmall
        )
    }
}
