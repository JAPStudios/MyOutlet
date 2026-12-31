package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MyOutletDarkColorScheme = darkColorScheme(
    primary = MoAccent,
    onPrimary = MoOnAccent,
    primaryContainer = MoHeroGlow,
    onPrimaryContainer = MoAccent,
    secondary = MoPanel2,
    onSecondary = MoText,
    secondaryContainer = MoPanel2,
    onSecondaryContainer = MoAccent,
    tertiary = MoWarning,
    onTertiary = MoBg,
    background = MoBg,
    onBackground = MoText,
    surface = MoPanel,
    onSurface = MoText,
    surfaceVariant = MoPanel2,
    onSurfaceVariant = MoMuted,
    outline = MoLine,
    outlineVariant = MoLine,
    error = MoDanger,
    onError = MoBg
)

val MyOutletShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun MyOutletTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MyOutletDarkColorScheme,
        typography = MyOutletTypography,
        shapes = MyOutletShapes,
        content = content
    )
}
