package com.yasuda.derbis.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.materialkolor.hct.Hct

internal const val TidalPaletteId = "derbis_tidal_style"
val DerbisIsTidal: Boolean get() = DerbisActivePalette.id == TidalPaletteId

internal object TidalDesign {
    val black = Color(0xFF000000)
    val surface = Color(0xFF121212)
    val elevated = Color(0xFF1C1C1C)
    val surfaceHigh = Color(0xFF2E2E2E)
    val divider = Color(0xFF52545C)
    val white = Color(0xFFFFFFFF)
    val muted = Color(0xFFBABDBD)
    val accent = Color(0xFFFFFFFF)
    val highlight = Color(0xFFFA2E3D)
    val gold = Color(0xFFFFD43B)

    val cornerSmall = 8.dp
    val corner = 8.dp
    val navHeight = 60.dp
    val miniHeight = 60.dp
    val coverShape: Shape = RoundedCornerShape(cornerSmall)
    val cardShape: Shape = RoundedCornerShape(corner)

    fun miniSurface(seed: Color): Color = toned(seed, 22.0, 14.0)

    fun heroSurface(seed: Color): Color = toned(seed, 42.0, 26.0)

    private fun toned(seed: Color, maxChroma: Double, tone: Double): Color {
        val source = Hct.fromInt(seed.toArgb())
        return Color(Hct.from(source.hue, source.chroma.coerceAtMost(maxChroma), tone).toInt())
    }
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
    panelSoft = TidalDesign.surfaceHigh,
    cyan = TidalDesign.white,
    blue = TidalDesign.white,
    violet = TidalDesign.highlight,
    pink = TidalDesign.highlight,
    orange = TidalDesign.gold,
    text = TidalDesign.white,
    muted = TidalDesign.muted,
    outline = TidalDesign.divider
)

@Composable
internal fun TidalThemeEffect() {
    SideEffect { DerbisThemeController.applyPrism(tidalPalette()) }
}
