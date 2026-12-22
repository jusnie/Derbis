package com.yasuda.derbis.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.yasuda.derbis.ui.PlayerMinimumContrast
import com.yasuda.derbis.ui.playerContrastRatio
import com.materialkolor.hct.Hct

internal data class DerbisTonalRole(
    val container: Color,
    val onContainer: Color
)

private const val DarkContainerTone = 30.0
private const val DarkOnContainerTone = 90.0
private const val LightContainerTone = 90.0
private const val LightOnContainerTone = 10.0
private const val AccentContainerChroma = 48.0
private const val NeutralContainerChroma = 32.0

internal fun derbisTonalRole(seed: Color, isLight: Boolean, maxChroma: Double): DerbisTonalRole {
    val source = Hct.fromInt(seed.toArgb())
    val chroma = source.chroma.coerceAtMost(maxChroma)
    val containerTone = if (isLight) LightContainerTone else DarkContainerTone
    val onContainerTone = if (isLight) LightOnContainerTone else DarkOnContainerTone
    return DerbisTonalRole(
        container = Color(Hct.from(source.hue, chroma, containerTone).toInt()),
        onContainer = Color(Hct.from(source.hue, chroma, onContainerTone).toInt())
    )
}

internal fun derbisInverseAccent(seed: Color, isLight: Boolean): Color {
    val source = Hct.fromInt(seed.toArgb())
    return Color(Hct.from(source.hue, source.chroma, if (isLight) 80.0 else 40.0).toInt())
}

internal fun derbisReadableAccent(accent: Color, content: Color): Color {
    if (playerContrastRatio(content, accent) >= PlayerMinimumContrast) return accent
    val source = Hct.fromInt(accent.toArgb())
    val step = if (content.luminance() > 0.5f) -1.0 else 1.0
    var tone = source.tone
    var candidate = accent
    while (tone in 0.0..100.0) {
        tone += step
        candidate = Color(Hct.from(source.hue, source.chroma, tone.coerceIn(0.0, 100.0)).toInt())
        if (playerContrastRatio(content, candidate) >= PlayerMinimumContrast) return candidate
    }
    return candidate
}

