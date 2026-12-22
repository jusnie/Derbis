package com.yasuda.derbis.ui.theme

import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import com.yasuda.derbis.ui.LocalAnimationsEnabled
import androidx.graphics.shapes.RoundedPolygon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yasuda.derbis.domain.DerbisSkin
import com.yasuda.derbis.ui.i18n.DerbisPrismStrings
import com.yasuda.derbis.ui.i18n.DerbisSkinStrings
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings

internal fun DerbisSkin.displayName(): String = when (this) {
    DerbisSkin.Default -> "Derbis Default"
    DerbisSkin.Pixel -> PixelPalette.label
    DerbisSkin.LiquidGlass -> "Liquid Glass"

    DerbisSkin.SpotifyStyle -> "Spotify Style"
    DerbisSkin.AppleMusicStyle -> "Apple Music Style"
    DerbisSkin.TidalStyle -> "TIDAL Style"
    DerbisSkin.YouTubeMusicStyle -> "YouTube Music Style"
}

@Composable
internal fun skinBodyFor(skin: DerbisSkin, code: String): String {
    val copy = DerbisSkinStrings.forCode(code)
    return when (skin) {
        DerbisSkin.Default -> copy.defaultBody
        DerbisSkin.Pixel -> copy.pixelBody
        DerbisSkin.LiquidGlass -> DerbisPrismStrings.forCode(code).body

        DerbisSkin.SpotifyStyle -> DerbisPrismStrings.forCode(code).spotifyBody
        DerbisSkin.AppleMusicStyle -> DerbisPrismStrings.forCode(code).appleMusicBody
        DerbisSkin.TidalStyle -> "Minimal dark player deck with a high-contrast, editorial playback stage."
        DerbisSkin.YouTubeMusicStyle -> DerbisPrismStrings.forCode(code).youTubeMusicBody
    }
}

