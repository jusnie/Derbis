package com.yasuda.derbis.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yasuda.derbis.ui.theme.AppleMusicDesign
import com.yasuda.derbis.ui.theme.DerbisActivePalette

/** Page-only styling. Never use in player/, Queue, lyrics, or the global Apple theme.
 * Visual reference: nakuldevmv/Apple-Music-Clone at c7aec978.
 * Independently implemented in Compose; no Flutter source or bundled media imported.
 */
internal object AppleMusicSkinDesign {
    val font = androidx.compose.ui.text.font.FontFamily.Default
    val navigationAccent = Color(0xFFFF1100)
    val actionAccent = Color(0xFFF44336)
    val accent = Color(0xFFF92D48)
    val gutter = 15.dp
    val sectionGap = 20.dp
    val artworkShape = RoundedCornerShape(10.dp)
    val featureShape = RoundedCornerShape(15.dp)
    val actionShape = RoundedCornerShape(10.dp)
    val searchShape = RoundedCornerShape(12.dp)
    val searchFill: Color get() = if (DerbisActivePalette.isLight) AppleMusicDesign.raised else Color(0xFF1F1F1F)
    val inactiveTab = Color(0xFF8E8E93)
    fun cardWidth(viewport: Dp): Dp = 170.dp.coerceAtMost(viewport - 30.dp)
    fun featureWidth(viewport: Dp): Dp = 250.dp.coerceAtMost(viewport - 30.dp)
}
