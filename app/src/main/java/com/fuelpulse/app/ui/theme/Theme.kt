package com.fuelpulse.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.fuelpulse.app.data.AccentColor
import com.fuelpulse.app.data.ThemeMode

val AccentAmber = Color(0xFFF59E0B)
val AccentOrange = Color(0xFFEA580C)
val AccentGreen = Color(0xFF10B981)
val AccentBlue = Color(0xFF3B82F6)
val AccentViolet = Color(0xFF8B5CF6)
val AccentPink = Color(0xFFEC4899)
val AccentRed = Color(0xFFEF4444)
val AccentCyan = Color(0xFF06B6D4)

data class BrandPalette(
    val primary: Color,
    val primaryBright: Color,
    val deep: Color,
    val gradientMid: Color,
    val gradientEnd: Color,
    val isDark: Boolean,
    val isAmoled: Boolean
)

val LocalBrandPalette = staticCompositionLocalOf {
    BrandPalette(
        primary = Color(0xFF0D9488),
        primaryBright = Color(0xFF2DD4BF),
        deep = Color(0xFF064E3B),
        gradientMid = Color(0xFF0D9488),
        gradientEnd = Color(0xFF0284C7),
        isDark = false,
        isAmoled = false
    )
}

private val FuelPulseTypography = Typography(
    displaySmall = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun FuelPulseTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentColor: AccentColor = AccentColor.TEAL,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val useAmoled = themeMode == ThemeMode.AMOLED

    val primaryLight = Color(accentColor.lightPrimary)
    val primaryDark = Color(accentColor.darkPrimary)
    val deepColor = Color(accentColor.deepHex)
    val gradMid = Color(accentColor.gradientMidHex)
    val gradEnd = Color(accentColor.gradientEndHex)
    val containerLight = Color(accentColor.lightContainer)
    val containerDark = Color(accentColor.darkContainer)

    val colors = when {
        useAmoled -> darkColorScheme(
            primary = primaryDark,
            onPrimary = Color(0xFF000000),
            primaryContainer = containerDark,
            onPrimaryContainer = containerLight,
            secondary = gradEnd,
            onSecondary = Color(0xFF000000),
            secondaryContainer = Color(0xFF18181B),
            onSecondaryContainer = Color(0xFFF4F4F5),
            tertiary = Color(0xFFFBBF24),
            background = Color(0xFF000000),
            onBackground = Color(0xFFFAFAFA),
            surface = Color(0xFF0B0B0D),
            onSurface = Color(0xFFFAFAFA),
            surfaceVariant = Color(0xFF18181D),
            onSurfaceVariant = Color(0xFFA1A1AA),
            outline = Color(0xFF27272A),
            outlineVariant = Color(0xFF1E1E24),
            error = Color(0xFFF87171),
            onError = Color(0xFF450A0A)
        )
        useDark -> darkColorScheme(
            primary = primaryDark,
            onPrimary = Color(0xFF042F2E),
            primaryContainer = containerDark,
            onPrimaryContainer = containerLight,
            secondary = gradEnd,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFF1F2A3C),
            onSecondaryContainer = Color(0xFFE2E8F0),
            tertiary = Color(0xFFFBBF24),
            background = Color(0xFF0D1321),
            onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF151E31),
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = Color(0xFF1E293B),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF334155),
            outlineVariant = Color(0xFF243248),
            error = Color(0xFFF87171),
            onError = Color(0xFF450A0A)
        )
        else -> lightColorScheme(
            primary = primaryLight,
            onPrimary = Color.White,
            primaryContainer = containerLight,
            onPrimaryContainer = deepColor,
            secondary = gradEnd,
            onSecondary = Color.White,
            secondaryContainer = containerLight.copy(alpha = 0.65f),
            onSecondaryContainer = Color(0xFF0F172A),
            tertiary = AccentOrange,
            background = Color(0xFFF0F4FA),
            onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFE6ECF7),
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0),
            error = AccentRed,
            onError = Color.White
        )
    }

    val brandPalette = BrandPalette(
        primary = primaryLight,
        primaryBright = primaryDark,
        deep = deepColor,
        gradientMid = gradMid,
        gradientEnd = gradEnd,
        isDark = useDark,
        isAmoled = useAmoled
    )

    CompositionLocalProvider(LocalBrandPalette provides brandPalette) {
        MaterialTheme(
            colorScheme = colors,
            typography = FuelPulseTypography,
            content = content
        )
    }
}
