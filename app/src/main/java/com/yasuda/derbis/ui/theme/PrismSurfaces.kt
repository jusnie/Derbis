package com.yasuda.derbis.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.yasuda.derbis.domain.PrismTranslucency
import com.yasuda.derbis.ui.LocalNavArtworkSeed
import com.yasuda.derbis.ui.player.PlayerSurfaceTokens

@Composable
internal fun prismGlassColor(): Color {
    if (DerbisIsTidal) return TidalDesign.surface
    val capabilities = LocalDerbisVisualCapabilities.current
    val opaque = activePrismSettings.translucency == PrismTranslucency.Reduced || !capabilities.heavyBlur

    if (DerbisIsSpotify) return SpotifyDesign.elevated
    if (DerbisIsAppleMusic) return AppleMusicDesign.chrome
    if (DerbisIsYouTubeMusic) return YouTubeMusicDesign.surface
    // A single, quiet material keeps the skin coherent; low-RAM/power-save uses an opaque
    // fallback rather than attempting costly backdrop sampling. Night is a Taurus-strength
    // film (iOS surface white@0.065), not a slate: heavy enough to hide the recording seam,
    // light enough to read as glass, never a milky slab.
    return if (DerbisActivePalette.isLight) {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (opaque) 0.88f else 0.42f)
    } else {
        // Translucent devices with a live backdrop get the Taurus film; anything the engine
        // cannot run behind falls back to the iOS reduced-transparency material (white@0.16),
        // which stays legible on its own.
        Color.White.copy(alpha = if (opaque) 0.88f else 0.16f)
    }
}

@Composable
internal fun PrismAtmosphere(modifier: Modifier = Modifier) {
    val palette = DerbisActivePalette
    if (DerbisIsLiquidGlass) {
        // The reference's glow background (body[data-bg=glow] .glow): black floor under
        // three radial fields — `--accent` 75%x38% at 12%/14%, `--a2` 65%x34% at 95%/70%,
        // `--accent` 50%x25% at 40%/100% — each fading to transparent at 70%, over a
        // veil of black at (100 - brightness)%. With no accent picked the colours come
        // from the current artwork (the reference reads the current track's palette);
        // the fallback pair is the reference's own boot pair (#8b5cf6 / #2e1065).
        val seed = LocalNavArtworkSeed.current
        val accent = seed?.primary ?: LiquidGlassAccentFallback
        val a2 = seed?.secondary ?: LiquidGlassAccentFallback2
        val int = 0.8f // --int (intensity 80%) — the layer-wide glow opacity
        Box(modifier.fillMaxSize().background(LiquidGlassBody).drawWithCache {
            onDrawBehind {
                if (!palette.isLight) {
                    fun radial(color: Color, cx: Float, cy: Float, radius: Float) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colorStops = arrayOf(0f to color, 0.7f to Color.Transparent),
                                center = Offset(size.width * cx, size.height * cy),
                                radius = size.width * radius
                            )
                        )
                    }
                    radial(accent.copy(alpha = int), 0.12f, 0.14f, 0.75f)
                    radial(a2.copy(alpha = int), 0.95f, 0.70f, 0.65f)
                    radial(accent.copy(alpha = int), 0.40f, 1.00f, 0.50f)
                }
                // .veil — rgba(0,0,0, var(--dim)) at the default brightness of 72%.
                drawRect(Color.Black.copy(alpha = 0.28f))
            }
        })
        return
    }
    val wash = PrismAccent.wash(palette.isLight)
    Box(modifier.fillMaxSize().background(palette.black).drawWithCache {
        val top = Brush.verticalGradient(listOf(wash.copy(alpha = wash.alpha * 0.6f), Color.Transparent), endY = size.height * 0.32f)
        onDrawBehind { drawRect(top) }
    })
}

