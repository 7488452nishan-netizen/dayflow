package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.model.ThemePreference

private val DayFlowDarkColorScheme = darkColorScheme(
    primary = ElectricPurple,
    onPrimary = Color(0xFF10211B),
    primaryContainer = DeepPurpleContainer,
    onPrimaryContainer = OnDeepPurple,
    secondary = SoftViolet,
    onSecondary = Color(0xFF10211B),
    secondaryContainer = CharcoalHigh,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = StatusUpcoming,
    onTertiary = Color(0xFF0D1B22),
    background = ObsidianBlack,
    onBackground = TextPrimaryDark,
    surface = CharcoalSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = CharcoalElevated,
    surfaceContainerHigh = CharcoalHigh,
    outline = CharcoalBorder,
    outlineVariant = Color(0xFF2B2926),
    error = StatusMissed,
    onError = Color.White,
    errorContainer = StatusMissedContainer,
    onErrorContainer = Color(0xFFF3CFCB)
)

private val DayFlowLightColorScheme = lightColorScheme(
    primary = DeepPurpleLight,
    onPrimary = Color.White,
    primaryContainer = LightPurpleContainer,
    onPrimaryContainer = Color(0xFF113128),
    secondary = Color(0xFF4F6B61),
    onSecondary = Color.White,
    secondaryContainer = SoftLavenderSurface,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = Color(0xFF3D6E85),
    onTertiary = Color.White,
    background = AlabasterBg,
    onBackground = TextPrimaryLight,
    surface = PureWhiteSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = SoftLavenderSurface,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLow = PureWhiteSurface,
    surfaceContainer = PureWhiteSurface,
    surfaceContainerHigh = Color(0xFFECE8E0),
    outline = LightBorder,
    outlineVariant = Color(0xFFEAE5DC),
    error = Color(0xFFB84237),
    onError = Color.White,
    errorContainer = Color(0xFFF8E6E4),
    onErrorContainer = Color(0xFF5E1D17)
)

// Nordic Midnight — calm deep navy & muted steel blue
private val MidnightColorScheme = darkColorScheme(
    primary = Color(0xFF7CB2D6),
    onPrimary = Color(0xFF0A1D2B),
    primaryContainer = Color(0xFF1E3245),
    onPrimaryContainer = Color(0xFFD6E9F5),
    secondary = Color(0xFF94B9CF),
    onSecondary = Color(0xFF0D202E),
    secondaryContainer = Color(0xFF222E3D),
    onSecondaryContainer = Color(0xFFE6EDF3),
    tertiary = Color(0xFF7BB49F),
    onTertiary = Color(0xFF0E211A),
    background = Color(0xFF0F1722),
    onBackground = Color(0xFFE8EEF5),
    surface = Color(0xFF151F2C),
    onSurface = Color(0xFFE8EEF5),
    surfaceVariant = Color(0xFF1C2736),
    onSurfaceVariant = Color(0xFF96A5B8),
    surfaceContainerLow = Color(0xFF151F2C),
    surfaceContainer = Color(0xFF1A2534),
    surfaceContainerHigh = Color(0xFF233042),
    outline = Color(0xFF2F3E52),
    outlineVariant = Color(0xFF253244),
    error = Color(0xFFD47266),
    onError = Color(0xFF2A0D0A),
    errorContainer = Color(0xFF3A2120),
    onErrorContainer = Color(0xFFF5D5D1)
)

// Espresso — roasted dark walnut & warm amber bronze
private val EspressoColorScheme = darkColorScheme(
    primary = Color(0xFFD4A373),
    onPrimary = Color(0xFF26180B),
    primaryContainer = Color(0xFF3D2E20),
    onPrimaryContainer = Color(0xFFF3E2D0),
    secondary = Color(0xFFC2A487),
    onSecondary = Color(0xFF241910),
    secondaryContainer = Color(0xFF2F2621),
    onSecondaryContainer = Color(0xFFF0E8E0),
    tertiary = Color(0xFF8AA899),
    onTertiary = Color(0xFF122119),
    background = Color(0xFF171310),
    onBackground = Color(0xFFF2ECE6),
    surface = Color(0xFF1F1915),
    onSurface = Color(0xFFF2ECE6),
    surfaceVariant = Color(0xFF261F1B),
    onSurfaceVariant = Color(0xFFA89B90),
    surfaceContainerLow = Color(0xFF1F1915),
    surfaceContainer = Color(0xFF241E1A),
    surfaceContainerHigh = Color(0xFF2F2822),
    outline = Color(0xFF3D342D),
    outlineVariant = Color(0xFF312A24),
    error = Color(0xFFD16D5C),
    onError = Color(0xFF280E09),
    errorContainer = Color(0xFF3D211D),
    onErrorContainer = Color(0xFFF5D4CE)
)

