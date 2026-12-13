package com.yasuda.derbis.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color

/** A local, TIDAL-inspired deck: no TIDAL account, catalog, or artwork is used. */
internal const val TidalPaletteId = "derbis_tidal_style"
val DerbisIsTidal: Boolean get() = DerbisActivePalette.id == TidalPaletteId

internal object TidalDesign {
    val black = Color(0xFF000000)
    val surface = Color(0xFF161616)
    val elevated = Color(0xFF242424)
    val white = Color(0xFFF7F7F7)
    val muted = Color(0xFFA7A7A7)
    val accent = Color(0xFF00FFFF)
}

internal fun tidalPalette(): DerbisPalette = DerbisThemes.cosmic.copy(
    id = TidalPaletteId,
    label = "TIDAL Style",
    emoji = "◆",
    isLight = false,
    followsCover = false,
    followsMood = false,
    black = TidalDesign.black,
    ink = TidalDesign.surface,
    panel = TidalDesign.elevated,
    panelSoft = Color(0xFF303030),
    cyan = TidalDesign.accent,
    blue = TidalDesign.accent,
    violet = TidalDesign.accent,
    pink = TidalDesign.accent,
    orange = TidalDesign.accent,
    text = TidalDesign.white,
    muted = TidalDesign.muted,
    outline = Color(0xFF424242)
)

@Composable
internal fun TidalThemeEffect() {
    SideEffect { DerbisThemeController.applyPrism(tidalPalette()) }
}

/** Shared descendants use the same opaque material as the dedicated TIDAL destinations. */
internal fun tidalColorScheme() = darkColorScheme(
    primary = TidalDesign.white, onPrimary = TidalDesign.black,
    primaryContainer = TidalDesign.elevated, onPrimaryContainer = TidalDesign.white,
    secondary = TidalDesign.muted, onSecondary = TidalDesign.black,
    secondaryContainer = TidalDesign.elevated, onSecondaryContainer = TidalDesign.white,
    tertiary = TidalDesign.accent, onTertiary = TidalDesign.black,
    tertiaryContainer = TidalDesign.surface, onTertiaryContainer = TidalDesign.white,
    background = TidalDesign.black, onBackground = TidalDesign.white,
    surface = TidalDesign.surface, onSurface = TidalDesign.white,
    surfaceVariant = TidalDesign.elevated, onSurfaceVariant = TidalDesign.muted,
    surfaceTint = Color.Transparent, outline = Color(0xFF424242), outlineVariant = TidalDesign.elevated,
    inverseSurface = TidalDesign.white, inverseOnSurface = TidalDesign.black, inversePrimary = TidalDesign.black,
    scrim = TidalDesign.black,
    surfaceBright = Color(0xFF303030), surfaceDim = TidalDesign.black,
    surfaceContainerLowest = TidalDesign.black, surfaceContainerLow = TidalDesign.surface,
    surfaceContainer = TidalDesign.surface, surfaceContainerHigh = TidalDesign.elevated,
    surfaceContainerHighest = Color(0xFF303030)
)

internal val TidalShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp), small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp), large = RoundedCornerShape(12.dp), extraLarge = RoundedCornerShape(16.dp)
)

// Share the bundled Inter resource, not Liquid Glass's Anton display roles or Apple fonts.
internal val TidalTypography = typographyForFamily(LiquidGlassInter).let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontWeight = FontWeight.Bold),
        displayMedium = base.displayMedium.copy(fontWeight = FontWeight.Bold),
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Bold),
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold)
    )
}
