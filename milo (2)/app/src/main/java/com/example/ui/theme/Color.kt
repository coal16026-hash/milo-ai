package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class AppTheme(val themeName: String) {
    MIDNIGHT("Midnight"),
    DAYLIGHT("Daylight"),
    NORD("Nord"),
    DRACULA("Dracula"),
    SOLARIZED_DARK("Solarized Dark"),
    OCEAN("Ocean"),
    FOREST("Forest"),
    SUNSET("Sunset"),
    HIGH_CONTRAST("High Contrast")
}

data class MiloColors(
    val bgStart: Color,
    val bgEnd: Color,
    val surface: Color,
    val outline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val success: Color,
    val error: Color,
    val isDark: Boolean
)

val MidnightPalette = MiloColors(
    bgStart = Color(0xFF141414),
    bgEnd = Color(0xFF0A0A0A),
    surface = Color(0xFF1B1B1B),
    outline = Color(0x14FFFFFF), // ~8% white
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF9A9A9A),
    accent = Color(0xFFC2660B),
    onAccent = Color(0xFFFFFFFF),
    success = Color(0xFF4CAF50),
    error = Color(0xFFE53935),
    isDark = true
)

val DaylightPalette = MiloColors(
    bgStart = Color(0xFFFFFFFF),
    bgEnd = Color(0xFFF2F2F4),
    surface = Color(0xFFF4F4F5),
    outline = Color(0x14000000), // ~8% black
    textPrimary = Color(0xFF18181B),
    textSecondary = Color(0xFF71717A),
    accent = Color(0xFFD96502),
    onAccent = Color(0xFFFFFFFF),
    success = Color(0xFF2E7D32),
    error = Color(0xFFC62828),
    isDark = false
)

val NordPalette = MiloColors(
    bgStart = Color(0xFF333B48),
    bgEnd = Color(0xFF2A303C),
    surface = Color(0xFF3B4252),
    outline = Color(0x14FFFFFF),
    textPrimary = Color(0xFFECEFF4),
    textSecondary = Color(0xFFD8DEE9),
    accent = Color(0xFF88C0D0),
    onAccent = Color(0xFF2E3440),
    success = Color(0xFFA3BE8C),
    error = Color(0xFFBF616A),
    isDark = true
)

val DraculaPalette = MiloColors(
    bgStart = Color(0xFF2E303F),
    bgEnd = Color(0xFF24252F),
    surface = Color(0xFF343746),
    outline = Color(0x14FFFFFF),
    textPrimary = Color(0xFFF8F8F2),
    textSecondary = Color(0xFF6272A4),
    accent = Color(0xFFBD93F9),
    onAccent = Color(0xFF282A36),
    success = Color(0xFF50FA7B),
    error = Color(0xFFFF5555),
    isDark = true
)

val SolarizedDarkPalette = MiloColors(
    bgStart = Color(0xFF00343F),
    bgEnd = Color(0xFF012027),
    surface = Color(0xFF073642),
    outline = Color(0x14FFFFFF),
    textPrimary = Color(0xFFFDF6E3),
    textSecondary = Color(0xFF839496),
    accent = Color(0xFFB58900),
    onAccent = Color(0xFFFDF6E3),
    success = Color(0xFF859900),
    error = Color(0xFFDC322F),
    isDark = true
)

val OceanPalette = MiloColors(
    bgStart = Color(0xFF0F2337),
    bgEnd = Color(0xFF081627),
    surface = Color(0xFF122B47),
    outline = Color(0x14FFFFFF),
    textPrimary = Color(0xFFE0F7FA),
    textSecondary = Color(0xFF80DEEA),
    accent = Color(0xFF2FB8E0),
    onAccent = Color(0xFF081627),
    success = Color(0xFF26A69A),
    error = Color(0xFFEF5350),
    isDark = true
)

val ForestPalette = MiloColors(
    bgStart = Color(0xFF14231A),
    bgEnd = Color(0xFF0C160F),
    surface = Color(0xFF182A1F),
    outline = Color(0x14FFFFFF),
    textPrimary = Color(0xFFE8F5E9),
    textSecondary = Color(0xFFA5D6A7),
    accent = Color(0xFF4CAF50),
    onAccent = Color(0xFF0C160F),
    success = Color(0xFF66BB6A),
    error = Color(0xFFE57373),
    isDark = true
)

val SunsetPalette = MiloColors(
    bgStart = Color(0xFF20111F),
    bgEnd = Color(0xFF150C14),
    surface = Color(0xFF2A1728),
    outline = Color(0x14FFFFFF),
    textPrimary = Color(0xFFFFF0F5),
    textSecondary = Color(0xFFD8BFD8),
    accent = Color(0xFFFF6B81),
    onAccent = Color(0xFF150C14),
    success = Color(0xFF81C784),
    error = Color(0xFFE57373),
    isDark = true
)

val HighContrastPalette = MiloColors(
    bgStart = Color(0xFF000000),
    bgEnd = Color(0xFF000000),
    surface = Color(0xFF000000),
    outline = Color(0xFFFFFFFF),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFFFFFFF),
    accent = Color(0xFFFFFF00),
    onAccent = Color(0xFF000000),
    success = Color(0xFF00FF00),
    error = Color(0xFFFF0000),
    isDark = true
)

fun getPalette(theme: AppTheme): MiloColors {
    return when(theme) {
        AppTheme.MIDNIGHT -> MidnightPalette
        AppTheme.DAYLIGHT -> DaylightPalette
        AppTheme.NORD -> NordPalette
        AppTheme.DRACULA -> DraculaPalette
        AppTheme.SOLARIZED_DARK -> SolarizedDarkPalette
        AppTheme.OCEAN -> OceanPalette
        AppTheme.FOREST -> ForestPalette
        AppTheme.SUNSET -> SunsetPalette
        AppTheme.HIGH_CONTRAST -> HighContrastPalette
    }
}