@Composable
internal fun SkinSelector(selected: DerbisSkin, onSelect: (DerbisSkin) -> Unit) {
    val code = LocalDerbisStrings.current.code
    val body = skinBodyFor(selected, code)
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        SkinStage(selected)
        Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                selected.displayName(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SkinCarousel(selected, onSelect)
        if (selected != DerbisSkin.Default) {
            SkinManagedNotice { onSelect(DerbisSkin.Default) }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SkinStage(skin: DerbisSkin) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val animations = LocalAnimationsEnabled.current
    val spin = if (animations) {
        rememberInfiniteTransition(label = "skin-stage-spin").animateFloat(
            initialValue = 0f, targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(SKIN_STAGE_SPIN_MS, easing = LinearEasing)),
            label = "skin-stage-rotation"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    Box(
        Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(40.dp)).background(scheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = skin,
            transitionSpec = {
                fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec(), initialScale = 0.72f) togetherWith
                    fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 1.12f)
            },
            label = "skin-stage"
        ) { shown ->
            val accent = skinAccent(shown, scheme.primary)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(300.dp)
                        .graphicsLayer { rotationZ = spin.value }
                        .background(accent.copy(alpha = 0.92f), skinStagePolygon(shown).toShape())
                )
                Box(
                    Modifier.align(Alignment.TopStart).padding(22.dp).size(44.dp)
                        .graphicsLayer { rotationZ = -spin.value * 2f }
                        .background(scheme.tertiaryContainer, MaterialShapes.Clover4Leaf.toShape())
                )
                Box(
                    Modifier.align(Alignment.BottomEnd).padding(26.dp).size(30.dp)
                        .background(scheme.secondaryContainer, MaterialShapes.Cookie4Sided.toShape())
                )
                SkinPhonePreview(
                    shown, 20.dp,
                    Modifier.width(150.dp).aspectRatio(0.56f)
                        .graphicsLayer { rotationZ = -6f }
                        .shadow(28.dp, RoundedCornerShape(20.dp), clip = false)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SkinCarousel(selected: DerbisSkin, onSelect: (DerbisSkin) -> Unit) {
    val skins = DerbisSkin.entries
    val scheme = MaterialTheme.colorScheme
    val state = rememberCarouselState(initialItem = skins.indexOf(selected).coerceAtLeast(0)) { skins.size }
    HorizontalMultiBrowseCarousel(
        state = state,
        preferredItemWidth = 136.dp,
        itemSpacing = 8.dp,
        modifier = Modifier.fillMaxWidth().height(210.dp).selectableGroup()
    ) { index ->
        val skin = skins[index]
        val active = skin == selected
        Box(
            Modifier.fillMaxSize().maskClip(MaterialTheme.shapes.extraLarge)
                .selectable(selected = active, role = Role.RadioButton, onClick = { onSelect(skin) })
        ) {
            SkinPhonePreview(skin, 0.dp, Modifier.fillMaxSize())
            Box(
                Modifier.align(Alignment.BottomStart).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))))
                    .padding(start = 14.dp, end = 14.dp, top = 28.dp, bottom = 14.dp)
            ) {
                Text(skin.displayName(), style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (active) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(10.dp).size(32.dp).background(scheme.primary, MaterialShapes.Cookie9Sided.toShape()),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Check, null, tint = scheme.onPrimary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

private const val SKIN_STAGE_SPIN_MS = 36_000

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun skinStagePolygon(skin: DerbisSkin): RoundedPolygon = when (skin) {
    DerbisSkin.Default -> MaterialShapes.Cookie9Sided
    DerbisSkin.Pixel -> MaterialShapes.Sunny
    DerbisSkin.LiquidGlass -> MaterialShapes.Clover4Leaf

    DerbisSkin.SpotifyStyle -> MaterialShapes.Cookie12Sided
    DerbisSkin.AppleMusicStyle -> MaterialShapes.Pill
    DerbisSkin.TidalStyle -> MaterialShapes.Square
    DerbisSkin.YouTubeMusicStyle -> MaterialShapes.Circle
}

private fun skinAccent(skin: DerbisSkin, primary: Color): Color =
    if (skin == DerbisSkin.Default) primary else skinPreviewPalette(skin).cyan

@Composable
internal fun SkinManagedNotice(onUseDefault: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            DerbisSkinStrings.managedForCode(LocalDerbisStrings.current.code, DerbisSkinLabel),
            style = MaterialTheme.typography.bodyMedium,
            color = DerbisMuted
        )
        if (onUseDefault != null) {
            TextButton(onClick = onUseDefault) { Text("Derbis Default") }
        }
    }
}

@Composable
internal fun SkinPhonePreview(skin: DerbisSkin, corner: Dp, modifier: Modifier) {
    val palette = skinPreviewPalette(skin)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val frame = CornerRadius(corner.toPx())
        drawRoundRect(palette.black, cornerRadius = frame)
        drawSkinPreviewWash(skin, palette, frame)
        when (skin) {

            DerbisSkin.SpotifyStyle -> spotifyPreview(palette, w, h)
            DerbisSkin.AppleMusicStyle -> appleMusicPreview(palette, w, h)
            DerbisSkin.TidalStyle -> tidalPreview(palette, w, h)
            DerbisSkin.YouTubeMusicStyle -> youTubeMusicPreview(palette, w, h)
            else -> playerPreview(skin, palette, w, h)
        }
    }
}

private fun DrawScope.playerPreview(skin: DerbisSkin, palette: DerbisPalette, w: Float, h: Float) {
    val pixel = skin == DerbisSkin.Pixel
    val liquidGlass = skin == DerbisSkin.LiquidGlass
    val pad = w * 0.08f
    val gap = w * 0.04f
    val cardCorner = CornerRadius(if (pixel) 0f else if (liquidGlass) 10.dp.toPx() else 4.dp.toPx())
    val cardFill = if (liquidGlass) Color.White.copy(alpha = 0.14f) else palette.panel

    previewLine(palette.text, pad, h * 0.08f, w * 0.36f, 4.dp.toPx())
    drawCircle(palette.cyan, 3.dp.toPx(), Offset(w - pad - 3.dp.toPx(), h * 0.08f))

    val chipW = (w - pad * 2 - gap * 2) / 3f
    repeat(3) { i ->
        val x = pad + i * (chipW + gap)
        drawRoundRect(
            color = if (i == 0) palette.cyan else cardFill,
            topLeft = Offset(x, h * 0.13f),
            size = Size(chipW, h * 0.042f),
            cornerRadius = CornerRadius(if (pixel) 0f else h * 0.021f)
        )
    }

    val heroW = w - pad * 2
    val heroH = h * 0.24f
    drawRoundRect(skinPreviewArtBrush(skin, palette), Offset(pad, h * 0.20f), Size(heroW, heroH), cardCorner)
    if (pixel) {
        drawRect(palette.outline, Offset(pad, h * 0.20f), Size(heroW, heroH), style = Stroke(1.2.dp.toPx()))
    } else if (liquidGlass) {
        drawRoundRect(Color.White.copy(alpha = 0.28f), Offset(pad, h * 0.20f), Size(heroW, heroH), cardCorner, style = Stroke(0.8.dp.toPx()))
    }
    previewLine(Color.White, pad + 6.dp.toPx(), h * 0.20f + heroH - 12.dp.toPx(), heroW * 0.55f, 2.5.dp.toPx())

    previewLine(palette.text, pad, h * 0.48f, w * 0.40f, 2.6.dp.toPx())
    val tile = (w - pad * 2 - gap) / 2f
    repeat(2) { i ->
        val x = pad + i * (tile + gap)
        drawRoundRect(cardFill, Offset(x, h * 0.52f), Size(tile, tile * 0.88f), cardCorner)
        if (pixel) {
            drawRect(palette.outline, Offset(x, h * 0.52f), Size(tile, tile * 0.88f), style = Stroke(1.dp.toPx()))
        }
        previewLine(palette.muted, x + 4.dp.toPx(), h * 0.52f + tile * 0.88f + 5.dp.toPx(), tile * 0.7f, 1.8.dp.toPx())
    }

    val miniTop = h * 0.77f
    val miniH = h * 0.075f
    val miniCorner = CornerRadius(if (pixel) 0f else if (liquidGlass) miniH / 2f else 8.dp.toPx())
    drawRoundRect(
        color = if (liquidGlass) Color.White.copy(alpha = 0.20f) else palette.panelSoft,
        topLeft = Offset(pad, miniTop),
        size = Size(w - pad * 2, miniH),
        cornerRadius = miniCorner
    )
    drawRoundRect(palette.cyan, Offset(pad + 5.dp.toPx(), miniTop + 4.dp.toPx()), Size(miniH - 8.dp.toPx(), miniH - 8.dp.toPx()), CornerRadius(if (pixel) 0f else 3.dp.toPx()))
    previewLine(palette.text, pad + miniH + 2.dp.toPx(), miniTop + miniH * 0.38f, w * 0.34f, 2.dp.toPx())
    previewLine(palette.muted, pad + miniH + 2.dp.toPx(), miniTop + miniH * 0.68f, w * 0.22f, 1.5.dp.toPx())

    val navTop = h * 0.88f
    val navWidth = w - pad * 1.4f
    val navH = h * 0.07f
    drawRoundRect(
        if (liquidGlass) Color.White.copy(alpha = 0.16f) else palette.panel,
        Offset(pad * 0.7f, navTop),
        Size(navWidth, navH),
        CornerRadius(if (pixel) 0f else navH / 2f)
    )
    repeat(4) { index ->
        val x = pad * 0.7f + navWidth * (index + 0.5f) / 4f
        drawCircle(if (index == 0) palette.cyan else palette.muted.copy(alpha = 0.6f), 2.dp.toPx(), Offset(x, navTop + navH / 2f))
    }
}

private fun DrawScope.previewLine(color: Color, x: Float, y: Float, length: Float, width: Float) =
    drawLine(color, Offset(x, y), Offset(x + length, y), width, cap = StrokeCap.Round)

private fun DrawScope.previewPlayButton(skin: DerbisSkin, palette: DerbisPalette, center: Offset, radius: Float) {
    when (skin) {
        DerbisSkin.Pixel -> drawRoundRect(palette.panelSoft, center - Offset(radius, radius), Size(radius * 2, radius * 2), CornerRadius(2.dp.toPx()))
        DerbisSkin.LiquidGlass -> {
            drawCircle(Color.White.copy(alpha = 0.28f), radius, center)
            drawCircle(Color.White.copy(alpha = 0.72f), radius, center, style = Stroke(1.dp.toPx()))
        }
        DerbisSkin.Default -> drawRoundRect(palette.cyan, center - Offset(radius, radius), Size(radius * 2, radius * 2), CornerRadius(radius * 0.6f))

        DerbisSkin.SpotifyStyle -> drawCircle(palette.cyan, radius, center)
        DerbisSkin.AppleMusicStyle -> drawCircle(palette.panel, radius, center)
        DerbisSkin.TidalStyle -> drawRect(palette.cyan, topLeft = center - androidx.compose.ui.geometry.Offset(radius * 0.65f, radius * 0.65f), size = androidx.compose.ui.geometry.Size(radius * 1.3f, radius * 1.3f))
        DerbisSkin.YouTubeMusicStyle -> drawCircle(YouTubeMusicDesign.red, radius, center)
    }
    val glyph = Path().apply {
        moveTo(center.x - radius * 0.32f, center.y - radius * 0.45f)
        lineTo(center.x + radius * 0.48f, center.y)
        lineTo(center.x - radius * 0.32f, center.y + radius * 0.45f)
        close()
    }
    val glyphColor = when (skin) {
        DerbisSkin.Pixel -> palette.cyan
        DerbisSkin.LiquidGlass -> Color.White
        DerbisSkin.Default -> Color.White

        DerbisSkin.SpotifyStyle -> Color.Black
        DerbisSkin.AppleMusicStyle -> palette.text
        DerbisSkin.TidalStyle -> palette.cyan
        DerbisSkin.YouTubeMusicStyle -> Color.White
    }
    drawPath(glyph, glyphColor, style = if (skin == DerbisSkin.Pixel) Stroke(1.2.dp.toPx()) else Fill)
}

private fun DrawScope.spotifyPreview(palette: DerbisPalette, w: Float, h: Float) {
    val pad = w * 0.08f
    val gap = w * 0.04f
    drawRect(Brush.verticalGradient(listOf(Color(0xFF3A2A58), palette.black), endY = h * 0.42f), Offset.Zero, Size(w, h * 0.42f))
    repeat(3) { index ->
        val x = pad + index * (w * 0.22f + gap * 0.5f)
        drawRoundRect(if (index == 0) palette.cyan else palette.panelSoft, Offset(x, h * 0.07f), Size(w * 0.22f, h * 0.035f), CornerRadius(h * 0.0175f))
    }
    val tileW = (w - pad * 2 - gap) / 2
    val tileH = h * 0.06f
    repeat(6) { index ->
        val x = pad + index % 2 * (tileW + gap)
        val y = h * 0.14f + index / 2 * (tileH + gap * 0.6f)
        drawRoundRect(Color.White.copy(alpha = 0.1f), Offset(x, y), Size(tileW, tileH), CornerRadius(2.dp.toPx()))
        drawRect(Brush.linearGradient(listOf(palette.panelSoft, Color(0xFF535353))), Offset(x, y), Size(tileH, tileH))
    }
    previewLine(palette.text, pad, h * 0.44f, w * 0.5f, 3.dp.toPx())
    val card = (w - pad * 2 - gap) / 2.2f
    repeat(3) { index ->
        drawRoundRect(Brush.linearGradient(listOf(palette.panelSoft, palette.panel)), Offset(pad + index * (card + gap), h * 0.48f), Size(card, card), CornerRadius(2.dp.toPx()))
    }
    previewLine(palette.muted, pad, h * 0.48f + card + h * 0.035f, card * 0.8f, 2.dp.toPx())
    drawRoundRect(Color(0xFF3B2D4F), Offset(pad * 0.5f, h * 0.8f), Size(w - pad, h * 0.065f), CornerRadius(3.dp.toPx()))
    drawRoundRect(palette.panelSoft, Offset(pad, h * 0.81f), Size(h * 0.045f, h * 0.045f), CornerRadius(1.dp.toPx()))
    previewLine(palette.text, pad * 1.4f + h * 0.045f, h * 0.825f, w * 0.34f, 2.dp.toPx())
    previewLine(palette.text, pad * 0.9f, h * 0.862f, w * 0.42f, 1.dp.toPx())
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = h * 0.86f, endY = h), Offset(0f, h * 0.86f), Size(w, h * 0.14f))
    repeat(4) { index ->
        drawCircle(if (index == 0) palette.text else palette.muted.copy(alpha = 0.7f), 2.dp.toPx(), Offset(w * (index + 0.5f) / 4f, h * 0.935f))
    }
}

