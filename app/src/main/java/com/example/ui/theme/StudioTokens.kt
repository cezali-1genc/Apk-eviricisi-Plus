package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

object StudioSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
}

object StudioRadius {
    val pill = 50.dp
    val chip = 10.dp
    val card = 18.dp
    val hero = 22.dp
    val badge = 12.dp
}

@Composable
fun isStudioDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun studioCodeBackground(): Color = if (isStudioDarkTheme()) {
    Color(0xFF070C18)
} else {
    Color(0xFFF1F5F9)
}

@Composable
fun studioCodeBorderColor(): Color = if (isStudioDarkTheme()) {
    Color(0xFF1F2D4A)
} else {
    Color(0xFFCBD5E1)
}

@Composable
fun studioHeroGradient(accent: Color = MaterialTheme.colorScheme.primary): Brush {
    val dark = isStudioDarkTheme()
    return if (dark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF0E1830),
                Color(0xFF0B1222),
                accent.copy(alpha = 0.14f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.surface,
                accent.copy(alpha = 0.08f)
            )
        )
    }
}
