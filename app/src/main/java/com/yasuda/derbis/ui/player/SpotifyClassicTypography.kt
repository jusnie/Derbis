package com.yasuda.derbis.ui.player

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.yasuda.derbis.R

// Same locally bundled Poppins Medium face as SimpMusic Classic. Scoped to the player;
// never replace the Spotify skin's typography in settings, home or other skins.
private val ClassicPoppins = FontFamily(Font(R.font.spotify_classic_poppins_medium))

@Composable
internal fun SpotifyClassicTypography(content: @Composable () -> Unit) {
    val base = MaterialTheme.typography
    MaterialTheme(typography = base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = ClassicPoppins),
        displayMedium = base.displayMedium.copy(fontFamily = ClassicPoppins),
        displaySmall = base.displaySmall.copy(fontFamily = ClassicPoppins),
        headlineLarge = base.headlineLarge.copy(fontFamily = ClassicPoppins),
        headlineMedium = base.headlineMedium.copy(fontFamily = ClassicPoppins),
        headlineSmall = base.headlineSmall.copy(fontFamily = ClassicPoppins),
        titleLarge = base.titleLarge.copy(fontFamily = ClassicPoppins),
        titleMedium = base.titleMedium.copy(fontFamily = ClassicPoppins),
        titleSmall = base.titleSmall.copy(fontFamily = ClassicPoppins),
        bodyLarge = base.bodyLarge.copy(fontFamily = ClassicPoppins),
        bodyMedium = base.bodyMedium.copy(fontFamily = ClassicPoppins),
        bodySmall = base.bodySmall.copy(fontFamily = ClassicPoppins),
        labelLarge = base.labelLarge.copy(fontFamily = ClassicPoppins),
        labelMedium = base.labelMedium.copy(fontFamily = ClassicPoppins),
        labelSmall = base.labelSmall.copy(fontFamily = ClassicPoppins)
    ), content = content)
}
