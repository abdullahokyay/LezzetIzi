package com.example.lezzet_izi.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color


private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFBBF24),
    onPrimary = Color(0xFF2C1A12),
    primaryContainer = Color(0xFF5D3A1A),
    onPrimaryContainer = Color(0xFFFEF3C7),
    secondary = Color(0xFFD97706),
    onSecondary = Color.White,
    background = Color(0xFF160E0A),
    onBackground = Color(0xFFF5ECE3),
    surface = Color(0xFF241610),
    onSurface = Color(0xFFF5ECE3),
    surfaceVariant = Color(0xFF332018),
    onSurfaceVariant = Color(0xFFD7C8BA),
    outline = Color(0xFF4A3328),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF2C1A12),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFEF3C7),
    onPrimaryContainer = Color(0xFF2C1A12),
    secondary = Color(0xFFD97706),
    onSecondary = Color.White,
    background = Color(0xFFF8F4EE),
    onBackground = Color(0xFF2C1A12),
    surface = Color.White,
    onSurface = Color(0xFF2C1A12),
    surfaceVariant = Color(0xFFF3EFEA),
    onSurfaceVariant = Color(0xFF786B63),
    outline = Color(0xFFE7DFD5),
    error = Color(0xFFDC2626),
    onError = Color.White
)

@Composable
fun Lezzet_iziTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}