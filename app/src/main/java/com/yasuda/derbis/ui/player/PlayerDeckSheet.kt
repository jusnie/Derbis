package com.yasuda.derbis.ui.player

import com.yasuda.derbis.ui.theme.*
import androidx.compose.runtime.getValue
import java.util.Locale
import androidx.compose.foundation.layout.Row
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.FilterQuality
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.yasuda.derbis.data.fullResolutionArtworkUrl
import com.yasuda.derbis.domain.PlayerVisualMode
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.i18n.DerbisStrings
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.i18n.playerDeckShortLabels
import com.yasuda.derbis.ui.theme.DerbisPlayerDesign
import com.yasuda.derbis.ui.i18n.DerbisSkinStrings
import com.yasuda.derbis.ui.theme.DerbisTypeRhythm
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

private val DeckPreviewSelectedCorner = 48.dp
private val DeckPreviewCorner = 28.dp
private const val DeckPreviewAspect = 0.78f

@Composable
internal fun PlayerDeckSheet(
    track: Track,
    artworkUrl: String,
    selected: PlayerVisualMode,
    surfaces: PlayerSurfaceTokens,
    accent: Color,
    animated: Boolean,
    onSelect: (PlayerVisualMode) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalDerbisStrings.current
    PlayerSheetFrame(
        surfaces = surfaces,
        animated = animated,
        onDismiss = onDismiss
    ) {
        if (DerbisSkinManagesLayout) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(DerbisPlayerDesign.Gutter),
                verticalArrangement = Arrangement.spacedBy(DerbisPlayerDesign.SpaceMd)
            ) {
                Text(strings.playerDeck, color = surfaces.content, fontSize = 22.sp, modifier = Modifier.semantics { heading() })
                FilledTonalButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = DerbisPlayerDesign.MinimumTouchTarget).semantics { this.selected = true },
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = surfaces.control, contentColor = surfaces.activeContent)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (com.yasuda.derbis.ui.theme.DerbisIsPixel) "$DerbisSkinLabel · Flow" else DerbisSkinLabel)
                }
                Text(DerbisSkinStrings.managedForCode(strings.code, DerbisSkinLabel), color = surfaces.contentMuted, fontSize = 14.sp)
            }
            return@PlayerSheetFrame
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = DerbisPlayerDesign.SpaceXl),
            verticalArrangement = Arrangement.spacedBy(DerbisPlayerDesign.SpaceMd)
        ) {
            Column(modifier = Modifier.padding(horizontal = DerbisPlayerDesign.Gutter)) {
                Text(
                    text = strings.playerDeck,
                    color = surfaces.content,
                    fontSize = 22.sp,
                    lineHeight = DerbisTypeRhythm.lineHeight(22.sp),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = strings.playerDeckSubtitle,
                    color = surfaces.contentMuted,
                    fontSize = 12.sp,
                    lineHeight = DerbisTypeRhythm.lineHeight(12.sp),
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            PlayerDeckStylePreview(selected, track, artworkUrl, accent, surfaces, animated)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DerbisPlayerDesign.Gutter)
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(DerbisPlayerDesign.SpaceSm)
            ) {
                PlayerDeckOrder.chunked(2).forEach { modes ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(DerbisPlayerDesign.SpaceSm)
                    ) {
                        modes.forEach { mode ->
                            PlayerDeckStyleButton(mode, mode == selected, accent, surfaces, animated,
                                onClick = { onSelect(mode) }, modifier = Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }
            Text(
                text = strings.playerDeckLandscapeNote,
                color = surfaces.contentMuted,
                fontSize = 11.sp,
                lineHeight = DerbisTypeRhythm.lineHeight(11.sp),
                modifier = Modifier.padding(horizontal = DerbisPlayerDesign.Gutter)
            )
        }
    }
}

@Composable
private fun PlayerDeckStylePreview(
    mode: PlayerVisualMode,
    track: Track,
    artworkUrl: String,
    accent: Color,
    surfaces: PlayerSurfaceTokens,
    animated: Boolean
) {
    val strings = LocalDerbisStrings.current
    Row(
        modifier = Modifier
            .padding(horizontal = DerbisPlayerDesign.Gutter)
            .fillMaxWidth()
            .clip(DerbisPlayerDesign.ShapeXl)
            .background(surfaces.controlQuiet)
            .padding(DerbisPlayerDesign.SpaceMd),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DerbisPlayerDesign.SpaceLg)
    ) {
        Crossfade(
            targetState = mode,
            animationSpec = if (animated) DerbisPlayerDesign.standardTween<Float>() else snap(),
            modifier = Modifier.width(124.dp).aspectRatio(DeckPreviewAspect)
                .clip(DerbisPlayerDesign.ShapeMd).background(Color.Black),
            label = "player-deck-preview"
        ) { preview -> PlayerDeckPreview(preview, track, artworkUrl, accent) }
        Column(modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(DerbisPlayerDesign.SpaceSm)) {
            Text(playerDeckLabel(mode, strings), color = surfaces.content, fontSize = 22.sp,
                lineHeight = DerbisTypeRhythm.lineHeight(22.sp), fontWeight = FontWeight.Bold)
            Text(playerDeckHint(mode, strings), color = surfaces.contentMuted, fontSize = 13.sp,
                lineHeight = DerbisTypeRhythm.lineHeight(13.sp))
            if (mode == DefaultPlayerVisualMode) {
                Text(strings.playerDeckDefaultBadge, color = accent, fontSize = 11.sp,
                    lineHeight = DerbisTypeRhythm.lineHeight(11.sp), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PlayerDeckStyleButton(
    mode: PlayerVisualMode,
    selected: Boolean,
    accent: Color,
    surfaces: PlayerSurfaceTokens,
    animated: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val corner by animateDpAsState(
        targetValue = if (selected) DerbisPlayerDesign.CornerLg else DerbisPlayerDesign.CornerSm,
        animationSpec = DerbisPlayerDesign.motion(animated, DerbisPlayerDesign.expressiveSpring()),
        label = "player-deck-choice-shape"
    )
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp).semantics { this.selected = selected },
        shape = RoundedCornerShape(corner),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (selected) accent else surfaces.controlQuiet,
            contentColor = if (selected) surfaces.heroContent else surfaces.content
        ),
        contentPadding = PaddingValues(horizontal = DerbisPlayerDesign.SpaceMd, vertical = DerbisPlayerDesign.SpaceMd)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DerbisPlayerDesign.SpaceSm)) {
            if (selected) Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(playerDeckLabel(mode, LocalDerbisStrings.current), fontSize = 13.sp,
                lineHeight = DerbisTypeRhythm.lineHeight(13.sp), fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center)
        }
    }
}

