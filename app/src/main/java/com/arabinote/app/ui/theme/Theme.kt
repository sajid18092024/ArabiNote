package com.arabinote.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val EmeraldPrimary = Color(0xFF0F4C45)
val EmeraldDark = Color(0xFF09342F)
val EmeraldLight = Color(0xFF1D6E64)
val EmeraldContainer = Color(0xFFD7EBE7)
val GoldAccent = Color(0xFFC9973E)
val GoldContainer = Color(0xFFF9EED8)
val ParchmentBg = Color(0xFFFAF6EE)
val CardSurface = Color(0xFFFFFFFF)
val SoftSurface = Color(0xFFF3ECE0)
val InkText = Color(0xFF182422)
val MutedText = Color(0xFF5A6B68)
val DangerRed = Color(0xFFB4322B)

private val ArabiNoteColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldDark,
    secondary = GoldAccent,
    onSecondary = Color.White,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = Color(0xFF4A350E),
    background = ParchmentBg,
    onBackground = InkText,
    surface = CardSurface,
    onSurface = InkText,
    surfaceVariant = SoftSurface,
    onSurfaceVariant = MutedText,
    error = DangerRed
)

private val ArabiNoteTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        color = InkText
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 26.sp,
        color = InkText
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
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
        colorScheme = ArabiNoteColors,
        typography = ArabiNoteTypography,
        content = content
    )
}