internal fun derbisColorScheme(palette: DerbisPalette): ColorScheme {
    if (palette.id == SpotifyPaletteId) return darkColorScheme(
        primary = SpotifyDesign.green, onPrimary = Color.Black,
        primaryContainer = SpotifyDesign.highlight, onPrimaryContainer = SpotifyDesign.text,
        secondary = SpotifyDesign.subdued, onSecondary = Color.Black,
        secondaryContainer = SpotifyDesign.highlight, onSecondaryContainer = SpotifyDesign.text,
        tertiary = SpotifyDesign.green, onTertiary = Color.Black,
        tertiaryContainer = SpotifyDesign.elevated, onTertiaryContainer = SpotifyDesign.green,
        background = SpotifyDesign.base, onBackground = SpotifyDesign.text,
        surface = SpotifyDesign.base, onSurface = SpotifyDesign.text,
        surfaceVariant = SpotifyDesign.highlight, onSurfaceVariant = SpotifyDesign.subdued,
        surfaceTint = Color.Transparent,
        inverseSurface = Color.White, inverseOnSurface = Color.Black, inversePrimary = SpotifyDesign.greenPress,
        error = SpotifyDesign.negativeStrong, onError = Color.White,
        outline = SpotifyDesign.faint, outlineVariant = SpotifyDesign.decorative,
        surfaceDim = SpotifyDesign.base, surfaceBright = SpotifyDesign.highlight,
        surfaceContainerLowest = Color.Black, surfaceContainerLow = SpotifyDesign.card,
        surfaceContainer = SpotifyDesign.elevated, surfaceContainerHigh = SpotifyDesign.highlight,
        surfaceContainerHighest = SpotifyDesign.sheet
    )
    if (palette.id == AppleMusicPaletteId) return appleMusicColorScheme(palette)
    if (palette.id == YouTubeMusicPaletteId) return youTubeMusicColorScheme(palette)
    if (palette.id == DerbisThemes.COSMIC) return darkColorScheme(
        primary = Color(0xFFA8CAFF), onPrimary = Color(0xFF172478),
        primaryContainer = Color(0xFFFFF16B), onPrimaryContainer = Color(0xFF2D2D15),
        secondary = Color(0xFFC4E3FF), onSecondary = Color(0xFF213057),
        secondaryContainer = Color(0xFF172478), onSecondaryContainer = Color(0xFF8ABDFF),
        tertiary = Color(0xFF94B3FF), onTertiary = Color(0xFF172478),
        tertiaryContainer = Color(0xFF94B3FF), onTertiaryContainer = Color(0xFF172478),
        background = DefaultSkinDesign.surface, onBackground = Color(0xFFFAFAFF),
        surface = DefaultSkinDesign.surface, onSurface = Color(0xFFFAFAFF),
        surfaceVariant = Color(0xFF49454F), onSurfaceVariant = Color(0xFFB3B68B),
        surfaceTint = Color.Transparent,
        inverseSurface = Color(0xFFE6E0E9), inverseOnSurface = Color(0xFF322F35), inversePrimary = Color(0xFF6750A4),
        error = Color(0xFFDB5900), onError = Color(0xFF4F0000),
        errorContainer = Color(0xFFC22F00), onErrorContainer = Color(0xFFF98643),
        outline = Color(0xFF948F99), outlineVariant = Color(0xFF4A454F),
        surfaceDim = Color(0xFF141218), surfaceBright = Color(0xFF3B383E),
        surfaceContainerLowest = Color(0xFF0F0D12), surfaceContainerLow = Color(0xFF0F0F0F),
        surfaceContainer = Color(0xFF171C26), surfaceContainerHigh = Color(0xFF2B2930),
        surfaceContainerHighest = Color(0xFF36333B)
    )
    if (palette.id == TidalPaletteId) return darkColorScheme(
        primary = Color.White, onPrimary = Color.Black,
        primaryContainer = Color(0xFF2E2E2E), onPrimaryContainer = Color(0xFFFA2E3D),
        secondary = Color.White, onSecondary = Color.Black,
        secondaryContainer = Color(0xFF1C1C1C), onSecondaryContainer = Color.White,
        tertiary = Color(0xFFFA2E3D), onTertiary = Color.White,
        tertiaryContainer = Color(0xFF1C1C1C), onTertiaryContainer = Color.White,
        background = Color(0xFF000000), onBackground = Color.White,
        surface = Color(0xFF000000), onSurface = Color.White,
        surfaceVariant = Color(0xFF2E2E2E), onSurfaceVariant = Color(0xFFBABDBD),
        surfaceTint = Color.Transparent,
        inverseSurface = Color(0xFFE6E6E6), inverseOnSurface = Color(0xFF2E2E2E), inversePrimary = Color.Black,
        error = Color(0xFFFF0000), onError = Color.White,
        outline = Color(0xFF52545C), outlineVariant = Color(0xFF2E2E2E),
        surfaceDim = Color(0xFF000000), surfaceBright = Color(0xFF3A3A3C),
        surfaceContainerLowest = Color(0xFF000000), surfaceContainerLow = Color(0xFF121212),
        surfaceContainer = Color(0xFF1C1C1C), surfaceContainerHigh = Color(0xFF2E2E2E),
        surfaceContainerHighest = Color(0xFF3A3A3C)
    )
    // Pixel is a light palette, so it takes the generic light branch below rather than a
    // fixed scheme of its own: the branch already derives readable accents and containers from
    // isLight, which is exactly what a rose-on-paper skin needs.
    val light = palette.isLight
    val primary = derbisTonalRole(palette.cyan, light, AccentContainerChroma)
    val secondary = derbisTonalRole(palette.violet, light, NeutralContainerChroma)
    val tertiary = derbisTonalRole(palette.pink, light, AccentContainerChroma)
    val inversePrimary = derbisInverseAccent(palette.cyan, light)
    val onPrimaryColor = if (light) Color.White else palette.black
    val onSecondaryColor = if (light) Color.White else palette.black
    val onTertiaryColor = if (light) Color.White else palette.black
    val primaryColor = derbisReadableAccent(palette.cyan, onPrimaryColor)
    val secondaryColor = derbisReadableAccent(palette.violet, onSecondaryColor)
    val tertiaryColor = derbisReadableAccent(palette.pink, onTertiaryColor)
    val containerHighest = lerp(palette.panelSoft, palette.text, 0.06f)
    val outlineVariant = lerp(palette.panelSoft, palette.muted, 0.35f)
    return if (light) {
        lightColorScheme(
            primary = primaryColor,
            onPrimary = onPrimaryColor,
            primaryContainer = primary.container,
            onPrimaryContainer = primary.onContainer,
            inversePrimary = inversePrimary,
            secondary = secondaryColor,
            onSecondary = onSecondaryColor,
            secondaryContainer = secondary.container,
            onSecondaryContainer = secondary.onContainer,
            tertiary = tertiaryColor,
            onTertiary = onTertiaryColor,
            tertiaryContainer = tertiary.container,
            onTertiaryContainer = tertiary.onContainer,
            background = palette.black,
            onBackground = palette.text,
            surface = palette.ink,
            onSurface = palette.text,
            surfaceVariant = palette.panel,
            onSurfaceVariant = palette.muted,
            surfaceTint = primaryColor,
            inverseSurface = palette.text,
            inverseOnSurface = palette.ink,
            outline = palette.outline,
            outlineVariant = outlineVariant,
            surfaceBright = palette.black,
            surfaceDim = lerp(palette.panelSoft, palette.text, 0.08f),
            surfaceContainerLowest = palette.black,
            surfaceContainerLow = palette.ink,
            surfaceContainer = palette.panel,
            surfaceContainerHigh = palette.panelSoft,
            surfaceContainerHighest = containerHighest
        )
    } else {
        darkColorScheme(
            primary = primaryColor,
            onPrimary = onPrimaryColor,
            primaryContainer = primary.container,
            onPrimaryContainer = primary.onContainer,
            inversePrimary = inversePrimary,
            secondary = secondaryColor,
            onSecondary = onSecondaryColor,
            secondaryContainer = secondary.container,
            onSecondaryContainer = secondary.onContainer,
            tertiary = tertiaryColor,
            onTertiary = onTertiaryColor,
            tertiaryContainer = tertiary.container,
            onTertiaryContainer = tertiary.onContainer,
            background = palette.black,
            onBackground = palette.text,
            surface = palette.ink,
            onSurface = palette.text,
            surfaceVariant = palette.panel,
            onSurfaceVariant = palette.muted,
            surfaceTint = primaryColor,
            inverseSurface = palette.text,
            inverseOnSurface = palette.ink,
            outline = palette.outline,
            outlineVariant = outlineVariant,
            surfaceBright = lerp(palette.panelSoft, palette.text, 0.10f),
            surfaceDim = palette.black,
            surfaceContainerLowest = palette.black,
            surfaceContainerLow = palette.ink,
            surfaceContainer = palette.panel,
            surfaceContainerHigh = palette.panelSoft,
            surfaceContainerHighest = containerHighest
        )
    }
}
