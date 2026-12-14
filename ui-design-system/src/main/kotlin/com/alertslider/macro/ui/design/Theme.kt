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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val OledBlack = Color(0xFF000000)
val IosSurface = Color(0xFF1C1C1E)
val IosElevated = Color(0xFF2C2C2E)
val IosDivider = Color(0xFF38383A)
val IosLabelPrimary = Color(0xFFFFFFFF)
val IosLabelSecondary = Color(0xFF8E8E93)
val IosLabelTertiary = Color(0xFF636366)

val IosGreen = Color(0xFF30D158)
val IosAmber = Color(0xFFFF9F0A)
val IosRed = Color(0xFFFF453A)

private val IosDarkColors = darkColorScheme(
    primary = IosLabelPrimary,
    onPrimary = OledBlack,
    primaryContainer = IosElevated,
    onPrimaryContainer = IosLabelPrimary,
    secondary = IosElevated,
    onSecondary = IosLabelPrimary,
    background = OledBlack,
    onBackground = IosLabelPrimary,
    surface = IosSurface,
    onSurface = IosLabelPrimary,
    surfaceVariant = IosElevated,
    onSurfaceVariant = IosLabelSecondary,
    outline = IosDivider,
    outlineVariant = Color(0xFF2C2C2E),
    error = IosRed,
    errorContainer = Color(0xFF2C1214),
    onErrorContainer = IosRed,
)

private val IosTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp,
    ),
    titleMedium = TextStyle(
        fontSize = 17.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
    ),
    titleSmall = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp,
    ),
    bodyMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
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
        letterSpacing = 0.2.sp,
    ),
)

@Composable
fun AlertSliderTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = IosDarkColors,
        typography = IosTypography,
        content = content,
    )
}

@Composable
fun OledDarkBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack),
        content = content,
    )
}
