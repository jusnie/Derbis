package com.yasuda.derbis.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val DerbisIsDefaultSkin: Boolean get() = !DerbisSkinManagesLayout

internal object DefaultSkinDesign {
    val surface = Color(0xFF080808)
    val favorite = Color(0xFF3ACBDA)
    val modeActive = Color(0xFFFFEC57)
    val modeActiveContainer = Color(0xFFFFDE05)
    // The cast action used to carry its own hard-coded yellow here. That contradicted the spec's
    // rule for this skin (theme.color.now.playing.style = disabled, theme.color.np.surface =
    // false), under which now-playing chrome follows the artwork accent rather than a theme
    // colour, so the glyph now inherits white while idle and the artwork accent while connected.

    val gutter = 15.dp
    val corner = 4.dp
    val coverShape: Shape = RoundedCornerShape(corner)
    val playShape: Shape = RoundedCornerShape(percent = 30)
    val shuffleShape: Shape = RoundedCornerShape(percent = 25)
}

private fun TextStyle.defaultSkinType(
    size: TextUnit,
    weight: FontWeight,
    lineHeight: TextUnit,
    tracking: TextUnit = 0.sp
): TextStyle = copy(fontSize = size, fontWeight = weight, lineHeight = lineHeight, letterSpacing = tracking)

/**
 * The Default skin's San Francisco typography, per the ported style JSON
 * (typography = System, typography.custom = "San Francisco"). SF Pro itself cannot ship
 * with Derbis, so this rides the app's legal SF-style face (Inter 400-900) the same way
 * the iOS-referenced decks do. The weight ladder mirrors the spec's typography slots:
 * 900 for page titles and micro-labels, 500-600 for player and cover titles, and
 * 300-400 for body copy.
 */
internal val DefaultSkinTypography: Typography = typographyForFamily(AppleMusic13SfProFallbackFont).let { base ->
    base.copy(
        displayLarge = base.displayLarge.defaultSkinType(28.sp, FontWeight.Black, 32.sp, (-0.4).sp),
        displayMedium = base.displayMedium.defaultSkinType(24.sp, FontWeight.Black, 28.sp, (-0.3).sp),
        displaySmall = base.displaySmall.defaultSkinType(22.5.sp, FontWeight.Black, 27.sp, (-0.2).sp),
        headlineLarge = base.headlineLarge.defaultSkinType(21.5.sp, FontWeight.Black, 26.sp, (-0.2).sp),
        headlineMedium = base.headlineMedium.defaultSkinType(17.sp, FontWeight.Black, 22.sp, (-0.1).sp),
        headlineSmall = base.headlineSmall.defaultSkinType(16.sp, FontWeight.SemiBold, 21.sp),
        titleLarge = base.titleLarge.defaultSkinType(20.8.sp, FontWeight.Medium, 25.sp, (-0.2).sp),
        titleMedium = base.titleMedium.defaultSkinType(16.sp, FontWeight.Medium, 21.sp, (-0.1).sp),
        titleSmall = base.titleSmall.defaultSkinType(14.sp, FontWeight.SemiBold, 18.sp),
        bodyLarge = base.bodyLarge.defaultSkinType(15.sp, FontWeight.Medium, 20.sp, (-0.1).sp),
        bodyMedium = base.bodyMedium.defaultSkinType(14.sp, FontWeight.Normal, 18.sp),
        bodySmall = base.bodySmall.defaultSkinType(12.sp, FontWeight.Light, 16.sp),
        labelLarge = base.labelLarge.defaultSkinType(13.5.sp, FontWeight.Medium, 17.sp),
        labelMedium = base.labelMedium.defaultSkinType(11.sp, FontWeight.Black, 14.sp, 0.1.sp),
        labelSmall = base.labelSmall.defaultSkinType(10.5.sp, FontWeight.Normal, 13.sp, 0.1.sp)
    )
}