private fun DrawScope.youTubeMusicPreview(palette: DerbisPalette, w: Float, h: Float) {
    val pad = w * 0.06f
    drawRect(Brush.verticalGradient(listOf(Color(0xFF3A2A4A), palette.black), endY = h * 0.32f), size = Size(w, h * 0.32f))
    drawCircle(YouTubeMusicDesign.red, 4.dp.toPx(), Offset(pad + 4.dp.toPx(), h * 0.07f))
    previewLine(palette.text, pad + 11.dp.toPx(), h * 0.07f - 1.5.dp.toPx(), w * 0.2f, 3.dp.toPx())
    repeat(3) { index -> drawRoundRect(YouTubeMusicDesign.chipFill, Offset(pad + index * w * 0.27f, h * 0.11f), Size(w * 0.24f, h * 0.035f), CornerRadius(2.dp.toPx())) }
    previewLine(palette.text, pad, h * 0.18f, w * 0.38f, 3.5.dp.toPx())
    repeat(4) { index ->
        val y = h * 0.21f + index * h * 0.065f
        drawRect(palette.panelSoft, Offset(pad, y), Size(h * 0.05f, h * 0.05f))
        previewLine(palette.text, pad + h * 0.065f, y + h * 0.014f, w * 0.4f, 1.8.dp.toPx())
        previewLine(palette.muted, pad + h * 0.065f, y + h * 0.034f, w * 0.3f, 1.2.dp.toPx())
    }
    previewLine(palette.text, pad, h * 0.5f, w * 0.34f, 3.dp.toPx())
    repeat(3) { index -> drawRoundRect(palette.panelSoft, Offset(pad + index * w * 0.36f, h * 0.53f), Size(w * 0.32f, w * 0.32f), CornerRadius(1.dp.toPx())) }
    val miniTop = h * 0.8f
    drawRect(YouTubeMusicDesign.miniPlayer, Offset(0f, miniTop), Size(w, h * 0.06f))
    drawRect(palette.panelSoft, Offset(pad, miniTop + h * 0.01f), Size(h * 0.04f, h * 0.04f))
    drawRect(Color.White, Offset(0f, miniTop + h * 0.06f - 1.dp.toPx()), Size(w * 0.4f, 1.dp.toPx()))
    repeat(3) { index ->
        val x = w * (index + 0.5f) / 3f
        drawCircle(if (index == 0) Color.White else palette.muted, 2.6.dp.toPx(), Offset(x, h * 0.9f))
        previewLine(if (index == 0) Color.White else palette.muted, x - w * 0.05f, h * 0.925f, w * 0.1f, 1.dp.toPx())
    }
}

