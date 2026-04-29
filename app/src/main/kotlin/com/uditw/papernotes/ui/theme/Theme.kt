package com.uditw.papernotes.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF0E2A47),
    onPrimary = Color.White,
    secondary = Color(0xFF466489),
    background = Color(0xFFFAFAF7),
    surface = Color(0xFFFAFAF7),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFB7CDEB),
    onPrimary = Color(0xFF0E2A47),
    secondary = Color(0xFF8FA6C2),
    background = Color(0xFF0E1115),
    surface = Color(0xFF161A20),
)

@Composable
fun PaperNotesTheme(useDark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (useDark) Dark else Light,
        content = content
    )
}
