package com.alertslider.macro.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val SkyBlueTop = Color(0xFF7CB9FF)
val SkyBlueMid = Color(0xFFD7E8FF)
val CloudWhiteBottom = Color(0xFFF4F7FC)

val AzurePrimary = Color(0xFF2E8BFF)
val AzureLight = Color(0xFF56A5FF)
val ObsidianDark = Color(0xFF0F131A)
val EmeraldReady = Color(0xFF16A34A)
val AmberWarn = Color(0xFFF59E0B)

private val SkyLightColors = lightColorScheme(
    primary = AzurePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5F1FF),
    onPrimaryContainer = Color(0xFF0A3A75),
    secondary = ObsidianDark,
    onSecondary = Color.White,
    background = CloudWhiteBottom,
    onBackground = ObsidianDark,
    surface = Color.White,
    onSurface = ObsidianDark,
    surfaceVariant = Color(0xFFEEF3FA),
    onSurfaceVariant = Color(0xFF64748B),
    outline = Color(0xFFD3DFEE),
    outlineVariant = Color(0xFFE3EBF6),
    error = Color(0xFFDC2626),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

private val SkyTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp,
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
    ),
)

@Composable
fun AlertSliderTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SkyLightColors,
        typography = SkyTypography,
        content = content,
    )
}

@Composable
fun SkyGradientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to SkyBlueTop.copy(alpha = 0.72f),
                        0.32f to SkyBlueMid.copy(alpha = 0.75f),
                        0.68f to CloudWhiteBottom,
                        1.0f to CloudWhiteBottom,
                    ),
                ),
            ),
        content = content,
    )
}
