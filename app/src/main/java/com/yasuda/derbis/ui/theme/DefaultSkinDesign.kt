package com.yasuda.derbis.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

internal val DerbisIsDefaultSkin: Boolean get() = !DerbisSkinManagesLayout

internal object DefaultSkinDesign {
    val surface = Color(0xFF080808)
    val favorite = Color(0xFF3ACBDA)
    val modeActive = Color(0xFFFFEC57)
    val modeActiveContainer = Color(0xFFFFDE05)
    val cast = Color(0xFFFFD214)

    val gutter = 15.dp
    val corner = 4.dp
    val coverShape: Shape = RoundedCornerShape(corner)
    val playShape: Shape = RoundedCornerShape(percent = 30)
    val shuffleShape: Shape = RoundedCornerShape(percent = 25)
}
