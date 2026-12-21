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
    val surface = Color(0xFF121215)
    val elevated = Color(0xFF1C1C20)
    val divider = Color(0xFF26262B)
    val white = Color(0xFFFFFFFF)
    val muted = Color(0xFF9898A0)
    val accent = Color(0xFF00FFFF)
    val gold = Color(0xFFFFD43B)

    val cornerSmall = 4.dp
    val corner = 8.dp
    val navHeight = 60.dp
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
    panelSoft = Color(0xFF28282E),
    cyan = TidalDesign.white,
    blue = TidalDesign.accent,
    violet = TidalDesign.white,
    pink = TidalDesign.accent,
    orange = TidalDesign.gold,
    text = TidalDesign.white,
    muted = TidalDesign.muted,
    outline = TidalDesign.divider
)

@Composable
internal fun TidalThemeEffect() {
    SideEffect { DerbisThemeController.applyPrism(tidalPalette()) }
}