private fun DrawScope.tidalPreview(palette: DerbisPalette, w: Float, h: Float) {
    val pad = w * 0.08f
    val gap = w * 0.04f
    previewLine(palette.text, pad, h * 0.08f, w * 0.30f, 4.dp.toPx())
    drawCircle(Color(0xFFFA2E3D), 2.5.dp.toPx(), Offset(w - pad - 3.dp.toPx(), h * 0.08f))

    val cardW = (w - pad * 2 - gap) / 2f
    repeat(2) { i ->
        val x = pad + i * (cardW + gap)
        drawRoundRect(palette.panel, Offset(x, h * 0.14f), Size(cardW, cardW), CornerRadius(4.dp.toPx()))
        previewLine(palette.text, x + 2.dp.toPx(), h * 0.14f + cardW + 5.dp.toPx(), cardW * 0.72f, 2.dp.toPx())
    }

    val rowsTop = h * 0.46f
    previewLine(palette.text, pad, rowsTop, w * 0.36f, 2.5.dp.toPx())
    repeat(3) { i ->
        val y = rowsTop + h * 0.035f + i * h * 0.07f
        drawRoundRect(palette.panelSoft, Offset(pad, y), Size(h * 0.05f, h * 0.05f), CornerRadius(3.dp.toPx()))
        previewLine(palette.text, pad + h * 0.065f, y + h * 0.015f, w * 0.42f, 1.8.dp.toPx())
        previewLine(palette.muted, pad + h * 0.065f, y + h * 0.035f, w * 0.28f, 1.2.dp.toPx())
    }

    val miniTop = h * 0.77f
    val miniH = h * 0.072f
    drawRoundRect(palette.panel, Offset(pad * 1.1f, miniTop), Size(w - pad * 2.2f, miniH), CornerRadius(miniH / 2f))
    drawCircle(palette.text, miniH * 0.34f, Offset(pad * 1.1f + miniH * 0.5f, miniTop + miniH / 2f))
    previewLine(palette.text, pad * 1.1f + miniH + 2.dp.toPx(), miniTop + miniH * 0.42f, w * 0.32f, 1.8.dp.toPx())

    val navTop = h * 0.88f
    val navH = h * 0.068f
    drawRoundRect(palette.panel, Offset(pad * 1.1f, navTop), Size(w - pad * 2.2f, navH), CornerRadius(navH / 2f))
    repeat(4) { i ->
        val x = pad * 1.1f + (w - pad * 2.2f) * (i + 0.5f) / 4f
        if (i == 0) {
            drawRoundRect(Color(0xFF333333), Offset(x - 8.dp.toPx(), navTop + 3.dp.toPx()), Size(16.dp.toPx(), navH - 6.dp.toPx()), CornerRadius(6.dp.toPx()))
        }
        drawCircle(if (i == 0) Color.White else palette.muted, 2.dp.toPx(), Offset(x, navTop + navH / 2f))
    }
}

