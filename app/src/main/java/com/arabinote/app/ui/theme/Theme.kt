package com.arabinote.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Minimal Dark Navy Blue + Orange palette
val EmeraldPrimary = Color(0xFF0F223D)     // Deep Navy Blue (primary)
val EmeraldDark = Color(0xFF091526)        // Midnight Navy
val EmeraldLight = Color(0xFF1C3A63)       // Slate Navy
val EmeraldContainer = Color(0xFFE7EEF6)   // Soft Navy Mist
val GoldAccent = Color(0xFFF97316)         // Crisp Vibrant Orange (accent)
val GoldContainer = Color(0xFFFFF1E6)      // Soft Orange Tint
val ParchmentBg = Color(0xFFF6F8FB)        // Minimal Cool Off-White
val CardSurface = Color(0xFFFFFFFF)        // Pure White Cards
val SoftSurface = Color(0xFFEDF1F7)
val InkText = Color(0xFF0F172A)            // Deep Slate Ink
val MutedText = Color(0xFF64748B)          // Cool Muted Slate
val DangerRed = Color(0xFFDC2626)

// Semantic aliases for clean readability in new code
val NavyPrimary = EmeraldPrimary
val NavyDark = EmeraldDark
val NavyLight = EmeraldLight
val NavyMist = EmeraldContainer
val OrangeAccent = GoldAccent
val OrangeTint = GoldContainer

private val AppColors = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavyMist,
    onPrimaryContainer = NavyDark,
    secondary = OrangeAccent,
    onSecondary = Color.White,
    secondaryContainer = OrangeTint,
    onSecondaryContainer = Color(0xFF7C2D12),
    background = ParchmentBg,
    onBackground = InkText,
    surface = CardSurface,
    onSurface = InkText,
    surfaceVariant = SoftSurface,
    onSurfaceVariant = MutedText,
    error = DangerRed
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
        lineHeight = 30.sp,
        color = InkText
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 25.sp,
        color = InkText
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 22.sp,
        color = InkText
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 23.sp,
        color = InkText
    ),
    bodyMedium = TextStyle(
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
        color = InkText
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun ArabiNoteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColors,
        typography = AppTypography,
        content = content
    )
}
