package com.saathi.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object Brand {
    val Cyan = Color(0xFF00BAF2)
    val Navy = Color(0xFF012B72)
    val Bg = Color(0xFFF4F7FB)
    val Line = Color(0xFFDDE5F0)
    val Ok = Color(0xFF2E9E5B)
    val OkBg = Color(0xFFF1FAF5)
    val Warn = Color(0xFFD9534F)
    val WarnBg = Color(0xFFFFF6F5)
    val Amber = Color(0xFFE59E0B)
    val AmberBg = Color(0xFFFFF8E6)
    val Info = Color(0xFF00BAF2)
    val InfoBg = Color(0xFFF0FAFE)
    val Muted = Color(0xFF5B6B85)
}

@Composable
fun SaathiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Brand.Navy,
            onPrimary = Color.White,
            secondary = Brand.Cyan,
            background = Brand.Bg,
            surface = Color.White,
            onSurface = Color(0xFF14213D)
        ),
        content = content
    )
}