internal fun playerDeckLabel(mode: PlayerVisualMode, strings: DerbisStrings): String {
    val labels = playerDeckShortLabels(strings.code)
    return when (mode) {
        PlayerVisualMode.CanvasCard -> labels.canvasCard
        PlayerVisualMode.Artwork -> labels.artwork
        PlayerVisualMode.AppleMusic13 -> strings.playerDeckAppleMusic13
        PlayerVisualMode.TidalMusic -> strings.playerDeckTidalMusic
        PlayerVisualMode.Pulse -> labels.pulse
        PlayerVisualMode.Flow -> labels.flow
        PlayerVisualMode.Frost -> labels.frost
        PlayerVisualMode.DerbisOne -> labels.derbisOne
        PlayerVisualMode.Vinyl -> labels.vinyl
    }
}

internal fun playerDeckHint(mode: PlayerVisualMode, strings: DerbisStrings): String = when (mode) {
    PlayerVisualMode.CanvasCard -> strings.playerDeckCardHint
    PlayerVisualMode.Artwork -> strings.playerDeckArtworkHint
    PlayerVisualMode.AppleMusic13 -> strings.playerDeckAppleMusic13Hint
    PlayerVisualMode.TidalMusic -> strings.playerDeckTidalMusicHint
    PlayerVisualMode.Pulse -> strings.playerDeckPulseHint
    PlayerVisualMode.Flow -> strings.playerDeckFlowHint
    PlayerVisualMode.Frost -> strings.playerDeckFrostHint
    PlayerVisualMode.DerbisOne -> strings.playerDeckDerbisOneHint
    PlayerVisualMode.Vinyl -> strings.playerDeckVinylHint
}

