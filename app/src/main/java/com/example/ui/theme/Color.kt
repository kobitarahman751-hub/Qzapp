package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Peach Pink-Orange Aesthetic Theme Tokens
val QzBackground = Color(0xFFFFF4EF)   // Very Light Peach #FFF4EF
val QzWhite = Color(0xFFFFFFFF)
val QzCardBg = Color(0xFFFFFBF9)       // Soft creamy peach-white for elevated cards
val QzSurface = Color(0xFFFFEAE2)      // Soft peach surface tint
val QzWarmTint = Color(0xFFFFE5DA)     // Soft warm peach pill/card container
val QzOrangeSoft = Color(0xFFFFD6C5)   // Soft peach-orange accent tint
val QzOrange = Color(0xFFFF9A8B)       // Main Color: Peach Pink #FF9A8B
val QzPeachOrange = Color(0xFFFFB26B)  // Second Shade: Soft Orange #FFB26B
val QzOrangeDeep = Color(0xFFBC5A4B)   // Deep warm coral for crisp text/badges on peach
val QzBlack = Color(0xFF4A2C2C)        // Text: Soft Brown #4A2C2C
val QzCharcoal = Color(0xFF5D3A3A)
val QzMuted = Color(0xFF87625F)        // Muted warm cocoa brown
val QzOutline = Color(0xFFF3D2C4)      // Soft peach border

val QzGold = Color(0xFFFFB26B)         // Soft Orange #FFB26B
val QzEmerald = Color(0xFFFF9A8B)      // Peach Pink highlight (no green)
val QzEmeraldSoft = Color(0xFFFFE5DC)  // Soft Peach highlight tint (no green)
val QzRed = Color(0xFFD65A5A)          // Warm coral-rose error
val QzRedSoft = Color(0xFFFFDFDD)      // Soft rose error container

val QzPeachGradient = Brush.horizontalGradient(
    colors = listOf(QzOrange, QzPeachOrange)
)