private fun DrawScope.appleMusicPreview(palette: DerbisPalette, w: Float, h: Float) {
    val pad = w * 0.07f
    val gap = w * 0.04f
    previewLine(palette.text, pad, h * 0.075f, w * 0.34f, 5.dp.toPx())
    previewLine(palette.outline, pad, h * 0.11f, w - pad * 2, 0.5.dp.toPx())
    val heroW = w - pad - gap - w * 0.1f
    previewLine(palette.muted, pad, h * 0.14f, w * 0.2f, 1.5.dp.toPx())
    previewLine(palette.text, pad, h * 0.165f, w * 0.5f, 2.5.dp.toPx())
    drawRoundRect(Brush.linearGradient(listOf(palette.cyan, Color(0xFF8E2DE2))), Offset(pad, h * 0.2f), Size(heroW, heroW / 1.5f), CornerRadius(4.dp.toPx()))
    drawRoundRect(palette.panelSoft, Offset(pad + heroW + gap, h * 0.2f), Size(w, heroW / 1.5f), CornerRadius(4.dp.toPx()))
    val rowsTop = h * 0.2f + heroW / 1.5f + h * 0.05f
    previewLine(palette.text, pad, rowsTop, w * 0.42f, 3.dp.toPx())
    repeat(3) { index ->
        val y = rowsTop + h * 0.03f + index * h * 0.06f
        drawRoundRect(palette.panelSoft, Offset(pad, y), Size(h * 0.045f, h * 0.045f), CornerRadius(1.5.dp.toPx()))
        previewLine(palette.text, pad + h * 0.06f, y + h * 0.014f, w * 0.38f, 1.8.dp.toPx())
        previewLine(palette.muted, pad + h * 0.06f, y + h * 0.032f, w * 0.26f, 1.2.dp.toPx())
    }
    val miniTop = h * 0.79f
    drawRoundRect(palette.panel, Offset(pad, miniTop), Size(w - pad * 2, h * 0.045f), CornerRadius(h * 0.0225f))
    drawRoundRect(palette.panelSoft, Offset(pad * 1.6f, miniTop + h * 0.0085f), Size(h * 0.028f, h * 0.028f), CornerRadius(1.dp.toPx()))
    val navTop = h * 0.85f
    drawRoundRect(palette.panel, Offset(pad, navTop), Size(w - pad * 2, h * 0.075f), CornerRadius(h * 0.0375f))
    repeat(5) { index ->
        val x = pad + (w - pad * 2) * (index + 0.5f) / 5f
        drawCircle(if (index == 1) palette.cyan else palette.muted, 2.2.dp.toPx(), Offset(x, navTop + h * 0.03f))
    }
}