@Composable
private fun PlayerDeckPreview(
    mode: PlayerVisualMode,
    track: Track,
    artworkUrl: String,
    accent: Color
) {
    when (mode) {
        // Apple Music 13 owns the stretched, full-bleed stage.
        // Keep these preview assignments aligned with AppleMusicPlayer.
        PlayerVisualMode.CanvasCard -> SleevePreview(track, artworkUrl, accent)
        PlayerVisualMode.Artwork -> CardPreview(track, artworkUrl, accent)
        PlayerVisualMode.AppleMusic13 -> AppleMusic13Preview(track, artworkUrl, accent)
        PlayerVisualMode.TidalMusic -> TidalMusicPreview(track, artworkUrl)
        PlayerVisualMode.Pulse -> PulsePreview(track, artworkUrl, accent)
        PlayerVisualMode.Flow -> FlowPreview(track, artworkUrl, accent)
        PlayerVisualMode.Frost -> FrostPreview(track, artworkUrl, accent)
        PlayerVisualMode.DerbisOne -> OnePreview(track, artworkUrl, accent)
        PlayerVisualMode.Vinyl -> VinylPreview(track, artworkUrl, accent)
    }
}

@Composable
private fun DeckArtwork(
    track: Track,
    artworkUrl: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val url = artworkUrl.ifBlank { track.largeThumbnailUrl.ifBlank { track.thumbnailUrl } }
    val highQualityUrl = remember(url) { fullResolutionArtworkUrl(url) }
    val request = remember(context, highQualityUrl) {
        ImageRequest.Builder(context)
            .data(highQualityUrl)
            .build()
    }
    Box(
        modifier = modifier.background(
            Brush.linearGradient(listOf(Color(track.accentStart), Color(track.accentEnd)))
        )
    ) {
        if (url.isNotBlank()) {
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun AppleMusic13Preview(track: Track, artworkUrl: String, accent: Color) {
    Box(modifier = Modifier.fillMaxSize()) {
        DeckArtwork(
            track = track,
            artworkUrl = artworkUrl,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.62f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.30f to Color.Transparent,
                        0.62f to accent.copy(alpha = 0.18f).compositeOnBlack(),
                        1f to Color.Black
                    )
                )
        )
        PreviewControls(track = track, accent = accent, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun TidalMusicPreview(track: Track, artworkUrl: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF292929), Color(0xFF050505))))
    ) {
        DeckArtwork(
            track = track,
            artworkUrl = artworkUrl,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 14.dp)
                .fillMaxWidth(0.80f)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
        )
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(track.title, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = Color.White.copy(alpha = .64f), fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = .48f)))
        }
    }
}

@Composable
private fun CardPreview(track: Track, artworkUrl: String, accent: Color) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.18f).compositeOnBlack(), Color.Black)
                )
            )
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 20.dp)
                .fillMaxWidth(0.72f)
                .aspectRatio(1f)
        ) {
            DeckArtwork(
                track = track,
                artworkUrl = artworkUrl,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp))
            )
        }
        PreviewControls(track = track, accent = accent, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun SleevePreview(track: Track, artworkUrl: String, accent: Color) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.22f).compositeOnBlack(), Color.Black)))
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp)
                .fillMaxWidth(0.78f)
                .aspectRatio(1.26f)
        ) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight(0.94f)
                    .aspectRatio(1f)
            ) {
                drawCircle(Color(0xFF0B0B0D))
                drawCircle(Color.White.copy(alpha = 0.08f), radius = size.minDimension * 0.34f, style = Stroke(width = 1.dp.toPx()))
                drawCircle(accent, radius = size.minDimension * 0.18f)
            }
            DeckArtwork(
                track = track,
                artworkUrl = artworkUrl,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(6.dp))
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            PreviewBar(width = 70.dp, height = 7.dp, color = Color.White)
            PreviewBar(width = 44.dp, height = 4.dp, color = Color.White.copy(alpha = 0.55f))
            Spacer(modifier = Modifier.height(2.dp))
            PreviewTransport(accent = accent)
        }
    }
}

