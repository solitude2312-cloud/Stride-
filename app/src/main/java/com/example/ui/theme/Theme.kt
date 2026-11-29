package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class StrideExtendedColors(
    val background: Color,
    val surface: Color,
    val card: Color,
    val border: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val hpGreen: Color,
    val hpAmber: Color,
    val hpRed: Color,
    val shieldStart: Color,
    val shieldEnd: Color,
    val academics: Color,
    val sports: Color,
    val health: Color,
    val isYearlyPrestige: Boolean
)

private val DefaultStrideColors = StrideExtendedColors(
    background = ObsidianBg,
    surface = GraphiteSurface,
    card = ElevatedCard,
    border = BorderHairline,
    primaryAccent = BlazeOrange,
    secondaryAccent = TelemetryCyan,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textTertiary = TextTertiary,
    hpGreen = HpGreen,
    hpAmber = HpAmber,
    hpRed = HpRed,
    shieldStart = ShieldStart,
    shieldEnd = ShieldEnd,
    academics = CategoryAcademics,
    sports = CategorySports,
    health = CategoryHealth,
    isYearlyPrestige = false
)

private val YearlyPrestigeStrideColors = StrideExtendedColors(
    background = PrestigeBg,
    surface = PrestigeSurface,
    card = PrestigeCard,
    border = PrestigeBorder,
    primaryAccent = SolarGold,
    secondaryAccent = PlatinumAccent,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textTertiary = TextTertiary,
    hpGreen = HpGreen,
    hpAmber = HpAmber,
    hpRed = HpRed,
    shieldStart = ShieldGoldStart,
    shieldEnd = ShieldGoldEnd,
    academics = CategoryAcademics,
    sports = SolarGold,
    health = HpGreen,
    isYearlyPrestige = true
)

val LocalStrideColors = staticCompositionLocalOf { DefaultStrideColors }

private val DefaultDarkColorScheme = darkColorScheme(
    primary = BlazeOrange,
    onPrimary = Color.White,
    primaryContainer = BlazeOrangeMuted,
    onPrimaryContainer = TextPrimary,
    secondary = TelemetryCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = TelemetryCyanMuted,
    onSecondaryContainer = TextPrimary,
    tertiary = HpGreen,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = GraphiteSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedCard,
    onSurfaceVariant = TextSecondary,
    outline = BorderHairline,
    error = HpRed,
    onError = Color.White
)

private val YearlyPrestigeDarkColorScheme = darkColorScheme(
    primary = SolarGold,
    onPrimary = PrestigeBg,
    primaryContainer = Color(0xFF332908),
    onPrimaryContainer = SolarGold,
    secondary = PlatinumAccent,
    onSecondary = PrestigeBg,
    secondaryContainer = Color(0xFF23252C),
    onSecondaryContainer = TextPrimary,
    tertiary = HpGreen,
    background = PrestigeBg,
    onBackground = TextPrimary,
    surface = PrestigeSurface,
    onSurface = TextPrimary,
    surfaceVariant = PrestigeCard,
    onSurfaceVariant = TextSecondary,
    outline = PrestigeBorder,
    error = HpRed,
    onError = Color.White
)

object StrideTheme {
    val colors: StrideExtendedColors
        @Composable get() = LocalStrideColors.current
}

@Composable
fun StrideTheme(
    yearlyPrestigeTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val extended = if (yearlyPrestigeTheme) YearlyPrestigeStrideColors else DefaultStrideColors
    val colorScheme = if (yearlyPrestigeTheme) YearlyPrestigeDarkColorScheme else DefaultDarkColorScheme

    CompositionLocalProvider(LocalStrideColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
