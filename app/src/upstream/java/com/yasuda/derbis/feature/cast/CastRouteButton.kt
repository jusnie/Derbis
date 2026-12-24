@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.yasuda.derbis.feature.cast

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.cast.MediaRouteButton as Media3RouteButton
import com.yasuda.derbis.ui.theme.DerbisIsPixel
import com.yasuda.derbis.ui.theme.PixelDesign
import com.yasuda.derbis.ui.theme.PixelPalette

/**
 * The Cast action, drawn as the glyph alone.
 *
 * It used to sit in a glass circle - a fill plus a hairline ring - which put a second, smaller
 * circle next to the player's round glass buttons and, over artwork, read as a ring pasted onto
 * the cover. The player's rule is no light edges or rings on artwork, so the button keeps its
 * size and its touch target and drops the chrome: the icon is the whole control.
 */
@Composable
fun CastRouteButton(
    modifier: Modifier = Modifier,
    tint: Color = Color.White.copy(alpha = 0.86f),
    /**
     * Optional replacement glyph. Skins with their own icon family (Derbis Default) pass theirs
     * so the control matches the icons beside it instead of importing Material's cast shape.
     */
    icon: ImageVector? = null,
    /**
     * Explicit glyph size inside the control. Left null the glyph fills the button less 4dp of
     * padding, which is right for a bare icon but far too heavy when the button sits in a glass
     * chip next to 22dp icons - it filled the chip and dwarfed its neighbour.
     */
    iconSize: Dp? = null
) {
    if (!CastRuntimeInitializer.available) return
    val pixel = DerbisIsPixel

    Box(
        modifier = modifier.then(
            if (pixel) {
                Modifier
                    .background(PixelPalette.panel, RectangleShape)
                    .border(PixelDesign.border, PixelPalette.outline, RectangleShape)
            } else Modifier
        ),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (pixel) PixelPalette.text else tint
        ) {
            // Media3's route button draws its glyph through a platform view, which rasterizes it
            // and leaves visibly rough edges at player sizes. The icon is now drawn as a Compose
            // vector, which stays smooth, and the real Media3 button sits invisible on top purely
            // to keep the route-chooser behaviour and accessibility wiring.
            Icon(
                imageVector = icon ?: Icons.Rounded.Cast,
                contentDescription = null,
                tint = LocalContentColor.current,
                modifier = if (iconSize != null) {
                    Modifier.size(iconSize)
                } else {
                    Modifier
                        .fillMaxSize()
                        .padding(if (pixel) 6.dp else 4.dp)
                }
            )
            Media3RouteButton(
                modifier = Modifier
                    .matchParentSize()
                    .padding(4.dp)
                    .alpha(0f)
            )
        }
    }
}