// OLED Black — pure battery-saving black & quiet eucalyptus
private val AmoledColorScheme = darkColorScheme(
    primary = Color(0xFF88BFA8),
    onPrimary = Color(0xFF0A1F16),
    primaryContainer = Color(0xFF1A2D25),
    onPrimaryContainer = Color(0xFFD9EDE4),
    secondary = Color(0xFFA3B0A9),
    onSecondary = Color(0xFF121714),
    secondaryContainer = Color(0xFF181918),
    onSecondaryContainer = Color(0xFFEDEDEB),
    tertiary = Color(0xFF7CA7BA),
    onTertiary = Color(0xFF0D1E26),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF4F3EF),
    surface = Color(0xFF0A0A0A),
    onSurface = Color(0xFFF4F3EF),
    surfaceVariant = Color(0xFF121212),
    onSurfaceVariant = Color(0xFF9C9A94),
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF121212),
    surfaceContainerHigh = Color(0xFF1C1C1B),
    outline = Color(0xFF2B2B29),
    outlineVariant = Color(0xFF20201E),
    error = Color(0xFFC85A4D),
    onError = Color.White,
    errorContainer = Color(0xFF2E1614),
    onErrorContainer = Color(0xFFF2CCC7)
)

// Warm Linen — sunlit sand parchment & earthy terracotta clay
private val LinenColorScheme = lightColorScheme(
    primary = Color(0xFF9E4A36),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF0DDD6),
    onPrimaryContainer = Color(0xFF471B10),
    secondary = Color(0xFF7A6355),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFECE4D8),
    onSecondaryContainer = Color(0xFF2A211B),
    tertiary = Color(0xFF3E6B5C),
    onTertiary = Color.White,
    background = Color(0xFFF4EFE6),
    onBackground = Color(0xFF231D18),
    surface = Color(0xFFFBF8F3),
    onSurface = Color(0xFF231D18),
    surfaceVariant = Color(0xFFEDE5D9),
    onSurfaceVariant = Color(0xFF6B5F54),
    surfaceContainerLow = Color(0xFFFBF8F3),
    surfaceContainer = Color(0xFFFBF8F3),
    surfaceContainerHigh = Color(0xFFECE4D8),
    outline = Color(0xFFDDD3C4),
    outlineVariant = Color(0xFFE6DDD0),
    error = Color(0xFFB84237),
    onError = Color.White,
    errorContainer = Color(0xFFF8E3E0),
    onErrorContainer = Color(0xFF5E1D17)
)

// Frost — cool crisp white & classic deep slate blue
private val FrostLightColorScheme = lightColorScheme(
    primary = Color(0xFF234E70),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E6F0),
    onPrimaryContainer = Color(0xFF0E2538),
    secondary = Color(0xFF4E6578),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6EDF3),
    onSecondaryContainer = Color(0xFF18222B),
    tertiary = Color(0xFF2D6E62),
    onTertiary = Color.White,
    background = Color(0xFFF2F5F8),
    onBackground = Color(0xFF141C24),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF141C24),
    surfaceVariant = Color(0xFFE8EEF3),
    onSurfaceVariant = Color(0xFF596877),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE6ECF2),
    outline = Color(0xFFD5DFE8),
    outlineVariant = Color(0xFFE1E8EE),
    error = Color(0xFFB84237),
    onError = Color.White,
    errorContainer = Color(0xFFF8E6E4),
    onErrorContainer = Color(0xFF5E1D17)
)

// Blush — soft alabaster mist & muted dusty berry
private val BlushLightColorScheme = lightColorScheme(
    primary = Color(0xFF7D3E4F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF0DCE1),
    onPrimaryContainer = Color(0xFF3A1420),
    secondary = Color(0xFF735A61),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEEE5E7),
    onSecondaryContainer = Color(0xFF261C1F),
    tertiary = Color(0xFF3F6B60),
    onTertiary = Color.White,
    background = Color(0xFFF8F2F2),
    onBackground = Color(0xFF21191B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF21191B),
    surfaceVariant = Color(0xFFF1E8E9),
    onSurfaceVariant = Color(0xFF6E5E62),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEDE3E5),
    outline = Color(0xFFE2D4D7),
    outlineVariant = Color(0xFFEAE0E2),
    error = Color(0xFFB84237),
    onError = Color.White,
    errorContainer = Color(0xFFF8E3E2),
    onErrorContainer = Color(0xFF5E1D17)
)

data class ThemeSwatchPreview(
    val background: Color,
    val surface: Color,
    val accent: Color,
    val ink: Color
)

fun themeColorSchemeFor(preference: ThemePreference, systemDark: Boolean): ColorScheme =
    when (preference) {
        ThemePreference.SYSTEM -> if (systemDark) DayFlowDarkColorScheme else DayFlowLightColorScheme
        ThemePreference.DARK -> DayFlowDarkColorScheme
        ThemePreference.LIGHT -> DayFlowLightColorScheme
        ThemePreference.MIDNIGHT -> MidnightColorScheme
        ThemePreference.ESPRESSO -> EspressoColorScheme
        ThemePreference.AMOLED -> AmoledColorScheme
        ThemePreference.LINEN -> LinenColorScheme
        ThemePreference.SLATE_LIGHT -> FrostLightColorScheme
        ThemePreference.ROSE_LIGHT -> BlushLightColorScheme
    }

fun themeSwatchPreview(preference: ThemePreference, systemDark: Boolean): ThemeSwatchPreview {
    val scheme = themeColorSchemeFor(preference, systemDark)
    return ThemeSwatchPreview(
        background = scheme.background,
        surface = scheme.surfaceContainer,
        accent = scheme.primary,
        ink = scheme.onBackground
    )
}

val DayFlowShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun DayFlowTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = themePreference.isDark ?: systemDark
    val colorScheme = themeColorSchemeFor(themePreference, systemDark)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !useDarkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !useDarkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DayFlowTypography,
        shapes = DayFlowShapes,
        content = content
    )
}
