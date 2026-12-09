package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val QzLightColorScheme = lightColorScheme(
    primary = QzOrange,
    onPrimary = QzWhite,
    primaryContainer = QzWarmTint,
    onPrimaryContainer = QzOrangeDeep,
    secondary = QzPeachOrange,
    onSecondary = QzWhite,
    secondaryContainer = QzOrangeSoft,
    onSecondaryContainer = QzBlack,
    tertiary = QzGold,
    onTertiary = QzBlack,
    background = QzBackground,
    onBackground = QzBlack,
    surface = QzCardBg,
    onSurface = QzBlack,
    surfaceVariant = QzSurface,
    onSurfaceVariant = QzMuted,
    outline = QzOutline,
    outlineVariant = QzOutline,
    error = QzRed,
    onError = QzWhite
)

private val QzShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun QzAppTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = QzLightColorScheme,
        typography = QzTypography,
        shapes = QzShapes,
        content = content
    )
}
