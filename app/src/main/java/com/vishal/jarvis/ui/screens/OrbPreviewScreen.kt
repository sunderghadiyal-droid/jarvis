package com.vishal.jarvis.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vishal.jarvis.ui.components.BackHeader
import com.vishal.jarvis.ui.orb.PallyOrb
import com.vishal.jarvis.ui.orb.PallyOrbState
import com.vishal.jarvis.ui.theme.Palette

@Composable
fun OrbPreviewScreen(nav: NavHostController, reduceMotion: Boolean) {
    var selected by remember { mutableStateOf(PallyOrbState.Idle) }
    var amp by remember { mutableStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        BackHeader(title = "Orb preview (demo)", onBack = { nav.popBackStack() })
        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            PallyOrb(
                state = selected,
                amplitude = amp,
                reduceMotion = reduceMotion,
                modifier = Modifier.size(210.dp),
                onErrorTimeout = {
                    if (selected == PallyOrbState.Error) selected = PallyOrbState.Idle
                }
            )
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(selected.label, color = Palette.TextSecondary, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Amplitude (demo)",
                color = Palette.TextSecondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.width(110.dp)
            )
            Slider(
                value = amp,
                onValueChange = { amp = it },
                valueRange = 0f..1f,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        val states = PallyOrbState.values().toList()
        states.chunked(2).forEach { rowStates ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowStates.forEach { st ->
                    val isSel = selected == st
                    OutlinedButton(
                        onClick = { selected = st },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (isSel) Palette.Cyan else Palette.Hairline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (isSel) Palette.Cyan else Palette.TextSecondary),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text(st.label, style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (rowStates.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Demo preview. Asli app me orb sirf real state se badalta hai (idle, offline, thinking, error).",
            color = Palette.TextMuted,
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(20.dp))
    }
}
