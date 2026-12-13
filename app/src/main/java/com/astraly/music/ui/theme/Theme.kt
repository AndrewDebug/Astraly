package com.astraly.music.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ink = Color(0xFFF1E8FF)
private val night = Color(0xFF100D16)

@Composable
fun SpaceTheme(amoled: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = if (amoled) Color.Black else night,
            onBackground = ink, surface = Color(0xFF1D1726), onSurface = ink,
            surfaceContainer = Color(0xFF251D30), surfaceContainerHigh = Color(0xFF30223F),
            primary = Color(0xFFC5A3FF), secondary = Color(0xFFA78BFA),
            primaryContainer = Color(0xFF473158), onPrimaryContainer = ink,
            secondaryContainer = Color(0xFF473158), onSecondaryContainer = ink,
            onPrimary = night, onSurfaceVariant = Color(0xFFBCAACF), outline = Color(0xFF564366)
        ),
        shapes = Shapes(small = RoundedCornerShape(16.dp), medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(28.dp)),
        content = content
    )
}