private fun skinPreviewPalette(skin: DerbisSkin): DerbisPalette = when (skin) {
    DerbisSkin.Pixel -> PixelPalette
    DerbisSkin.LiquidGlass -> prismPalette()

    DerbisSkin.SpotifyStyle -> spotifyPalette()
    DerbisSkin.AppleMusicStyle -> appleMusicPalette(systemDark = true)
    DerbisSkin.TidalStyle -> tidalPalette()
    DerbisSkin.YouTubeMusicStyle -> youTubeMusicPalette()
    DerbisSkin.Default -> DerbisThemes.cosmic
}

private fun skinPreviewArtBrush(skin: DerbisSkin, palette: DerbisPalette): Brush = when (skin) {
    DerbisSkin.Pixel -> Brush.linearGradient(listOf(palette.panelSoft, palette.panel))
    DerbisSkin.LiquidGlass -> Brush.linearGradient(listOf(Color(0xFF141620), Color(0xFF07080E)))
    DerbisSkin.Default -> Brush.linearGradient(listOf(Color(0xFFFA2E47), Color(0xFF1A1A1E)))

    DerbisSkin.SpotifyStyle -> Brush.linearGradient(listOf(palette.panelSoft, palette.panel))
    DerbisSkin.AppleMusicStyle -> Brush.linearGradient(listOf(Color(0xFF377AFF), Color(0xFF0D1424)))
    DerbisSkin.TidalStyle -> Brush.linearGradient(listOf(TidalDesign.black, palette.panelSoft))
    DerbisSkin.YouTubeMusicStyle -> Brush.linearGradient(listOf(Color(0xFF7B1F3A), palette.panelSoft))
}

private fun DrawScope.drawSkinPreviewWash(skin: DerbisSkin, palette: DerbisPalette, frame: CornerRadius) {
    when (skin) {
        DerbisSkin.LiquidGlass -> drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), palette.black), endY = size.height * 0.6f), cornerRadius = frame)
        DerbisSkin.Default -> drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFA2E47).copy(alpha = 0.22f), Color.Black), endY = size.height * 0.65f), cornerRadius = frame)
        DerbisSkin.AppleMusicStyle -> drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF377AFF).copy(alpha = 0.26f), Color.Black), endY = size.height * 0.65f), cornerRadius = frame)
        DerbisSkin.Pixel, DerbisSkin.SpotifyStyle, DerbisSkin.TidalStyle, DerbisSkin.YouTubeMusicStyle -> Unit
    }
}