@Composable
private fun FlowPreview(track: Track, artworkUrl: String, accent: Color) {
    val hero = lerp(accent, Color.White, 0.8f)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.46f to Color.Black,
                    1f to lerp(accent, Color.Black, 0.86f)
                )
            )
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 14.dp)
                .fillMaxWidth(0.6f)
                .aspectRatio(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.45f; scaleY = 1.45f }) {
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to accent.copy(alpha = 0.46f),
                        0.55f to accent.copy(alpha = 0.16f),
                        1f to Color.Transparent
                    )
                )
            }
            DeckArtwork(
                track = track,
                artworkUrl = artworkUrl,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(flowCoverShape(1f))
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PreviewBar(width = 30.dp, height = 3.dp, color = Color.White.copy(alpha = 0.4f))
            PreviewBar(width = 84.dp, height = 9.dp, color = Color.White)
            PreviewBar(width = 50.dp, height = 4.dp, color = Color.White.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(1.dp))
            PreviewWave(accent = hero)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .background(Color.White.copy(alpha = 0.16f), FlowLeafShape(0.42f, 0.16f, mirrored = true))
                )
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .background(hero, FlowLeafShape(FlowLeafMajor, FlowLeafMinor * 1.4f))
                )
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .background(Color.White.copy(alpha = 0.16f), FlowLeafShape(0.42f, 0.16f))
                )
            }
        }
    }
}

@Composable
private fun PulsePreview(track: Track, artworkUrl: String, accent: Color) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        DeckArtwork(
            track = track,
            artworkUrl = artworkUrl,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 22.dp)
                .fillMaxWidth(0.62f)
                .aspectRatio(1f)
                .clip(
                    RoundedCornerShape(
                        topStartPercent = 50,
                        topEndPercent = 50,
                        bottomEndPercent = 7,
                        bottomStartPercent = 7
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(14.dp)) { drawPreviewSignal(accent) }
            PreviewBar(width = 52.dp, height = 3.dp, color = Color.White.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(2.dp))
            PreviewBar(width = 76.dp, height = 7.dp, color = Color.White)
            PreviewTransport(accent = accent)
        }
    }
}

@Composable
private fun PreviewControls(track: Track, accent: Color, modifier: Modifier = Modifier) {
    val spec by rememberPlayerAudioSpec()
    val qualityLabel = remember(spec) { playerAudioBadgeLabel(spec) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 9.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // The real title and artist, not the two abstract pills that used to stand in for them.
        Text(
            text = track.title,
            color = Color.White,
            fontSize = 8.5.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = track.artist,
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 7.sp,
            lineHeight = 8.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(1.dp))
        // Mini runtime rail: one solid line, filled part-way with the accent.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.3f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.34f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(accent)
            )
        }
        if (qualityLabel.isNotBlank()) {
            PreviewQualityBadge(label = qualityLabel, accent = accent)
        }
        Spacer(modifier = Modifier.height(1.dp))
        PreviewTransport(accent = accent)
    }
}

/**
 * The stream-quality badge inside the deck preview.
 *
 * It uses the same vector glyph and the same label source as the real badge under the player's
 * seekbar, so the preview advertises what the deck actually shows instead of an abstract shape.
 */