@Composable
internal fun PrismPlayerAtmosphere(modifier: Modifier = Modifier) {
    val palette = DerbisActivePalette
    if (DerbisIsTidal || DerbisIsSpotify || DerbisIsAppleMusic || DerbisIsYouTubeMusic) {
        Box(modifier.fillMaxSize().background(if (DerbisIsAppleMusic || DerbisIsYouTubeMusic) Color.Black else palette.black))
        return
    }
    if (DerbisIsLiquidGlass) {
        // Taurus parity: the player keeps the same flat #020306 pane; the full-bleed
        // reference deck paints its own artwork fill over this floor, so no
        // atmospheric tints are invented here.
        Box(modifier.fillMaxSize().background(palette.black))
        return
    }
    val wash = PrismAccent.wash(palette.isLight)
    Box(modifier.fillMaxSize().background(palette.black).drawWithCache {
        val fall = Brush.verticalGradient(listOf(wash, wash.copy(alpha = wash.alpha * 0.35f), Color.Transparent), endY = size.height * 0.72f)
        val halo = Brush.radialGradient(
            listOf(palette.violet.copy(alpha = if (palette.isLight) 0.05f else 0.10f), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 0.3f), radius = size.width * 0.8f
        )
        onDrawBehind { drawRect(fall); drawRect(halo) }
    })
}

internal fun prismPlayerSurfaces(palette: DerbisPalette): PlayerSurfaceTokens = if (palette.id == TidalPaletteId) PlayerSurfaceTokens(
    amoled = true, control = TidalDesign.elevated, controlQuiet = TidalDesign.surface, outline = Color.Transparent,
    active = TidalDesign.elevated, activeContent = TidalDesign.accent, tonal = TidalDesign.surface,
    hero = TidalDesign.white, heroContent = TidalDesign.black,
    content = TidalDesign.white, contentMuted = TidalDesign.muted, contentFaint = TidalDesign.muted, glow = Color.Transparent
) else if (palette.id == AppleMusicPaletteId) PlayerSurfaceTokens(
    amoled = false, control = AppleMusicVibrant.quaternary, controlQuiet = Color.Transparent, outline = Color.Transparent,
    active = AppleMusicVibrant.tertiary, activeContent = AppleMusicVibrant.primary, tonal = AppleMusicVibrant.quaternary,
    hero = AppleMusicVibrant.primary, heroContent = Color.Black,
    content = AppleMusicVibrant.primary, contentMuted = AppleMusicVibrant.secondary, contentFaint = AppleMusicVibrant.tertiary, glow = Color.Transparent
) else if (palette.id == SpotifyPaletteId) PlayerSurfaceTokens(
    amoled = false, control = SpotifyDesign.tinted, controlQuiet = Color.Transparent, outline = Color.Transparent,
    active = SpotifyDesign.tintedHighlight, activeContent = SpotifyDesign.green, tonal = SpotifyDesign.tinted,
    hero = Color.White, heroContent = Color.Black,
    content = SpotifyDesign.text, contentMuted = SpotifyDesign.subdued, contentFaint = SpotifyDesign.faint, glow = Color.Transparent
) else PlayerSurfaceTokens(
    amoled = false,
    control = palette.panelSoft.copy(alpha = 0.56f),
    controlQuiet = palette.panel.copy(alpha = 0.38f),
    outline = palette.outline.copy(alpha = 0.46f),
    active = palette.panelSoft.copy(alpha = 0.68f),
    activeContent = palette.cyan,
    tonal = palette.panel.copy(alpha = 0.44f),
    hero = palette.cyan,
    heroContent = prismHeroContent(palette),
    content = palette.text,
    contentMuted = palette.muted,
    contentFaint = palette.muted,
    glow = Color.Transparent
)

internal fun prismHeroContent(palette: DerbisPalette): Color = when {
    palette.cyan.luminance() > PrismHeroLightAccentLuminance -> Color.Black
    else -> Color.White
}

private const val PrismHeroLightAccentLuminance = 0.5f
