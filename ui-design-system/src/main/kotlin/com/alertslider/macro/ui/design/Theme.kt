package com.alertslider.macro.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class StudioColors(
    val isDark: Boolean,
    val canvas: Color,
    val card: Color,
    val cardElevated: Color,
    val surfaceSubtle: Color,
    val border: Color,
    val divider: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val onePlusRed: Color,
    val onePlusRedBg: Color,
    val studioGreen: Color,
    val studioGreenBg: Color,
    val studioGreenText: Color,
    val amber: Color,
    val amberBg: Color,
    val actionBlue: Color,
    val actionOrange: Color,
    val actionViolet: Color,
    val actionTeal: Color,
    val actionSlate: Color,
    val railBezelOuter: Color,
    val railBezelBorder: Color,
    val railTrack: Color,
    val railThumbTop: Color,
    val railThumbBottom: Color,
    val railThumbBorder: Color,
    val railGroove: Color,
    val spotlightCardStart: Color,
    val spotlightCardEnd: Color,
    val navBg: Color,
    val navActivePill: Color,
    val navBorder: Color,
)

private val LightStudioColors = StudioColors(
    isDark = false,
    canvas = Color(0xFFF5F5F7),
    card = Color(0xFFFFFFFF),
    cardElevated = Color(0xFFFAFAFC),
    surfaceSubtle = Color(0xFFECEEF2),
    border = Color(0xFFE5E5EA),
    divider = Color(0xFFEBEBF0),
    inkPrimary = Color(0xFF111113),
    inkSecondary = Color(0xFF6E6E73),
    inkTertiary = Color(0xFF8E8E93),
    onePlusRed = Color(0xFFEB0028),
    onePlusRedBg = Color(0xFFFEECEE),
    studioGreen = Color(0xFF22C55E),
    studioGreenBg = Color(0xFFECFDF3),
    studioGreenText = Color(0xFF15803D),
    amber = Color(0xFFD97706),
    amberBg = Color(0xFFFEF3C7),
    actionBlue = Color(0xFF2563EB),
    actionOrange = Color(0xFFEA580C),
    actionViolet = Color(0xFF7C3AED),
    actionTeal = Color(0xFF0D9488),
    actionSlate = Color(0xFF64748B),
    railBezelOuter = Color(0xFFE9EAEE),
    railBezelBorder = Color(0xFFD4D6DE),
    railTrack = Color(0xFFDDE0E7),
    railThumbTop = Color(0xFFFFFFFF),
    railThumbBottom = Color(0xFFE4E6EC),
    railThumbBorder = Color(0xFFC7CAD4),
    railGroove = Color(0xFFB4B8C4),
    spotlightCardStart = Color(0xFF141418),
    spotlightCardEnd = Color(0xFF23242D),
    navBg = Color(0xFFFFFFFF),
    navActivePill = Color(0xFFF0F1F5),
    navBorder = Color(0xFFE4E5EC),
)

private val DarkStudioColors = StudioColors(
    isDark = true,
    canvas = Color(0xFF0A0A0C),
    card = Color(0xFF161618),
    cardElevated = Color(0xFF1E1E22),
    surfaceSubtle = Color(0xFF222227),
    border = Color(0xFF27272C),
    divider = Color(0xFF242429),
    inkPrimary = Color(0xFFF5F5F7),
    inkSecondary = Color(0xFFA1A1AA),
    inkTertiary = Color(0xFF71717A),
    onePlusRed = Color(0xFFFF3B4E),
    onePlusRedBg = Color(0xFF2D1217),
    studioGreen = Color(0xFF34C759),
    studioGreenBg = Color(0xFF12281A),
    studioGreenText = Color(0xFF4ADE80),
    amber = Color(0xFFFBBF24),
    amberBg = Color(0xFF29200C),
    actionBlue = Color(0xFF60A5FA),
    actionOrange = Color(0xFFFB923C),
    actionViolet = Color(0xFFA78BFA),
    actionTeal = Color(0xFF2DD4BF),
    actionSlate = Color(0xFF94A3B8),
    railBezelOuter = Color(0xFF18181B),
    railBezelBorder = Color(0xFF2E2E35),
    railTrack = Color(0xFF0E0E11),
    railThumbTop = Color(0xFF3A3A42),
    railThumbBottom = Color(0xFF222228),
    railThumbBorder = Color(0xFF52525B),
    railGroove = Color(0xFF71717A),
    spotlightCardStart = Color(0xFF191A22),
    spotlightCardEnd = Color(0xFF252734),
    navBg = Color(0xFF18181B),
    navActivePill = Color(0xFF28282E),
    navBorder = Color(0xFF2C2C33),
)

val LocalStudioColors = staticCompositionLocalOf { LightStudioColors }

object StudioTheme {
    val colors: StudioColors
        @Composable
        get() = LocalStudioColors.current
}

private val StudioTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.6).sp,
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp,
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
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkStudioColors else LightStudioColors
    val m3Scheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.inkPrimary,
            onPrimary = palette.canvas,
            primaryContainer = palette.surfaceSubtle,
            onPrimaryContainer = palette.inkPrimary,
            secondary = palette.studioGreen,
            onSecondary = Color.White,
            background = palette.canvas,
            onBackground = palette.inkPrimary,
            surface = palette.card,
            onSurface = palette.inkPrimary,
            surfaceVariant = palette.surfaceSubtle,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.border,
            outlineVariant = palette.divider,
            error = palette.onePlusRed,
            errorContainer = palette.onePlusRedBg,
            onErrorContainer = palette.onePlusRed,
        )
    } else {
        lightColorScheme(
            primary = palette.inkPrimary,
            onPrimary = Color.White,
            primaryContainer = palette.surfaceSubtle,
            onPrimaryContainer = palette.inkPrimary,
            secondary = palette.studioGreen,
            onSecondary = Color.White,
            background = palette.canvas,
            onBackground = palette.inkPrimary,
            surface = palette.card,
            onSurface = palette.inkPrimary,
            surfaceVariant = palette.surfaceSubtle,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.border,
            outlineVariant = palette.divider,
            error = palette.onePlusRed,
            errorContainer = palette.onePlusRedBg,
            onErrorContainer = palette.onePlusRed,
        )
    }

    CompositionLocalProvider(LocalStudioColors provides palette) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = StudioTypography,
            content = content,
        )
    }
}

@Composable
fun StudioCanvasBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioTheme.colors.canvas),
        content = content,
    )
}
