package com.alertslider.macro.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val VoidBlack = Color(0xFF0A0A0D)
val ObsidianSurface = Color(0xFF15151B)
val ObsidianElevated = Color(0xFF1D1D25)
val PhantomLavender = Color(0xFFAB9FF2)
val PhantomLavenderBright = Color(0xFFC4BAFA)
val PhantomLavenderDeep = Color(0xFF282246)
val TextPrimaryDark = Color(0xFFF5F5F7)
val TextMutedDark = Color(0xFF8E8E9E)
val BorderHairlineDark = Color(0xFF272733)

val EmeraldReady = Color(0xFF1FC16B)
val AmberWarn = Color(0xFFF59E0B)

private val PhantomDarkColors = darkColorScheme(
    primary = PhantomLavender,
    onPrimary = VoidBlack,
    primaryContainer = PhantomLavenderDeep,
    onPrimaryContainer = PhantomLavenderBright,
    secondary = Color(0xFF2A2A35),
    onSecondary = TextPrimaryDark,
    background = VoidBlack,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextMutedDark,
    outline = Color(0xFF343444),
    outlineVariant = BorderHairlineDark,
    error = Color(0xFFEF4444),
    errorContainer = Color(0xFF331418),
    onErrorContainer = Color(0xFFFCA5A5),
)

private val PhantomTypography = Typography(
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
        colorScheme = PhantomDarkColors,
        typography = PhantomTypography,
        content = content,
    )
}

@Composable
fun PhantomDarkBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF161326),
                        0.28f to VoidBlack,
                        1.0f to VoidBlack,
                    ),
                ),
            ),
        content = content,
    )
}
