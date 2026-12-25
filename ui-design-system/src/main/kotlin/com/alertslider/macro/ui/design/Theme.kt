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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** MacroAlerts is dark only, so there is a single palette. */
object MacroColors {
    val canvas = Color(0xFF050505)
    val canvasGlow = Color(0xFF1C1C1C)
    val ringInterior = Color(0xFF1D1D1D)
    val card = Color(0xFF1A1A1A)
    val cardBorder = Color(0xFF262626)
    val divider = Color(0xFF282828)
    val control = Color(0xFF2E2E2E)
    val controlSelected = Color(0xFF4A4A4A)
    val glassEdge = Color(0xFF333333)
    val glassCentre = Color(0xFF484848)

    val textPrimary = Color(0xFFF2F2F2)
    val textSecondary = Color(0xFFA3A3A3)
    val textDim = Color(0xFF7D7D7D)
    val iconIdle = Color(0xFF6E6E6E)
    val iconSelected = Color(0xFFBDBDBD)

    val red = Color(0xFFEF4B3E)
    val green = Color(0xFF3FCF6B)
    val amber = Color(0xFFF2B544)
}

private val MacroTypography = Typography(
    headlineMedium = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Normal),
    headlineSmall = TextStyle(fontSize = 21.sp, lineHeight = 27.sp, fontWeight = FontWeight.Normal),
    titleLarge = TextStyle(fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium),
    titleMedium = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
    titleSmall = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun AlertSliderTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = MacroColors.textPrimary,
            onPrimary = MacroColors.canvas,
            secondary = MacroColors.green,
            background = MacroColors.canvas,
            onBackground = MacroColors.textPrimary,
            surface = MacroColors.card,
            onSurface = MacroColors.textPrimary,
            surfaceVariant = MacroColors.control,
            onSurfaceVariant = MacroColors.textSecondary,
            outline = MacroColors.cardBorder,
            outlineVariant = MacroColors.divider,
            error = MacroColors.red,
        ),
        typography = MacroTypography,
        content = content,
    )
}

/** Near-black backdrop that is slightly lifted in the middle, like a dim stage. */
@Composable
fun MacroBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MacroColors.canvas)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(MacroColors.canvasGlow, MacroColors.canvas),
                        center = Offset(size.width / 2f, size.height * 0.5f),
                        radius = size.height * 0.62f,
                    ),
                )
            },
        content = content,
    )
}
