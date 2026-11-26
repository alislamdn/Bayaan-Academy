package com.example.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemePalette(val displayName: String, val badgeLabel: String) {
    EMERALD("Emerald Academy", "Emerald"),
    INDIGO("Royal Indigo", "Indigo"),
    GOLD("Masjid Gold", "Gold"),
    TEAL("Ocean Teal", "Teal");

    companion object {
        fun fromRaw(raw: String?): AppThemePalette =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EMERALD
    }
}

enum class AppDisplayMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    HIGH_CONTRAST("High Contrast");

    companion object {
        fun fromRaw(raw: String?): AppDisplayMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

data class ThemeSettings(
    val palette: AppThemePalette = AppThemePalette.EMERALD,
    val mode: AppDisplayMode = AppDisplayMode.SYSTEM
)

object ThemePreferences {
    private const val PREFS_NAME = "bayaan_theme_prefs"
    private const val KEY_PALETTE = "palette"
    private const val KEY_MODE = "mode"

    private val _settings = MutableStateFlow(ThemeSettings())
    val settings: StateFlow<ThemeSettings> = _settings.asStateFlow()

    fun load(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val palette = AppThemePalette.fromRaw(prefs.getString(KEY_PALETTE, null))
        val mode = AppDisplayMode.fromRaw(prefs.getString(KEY_MODE, null))
        _settings.value = ThemeSettings(palette = palette, mode = mode)
    }

    fun setPalette(context: Context, palette: AppThemePalette) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_PALETTE, palette.name).apply()
        _settings.value = _settings.value.copy(palette = palette)
    }

    fun setMode(context: Context, mode: AppDisplayMode) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_MODE, mode.name).apply()
        _settings.value = _settings.value.copy(mode = mode)
    }
}

private fun buildLightScheme(palette: AppThemePalette): ColorScheme {
    val (p, pCont, onPCont) = when (palette) {
        AppThemePalette.EMERALD -> Triple(EmeraldPrimary, EmeraldContainer, EmeraldDeep)
        AppThemePalette.INDIGO -> Triple(IndigoAccent, IndigoContainer, IndigoDeep)
        AppThemePalette.GOLD -> Triple(MasjidGoldPrimary, MasjidGoldContainer, MasjidGoldDeep)
        AppThemePalette.TEAL -> Triple(OceanTealPrimary, OceanTealContainer, OceanTealDeep)
    }
    return lightColorScheme(
        primary = p,
        onPrimary = PureWhite,
        primaryContainer = pCont,
        onPrimaryContainer = onPCont,
        secondary = Slate700,
        onSecondary = PureWhite,
        secondaryContainer = Slate100,
        onSecondaryContainer = Slate900,
        tertiary = AmberWarning,
        onTertiary = PureWhite,
        tertiaryContainer = AmberContainer,
        onTertiaryContainer = Slate900,
        background = Slate50,
        onBackground = Slate900,
        surface = PureWhite,
        onSurface = Slate900,
        surfaceVariant = Slate100,
        onSurfaceVariant = Slate600,
        outline = Slate300,
        outlineVariant = Slate200,
        error = RoseDanger,
        onError = PureWhite,
        errorContainer = RoseContainer,
        onErrorContainer = Slate900
    )
}

private fun buildDarkScheme(palette: AppThemePalette): ColorScheme {
    val (p, onP, pCont, onPCont) = when (palette) {
        AppThemePalette.EMERALD -> listOf(EmeraldLight, EmeraldDeep, EmeraldDark, EmeraldContainer)
        AppThemePalette.INDIGO -> listOf(IndigoLight, IndigoDeep, IndigoDark, IndigoContainer)
        AppThemePalette.GOLD -> listOf(MasjidGoldLight, MasjidGoldDeep, MasjidGoldDark, MasjidGoldContainer)
        AppThemePalette.TEAL -> listOf(OceanTealLight, OceanTealDeep, OceanTealDark, OceanTealContainer)
    }
    return darkColorScheme(
        primary = p,
        onPrimary = onP,
        primaryContainer = pCont,
        onPrimaryContainer = onPCont,
        secondary = Slate300,
        onSecondary = Slate900,
        secondaryContainer = Slate800,
        onSecondaryContainer = Slate100,
        tertiary = AmberWarning,
        onTertiary = PureWhite,
        tertiaryContainer = Slate800,
        onTertiaryContainer = AmberContainer,
        background = Slate950,
        onBackground = Slate50,
        surface = Slate900,
        onSurface = Slate50,
        surfaceVariant = Slate800,
        onSurfaceVariant = Slate300,
        outline = Slate600,
        outlineVariant = Slate700,
        error = RoseDanger,
        onError = PureWhite,
        errorContainer = Slate800,
        onErrorContainer = RoseContainer
    )
}

private fun buildHighContrastScheme(palette: AppThemePalette): ColorScheme {
    val accent = when (palette) {
        AppThemePalette.EMERALD -> Color(0xFF047857)
        AppThemePalette.INDIGO -> Color(0xFF3730A3)
        AppThemePalette.GOLD -> Color(0xFF92400E)
        AppThemePalette.TEAL -> Color(0xFF0F766E)
    }
    return lightColorScheme(
        primary = accent,
        onPrimary = PureWhite,
        primaryContainer = Color(0xFFE2E8F0),
        onPrimaryContainer = Color(0xFF000000),
        secondary = Color(0xFF0F172A),
        onSecondary = PureWhite,
        secondaryContainer = Color(0xFFE2E8F0),
        onSecondaryContainer = Color(0xFF000000),
        tertiary = Color(0xFFB45309),
        onTertiary = PureWhite,
        tertiaryContainer = AmberContainer,
        onTertiaryContainer = Color(0xFF000000),
        background = PureWhite,
        onBackground = Color(0xFF000000),
        surface = PureWhite,
        onSurface = Color(0xFF000000),
        surfaceVariant = Color(0xFFF1F5F9),
        onSurfaceVariant = Color(0xFF0F172A),
        outline = Color(0xFF0F172A),
        outlineVariant = Color(0xFF334155),
        error = Color(0xFFB91C1C),
        onError = PureWhite,
        errorContainer = RoseContainer,
        onErrorContainer = Color(0xFF000000)
    )
}

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BayaanAcademyTheme(
    palette: AppThemePalette = AppThemePalette.EMERALD,
    displayMode: AppDisplayMode = AppDisplayMode.SYSTEM,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = when (displayMode) {
        AppDisplayMode.HIGH_CONTRAST -> buildHighContrastScheme(palette)
        AppDisplayMode.DARK -> buildDarkScheme(palette)
        AppDisplayMode.LIGHT -> buildLightScheme(palette)
        AppDisplayMode.SYSTEM -> if (darkTheme) buildDarkScheme(palette) else buildLightScheme(palette)
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
