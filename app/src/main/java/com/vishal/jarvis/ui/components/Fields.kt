package com.vishal.jarvis.ui.components

import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.vishal.jarvis.ui.theme.Palette

@Composable
fun pallyFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Palette.Cyan,
    unfocusedBorderColor = Palette.Hairline,
    focusedTextColor = Palette.TextPrimary,
    unfocusedTextColor = Palette.TextPrimary,
    cursorColor = Palette.Cyan,
    focusedLabelColor = Palette.Cyan,
    unfocusedLabelColor = Palette.TextSecondary,
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent
)
