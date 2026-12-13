package com.livetranslate.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class AccentColorOption(
    val label: String,
    val darkPrimary: Color,
    val lightPrimary: Color,
    val bibleHighlightDark: Color,
    val bibleHighlightLight: Color
) {
    TEAL(
        label = "Teal",
        darkPrimary = Color(0xFF2DD4BF),
        lightPrimary = Color(0xFF0F766E),
        bibleHighlightDark = Color(0xFFFBBF24),
        bibleHighlightLight = Color(0xFFB45309)
    ),
    INDIGO(
        label = "Indigo",
        darkPrimary = Color(0xFF818CF8),
        lightPrimary = Color(0xFF4338CA),
        bibleHighlightDark = Color(0xFFFBBF24),
        bibleHighlightLight = Color(0xFFB45309)
    ),
    AMBER(
        label = "Amber",
        darkPrimary = Color(0xFFFBBF24),
        lightPrimary = Color(0xFFB45309),
        bibleHighlightDark = Color(0xFF38BDF8),
        bibleHighlightLight = Color(0xFF0369A1)
    ),
    EMERALD(
        label = "Emerald",
        darkPrimary = Color(0xFF34D399),
        lightPrimary = Color(0xFF047857),
        bibleHighlightDark = Color(0xFFF59E0B),
        bibleHighlightLight = Color(0xFFB45309)
    ),
    ROSE(
        label = "Rose",
        darkPrimary = Color(0xFFFB7185),
        lightPrimary = Color(0xFFBE123C),
        bibleHighlightDark = Color(0xFF38BDF8),
        bibleHighlightLight = Color(0xFF0369A1)
    ),
    CYAN(
        label = "Cyan",
        darkPrimary = Color(0xFF22D3EE),
        lightPrimary = Color(0xFF0E7490),
        bibleHighlightDark = Color(0xFFFBBF24),
        bibleHighlightLight = Color(0xFFB45309)
    )
}

data class LiveTranslateColors(
    val isDark: Boolean,
    val background: Color,
    val surfaceCard: Color,
    val draftCard: Color,
    val surfaceElevated: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val subtleText: Color,
    val accent: Color,
    val onAccent: Color,
    val bibleHighlight: Color,
    val bibleChipBg: Color,
    val clipDanger: Color,
    val divider: Color
)

val LocalLiveColors = staticCompositionLocalOf {
    LiveTranslateColors(
        isDark = true,
        background = Color(0xFF0A0D12),
        surfaceCard = Color(0xFF131923),
        draftCard = Color(0xFF182232),
        surfaceElevated = Color(0xFF1E293B),
        primaryText = Color(0xFFF8FAFC),
        secondaryText = Color(0xFF93A1B8),
        subtleText = Color(0xFF64748B),
        accent = Color(0xFF2DD4BF),
        onAccent = Color(0xFF0A0D12),
        bibleHighlight = Color(0xFFFBBF24),
        bibleChipBg = Color(0xFF2A2112),
        clipDanger = Color(0xFFEF4444),
        divider = Color(0xFF233044)
    )
}

@Composable
fun LiveTranslateTheme(
    themeMode: ThemeMode,
    accentOption: AccentColorOption,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val liveColors = if (useDark) {
        LiveTranslateColors(
            isDark = true,
            background = Color(0xFF0A0D12),
            surfaceCard = Color(0xFF131923),
            draftCard = Color(0xFF182232),
            surfaceElevated = Color(0xFF1E293B),
            primaryText = Color(0xFFF8FAFC),
            secondaryText = Color(0xFF93A1B8),
            subtleText = Color(0xFF64748B),
            accent = accentOption.darkPrimary,
            onAccent = Color(0xFF0A0D12),
            bibleHighlight = accentOption.bibleHighlightDark,
            bibleChipBg = accentOption.bibleHighlightDark.copy(alpha = 0.16f),
            clipDanger = Color(0xFFEF4444),
            divider = Color(0xFF233044)
        )
    } else {
        LiveTranslateColors(
            isDark = false,
            background = Color(0xFFF4F6FA),
            surfaceCard = Color(0xFFFFFFFF),
            draftCard = Color(0xFFEAF2FA),
            surfaceElevated = Color(0xFFE2E8F0),
            primaryText = Color(0xFF0F172A),
            secondaryText = Color(0xFF475569),
            subtleText = Color(0xFF64748B),
            accent = accentOption.lightPrimary,
            onAccent = Color(0xFFFFFFFF),
            bibleHighlight = accentOption.bibleHighlightLight,
            bibleChipBg = accentOption.bibleHighlightLight.copy(alpha = 0.12f),
            clipDanger = Color(0xFFDC2626),
            divider = Color(0xFFCBD5E1)
        )
    }

    val m3Scheme = if (useDark) {
        darkColorScheme(
            primary = liveColors.accent,
            onPrimary = liveColors.onAccent,
            background = liveColors.background,
            surface = liveColors.surfaceCard,
            surfaceVariant = liveColors.surfaceElevated,
            onBackground = liveColors.primaryText,
            onSurface = liveColors.primaryText,
            onSurfaceVariant = liveColors.secondaryText
        )
    } else {
        lightColorScheme(
            primary = liveColors.accent,
            onPrimary = liveColors.onAccent,
            background = liveColors.background,
            surface = liveColors.surfaceCard,
            surfaceVariant = liveColors.surfaceElevated,
            onBackground = liveColors.primaryText,
            onSurface = liveColors.primaryText,
            onSurfaceVariant = liveColors.secondaryText
        )
    }

    CompositionLocalProvider(LocalLiveColors provides liveColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            content = content
        )
    }
}
