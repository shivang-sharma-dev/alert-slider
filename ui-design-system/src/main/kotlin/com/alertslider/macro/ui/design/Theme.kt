package com.alertslider.macro.ui.design

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val OnePlusCrimson = Color(0xFFEB0028)
val OnePlusCrimsonBright = Color(0xFFFF2E4C)
val EmeraldReady = Color(0xFF22C55E)
val AmberWarn = Color(0xFFF59E0B)

private val OxygenDarkColors = darkColorScheme(
    primary = OnePlusCrimsonBright,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF3A0A14),
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    background = Color(0xFF0A0B0E),
    onBackground = Color(0xFFF3F4F6),
    surface = Color(0xFF12141A),
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = Color(0xFF1A1D26),
    onSurfaceVariant = Color(0xFF9CA3AF),
    outline = Color(0xFF2D3342),
    outlineVariant = Color(0xFF222632),
    error = Color(0xFFEF4444),
    errorContainer = Color(0xFF3B1217),
    onErrorContainer = Color(0xFFFECACA),
)

private val OxygenLightColors = lightColorScheme(
    primary = OnePlusCrimson,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5E9),
    onPrimaryContainer = Color(0xFF52000E),
    secondary = Color(0xFF475569),
    onSecondary = Color.White,
    background = Color(0xFFF5F6F8),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFECEEF2),
    onSurfaceVariant = Color(0xFF64748B),
    outline = Color(0xFFD5DAE3),
    outlineVariant = Color(0xFFE3E7EE),
    error = Color(0xFFDC2626),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

private val OxygenTypography = Typography(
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
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> OxygenDarkColors
        else -> OxygenLightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = OxygenTypography,
        content = content,
    )
}