@Composable
private fun PreviewQualityBadge(label: String, accent: Color) {
    Row(
        modifier = Modifier
            .padding(top = 1.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(3.dp))
            .padding(horizontal = 3.dp, vertical = 1.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        audioQualityBadgeDrawableRes(label)?.let { iconRes ->
            AudioQualityVectorBadgeIcon(
                drawableRes = iconRes,
                tint = accent,
                height = 6.dp,
                isPlaying = false
            )
        }
        Text(
            text = label.uppercase(Locale.ROOT),
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 5.6.sp,
            lineHeight = 7.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.2.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Mini transport: a real play triangle between two skip glyphs.
 *
 * The play button used to be clipped to MaterialShapes.Cookie9Sided, a nine-sided scalloped
 * shape, which at 30x18dp rasterised into a jagged blue blob that read as a rendering fault
 * rather than a button.
 */
@Composable
private fun PreviewTransport(accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().height(13.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 11.dp, height = 9.dp)
                .background(Color.White.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
        )
        Box(
            modifier = Modifier
                .size(13.dp)
                .background(accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(6.dp)) {
                val w = size.width
                val h = size.height
                val triangle = Path().apply {
                    moveTo(w * 0.22f, 0f)
                    lineTo(w, h / 2f)
                    lineTo(w * 0.22f, h)
                    close()
                }
                drawPath(triangle, Color.White)
            }
        }
        Box(
            modifier = Modifier
                .size(width = 11.dp, height = 9.dp)
                .background(Color.White.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
        )
    }
}

@Composable
private fun PreviewWave(accent: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
    ) {
        val centerY = size.height / 2f
        val split = size.width * 0.58f
        val stroke = 2.dp.toPx()
        val amplitude = 2.dp.toPx()
        val waveLength = 12.dp.toPx()
        val path = Path().apply {
            moveTo(0f, centerY)
            var x = 0f
            while (x < split) {
                x = (x + 1.dp.toPx()).coerceAtMost(split)
                lineTo(x, centerY - amplitude * sin(x / waveLength * 2f * PI.toFloat()))
            }
        }
        drawPath(path, accent, style = Stroke(width = stroke, cap = StrokeCap.Round))
        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(split + 3.dp.toPx(), centerY),
            end = Offset(size.width, centerY),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun FrostPreview(track: Track, artworkUrl: String, accent: Color) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF07100F))) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(size.width * 0.24f, size.height * 0.16f),
                    radius = size.minDimension * 1.05f
                )
            )
        }
        DeckArtwork(
            track = track,
            artworkUrl = artworkUrl,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp)
                .fillMaxWidth(0.74f)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.06f))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            PreviewBar(width = 74.dp, height = 6.dp, color = Color.White.copy(alpha = 0.9f))
            PreviewBar(width = 40.dp, height = 4.dp, color = Color.White.copy(alpha = 0.45f))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.38f)
                        .height(4.dp)
                        .background(Brush.horizontalGradient(listOf(accent, Color.White)))
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PreviewBar(width = 16.dp, height = 3.dp, color = Color.White.copy(alpha = 0.35f))
                PreviewCircle(size = 22.dp, color = Color.White.copy(alpha = 0.92f))
                PreviewBar(width = 16.dp, height = 3.dp, color = Color.White.copy(alpha = 0.35f))
            }
        }
    }
}

