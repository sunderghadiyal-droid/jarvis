package com.vishal.jarvis.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vishal.jarvis.ui.theme.Palette

@Composable
fun CommandComposer(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onMic: () -> Unit,
    onAttach: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "PALLY se poochho..."
) {
    val shape = RoundedCornerShape(26.dp)
    val canSend = enabled && value.isNotBlank()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Palette.SurfaceElevated)
            .border(1.dp, Palette.Hairline, shape)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onMic, enabled = enabled) {
            MicGlyph(color = if (enabled) Palette.Cyan else Palette.TextMuted, modifier = Modifier.size(20.dp))
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            enabled = enabled,
            textStyle = TextStyle(color = Palette.TextPrimary, fontSize = 15.sp),
            cursorBrush = SolidColor(Palette.Cyan),
            maxLines = 4,
            decorationBox = { innerTextField ->
                Box(modifier = Modifier) {
                    if (value.isEmpty()) {
                        Text(text = placeholder, color = Palette.TextMuted, fontSize = 15.sp)
                    }
                    innerTextField()
                }
            }
        )
        IconButton(onClick = onAttach, enabled = enabled) {
            Icon(
                Icons.Filled.Add,
                contentDescription = "Attach",
                tint = if (enabled) Palette.TextSecondary else Palette.TextMuted
            )
        }
        IconButton(onClick = onSend, enabled = canSend) {
            Icon(
                Icons.Filled.Send,
                contentDescription = "Bhejo",
                tint = if (canSend) Palette.Cyan else Palette.TextMuted
            )
        }
    }
}
