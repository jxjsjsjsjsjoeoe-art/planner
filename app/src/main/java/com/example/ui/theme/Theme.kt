package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Immutable
data class OujLuxuryPalette(
    val isDark: Boolean,
    val goldAccent: Color,
    val goldSoft: Color,
    val goldBorder: Color,
    val goldSubtleBg: Color,
    val cardSurface: Color,
    val elevatedSurface: Color,
    val mutedText: Color,
    val emerald: Color,
    val emeraldBg: Color,
    val crimson: Color,
    val crimsonBg: Color,
    val amber: Color,
    val amberBg: Color,
    val starlightDot: Color,
    val dividerHairline: Color
)

private val DarkLuxuryPalette = OujLuxuryPalette(
    isDark = true,
    goldAccent = ChampagneGold,
    goldSoft = ChampagneGoldSoft,
    goldBorder = ChampagneGoldBorder,
    goldSubtleBg = ChampagneGoldSubtle,
    cardSurface = ObsidianSurface,
    elevatedSurface = ObsidianSurfaceElevated,
    mutedText = ObsidianOnSurfaceMuted,
    emerald = EmeraldSuccess,
    emeraldBg = EmeraldSuccessSoft,
    crimson = CrimsonDeficit,
    crimsonBg = CrimsonDeficitSoft,
    amber = AmberWarning,
    amberBg = AmberWarningSoft,
    starlightDot = Color(0x99F3E2A2),
    dividerHairline = Color(0x26D4AF37)
)

private val LightLuxuryPalette = OujLuxuryPalette(
    isDark = false,
    goldAccent = BronzeGold,
    goldSoft = BronzeGoldSoft,
    goldBorder = BronzeGoldBorder,
    goldSubtleBg = BronzeGoldSubtle,
    cardSurface = CarraraSurface,
    elevatedSurface = CarraraSurfaceElevated,
    mutedText = CarraraOnSurfaceMuted,
    emerald = EmeraldSuccess,
    emeraldBg = EmeraldSuccessSoft,
    crimson = CrimsonDeficit,
    crimsonBg = CrimsonDeficitSoft,
    amber = AmberWarning,
    amberBg = AmberWarningSoft,
    starlightDot = Color(0x55B08D28),
    dividerHairline = Color(0x2EB08D28)
)

val LocalOujPalette = staticCompositionLocalOf { DarkLuxuryPalette }

private val ObsidianDarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = ObsidianOnPrimary,
    primaryContainer = ChampagneGoldSubtle,
    onPrimaryContainer = ChampagneGoldSoft,
    secondary = EmeraldSuccess,
    onSecondary = ObsidianOnPrimary,
    secondaryContainer = EmeraldSuccessSoft,
    onSecondaryContainer = EmeraldSuccess,
    tertiary = ChampagneGoldSoft,
    onTertiary = ObsidianOnPrimary,
    background = ObsidianBackground,
    onBackground = ObsidianOnBackground,
    surface = ObsidianSurface,
    onSurface = ObsidianOnBackground,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = ObsidianOnSurfaceMuted,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceElevated,
    surfaceContainerLow = ObsidianSurfaceSubtle,
    outline = ChampagneGoldBorder,
    outlineVariant = Color(0x28D4AF37),
    error = CrimsonDeficit,
    onError = Color.White
)

private val CarraraLightColorScheme = lightColorScheme(
    primary = BronzeGold,
    onPrimary = CarraraOnPrimary,
    primaryContainer = BronzeGoldSubtle,
    onPrimaryContainer = BronzeGold,
    secondary = EmeraldSuccess,
    onSecondary = Color.White,
    secondaryContainer = EmeraldSuccessSoft,
    onSecondaryContainer = Color(0xFF047857),
    tertiary = BronzeGoldSoft,
    onTertiary = Color.White,
    background = CarraraBackground,
    onBackground = CarraraOnBackground,
    surface = CarraraSurface,
    onSurface = CarraraOnBackground,
    surfaceVariant = CarraraSurfaceElevated,
    onSurfaceVariant = CarraraOnSurfaceMuted,
    surfaceContainer = CarraraSurface,
    surfaceContainerHigh = CarraraSurfaceElevated,
    surfaceContainerLow = CarraraSurfaceSubtle,
    outline = BronzeGoldBorder,
    outlineVariant = Color(0x33B08D28),
    error = CrimsonDeficit,
    onError = Color.White
)

private val OujShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun OujPlannerTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ObsidianDarkColorScheme else CarraraLightColorScheme
    val luxuryPalette = if (darkTheme) DarkLuxuryPalette else LightLuxuryPalette

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalOujPalette provides luxuryPalette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = OujTypography,
            shapes = OujShapes,
            content = content
        )
    }
}