@Composable
private fun VinylPreview(track: Track, artworkUrl: String, accent: Color) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.30f).compositeOnBlack(), Color(0xFF08080A))
                )
            )
    ) {
        Box(modifier = Modifier.align(Alignment.Center).fillMaxWidth()) {
            // The arc, as the playing deck draws it: two covers turned away behind the one that
            // is playing. Same shift, angle and falloff, scaled to the tile.
            Canvas(modifier = Modifier.fillMaxWidth().height(104.dp)) {
                val card = size.height * 0.74f
                val centreX = size.width / 2f
                val centreY = size.height / 2f
                val corner = CornerRadius(3.dp.toPx())
                listOf(
                    -1 to 0.30f,
                    1 to 0.30f
                ).forEach { (distance, alpha) ->
                    val shift = centreX + distance * card * 0.58f
                    drawRoundRect(
                        color = Color(0xFF17171A),
                        topLeft = Offset(shift - card / 2f, centreY - card / 2f),
                        size = Size(card, card),
                        cornerRadius = corner,
                        alpha = alpha
                    )
                }
                drawRoundRect(
                    color = accent.copy(alpha = 0.9f),
                    topLeft = Offset(centreX - card / 2f, centreY - card / 2f),
                    size = Size(card, card),
                    cornerRadius = corner
                )
            }
            DeckArtwork(
                track = track,
                artworkUrl = artworkUrl,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(72.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PreviewBar(width = 68.dp, height = 5.dp, color = Color.White.copy(alpha = 0.9f))
            PreviewBar(width = 36.dp, height = 4.dp, color = Color.White.copy(alpha = 0.42f))
            PreviewBar(width = 118.dp, height = 3.dp, color = accent.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun OnePreview(track: Track, artworkUrl: String, accent: Color) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFEDEBE5))) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 26.dp)
                .fillMaxWidth(0.82f)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            DeckArtwork(
                track = track,
                artworkUrl = artworkUrl,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        shape = OnePreviewBlob
                        clip = true
                    }
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                drawCircle(
                    color = Color(0xFF141413).copy(alpha = 0.16f),
                    radius = radius - 1.dp.toPx(),
                    style = Stroke(width = 1.dp.toPx())
                )
                val angle = (-90f + 360f * 0.38f) * PI.toFloat() / 180f
                drawCircle(
                    color = Color(0xFF141413),
                    radius = 3.dp.toPx(),
                    center = Offset(
                        center.x + (radius - 1.dp.toPx()) * cos(angle),
                        center.y + (radius - 1.dp.toPx()) * sin(angle)
                    )
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PreviewBar(width = 96.dp, height = 9.dp, color = Color(0xFF141413))
            PreviewBar(width = 54.dp, height = 4.dp, color = Color(0xFF141413).copy(alpha = 0.44f))
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PreviewBar(width = 12.dp, height = 3.dp, color = Color(0xFF141413).copy(alpha = 0.4f))
                PreviewBar(width = 16.dp, height = 5.dp, color = Color(0xFF141413))
                PreviewCircle(size = 30.dp, color = Color(0xFF141413))
                PreviewBar(width = 16.dp, height = 5.dp, color = Color(0xFF141413))
                PreviewBar(width = 12.dp, height = 3.dp, color = Color(0xFF141413).copy(alpha = 0.4f))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0xFF141413).copy(alpha = 0.09f))
            )
            PreviewBar(width = 40.dp, height = 3.dp, color = Color(0xFF141413).copy(alpha = 0.32f))
        }
    }
}

private val OnePreviewBlob: Shape = PlayerOneBlobShape()

@Composable
private fun PreviewCircle(size: Dp, color: Color) {
    Box(modifier = Modifier.size(size).clip(CircleShape).background(color))
}

@Composable
private fun PreviewBar(width: Dp, height: Dp, color: Color) {
    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .background(color, RoundedCornerShape(height / 2))
    )
}

private val PreviewSignalLevels = floatArrayOf(
    0.20f, 0.45f, 0.30f, 0.70f, 0.55f, 0.90f, 0.40f, 0.65f, 0.35f, 0.80f,
    0.50f, 0.28f, 0.60f, 0.42f, 0.75f, 0.33f, 0.52f, 0.24f, 0.46f, 0.18f
)

private fun DrawScope.drawPreviewSignal(accent: Color) {
    val step = size.width / PreviewSignalLevels.size
    val stroke = 1.5.dp.toPx()
    val center = size.height / 2f
    PreviewSignalLevels.forEachIndexed { index, level ->
        val x = step * index + step / 2f
        val half = level * size.height / 2f
        drawLine(
            color = accent,
            start = Offset(x, center - half),
            end = Offset(x, center + half),
            strokeWidth = stroke
        )
    }
}

private fun Color.compositeOnBlack(): Color =
    Color(red = red * alpha, green = green * alpha, blue = blue * alpha, alpha = 1f)
