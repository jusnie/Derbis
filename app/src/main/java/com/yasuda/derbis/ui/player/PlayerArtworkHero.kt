package com.yasuda.derbis.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import coil3.compose.AsyncImage
import com.yasuda.derbis.domain.DerbisCanvasQuality
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.feature.radio.isLiveRadio
import com.yasuda.derbis.feature.motion.MotionArtwork
import com.yasuda.derbis.ui.InstantArtworkPlaceholder
import com.yasuda.derbis.ui.MotionArtworkLayer
import com.yasuda.derbis.ui.MotionArtworkPresentation
import com.yasuda.derbis.ui.MotionBackdropPalette
import com.yasuda.derbis.ui.artwork.LivingArtworkColors
import com.yasuda.derbis.ui.artwork.SeamlessArtworkImage
import com.yasuda.derbis.ui.theme.DerbisMotion
import com.yasuda.derbis.ui.theme.DerbisPlayerDesign
import com.yasuda.derbis.ui.theme.nonNegativeCornerRadius

private const val ArtworkLandingMs = 260

@Composable
internal fun PlayerArtworkHero(
    track: Track,
    artworkUrl: String,
    motionArtwork: MotionArtwork?,
    livingArtwork: LivingArtworkColors?,
    animationsEnabled: Boolean,
    motionEnabled: Boolean,
    isPlaying: Boolean,
    cornerRadius: Dp,
    canvasQuality: DerbisCanvasQuality,
    morphAnchors: PlayerMorphAnchors,
    morphActive: () -> Boolean,
    swipeOffset: () -> Float,
    artScale: Float,
    artOffset: Dp,
    modifier: Modifier = Modifier,
    dynamicBackdropEnabled: Boolean = false,
    onDynamicBackdropPalette: (MotionBackdropPalette?) -> Unit = {}
) {
    val artworkShadow by animateDpAsState(
        targetValue = if (isPlaying) 28.dp else 12.dp,
        animationSpec = DerbisPlayerDesign.motion(animationsEnabled, DerbisPlayerDesign.emphasizedTween(420)),
        label = "player-artwork-hero-shadow"
    )
    val landing by rememberArtworkLanding(morphActive(), animationsEnabled)
    val landedShadow = lerp(PlayerMorphFlightShadow, artworkShadow, landing)
    val trackChangeScale = remember { Animatable(1f) }
    var settledTrackId by remember { mutableStateOf(track.id) }
    LaunchedEffect(track.id, animationsEnabled) {
        val trackChanged = settledTrackId != track.id
        settledTrackId = track.id
        if (!trackChanged || !animationsEnabled) {
            trackChangeScale.snapTo(1f)
            return@LaunchedEffect
        }
        trackChangeScale.animateTo(
            DerbisPlayerDesign.ArtworkTrackChangeScale,
            tween(DerbisMotion.Durations.Quick, easing = DerbisMotion.Easings.Accelerate)
        )
        trackChangeScale.animateTo(1f, DerbisMotion.spatial.spec())
    }
    val artworkShape = RoundedCornerShape(nonNegativeCornerRadius(cornerRadius))

    Box(
        modifier = modifier
            .playerMorphAnchor(morphAnchors, PlayerMorphSlot.Full)
            .graphicsLayer {
                val scale = artScale * trackChangeScale.value
                scaleX = scale
                scaleY = scale
                translationX = swipeOffset()
                translationY = artOffset.toPx()
                alpha = if (morphActive()) 0f else 1f
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = if (com.yasuda.derbis.ui.theme.DerbisIsYouTubeMusic) 0.dp else landedShadow,
                    shape = artworkShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.46f),
                    spotColor = Color.Black.copy(alpha = 0.80f)
                )
                .clip(artworkShape)
                .background(Color.Black.copy(alpha = 0.24f), artworkShape)
        ) {
            if (track.isLiveRadio()) {
                LiveRadioLogoArtwork(track = track, artworkUrl = artworkUrl)
            } else {
                MotionArtworkLayer(
                    artwork = motionArtwork,
                    enabled = motionEnabled,
                    cornerRadius = cornerRadius,
                    presentation = MotionArtworkPresentation.Card,
                    quality = canvasQuality,
                    livingArtwork = livingArtwork,
                    dynamicBackdropEnabled = dynamicBackdropEnabled,
                    onDynamicBackdropPalette = onDynamicBackdropPalette,
                    modifier = Modifier.fillMaxSize()
                ) {
                    SeamlessArtworkImage(url = artworkUrl, modifier = Modifier.fillMaxSize()) {
                        InstantArtworkPlaceholder(modifier = Modifier.fillMaxSize())
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = DerbisPlayerDesign.Hairline,
                        color = if (com.yasuda.derbis.ui.theme.DerbisIsYouTubeMusic) Color.Transparent else Color.White.copy(alpha = 0.10f),
                        shape = artworkShape
                    )
            )
        }
    }
}

/**
 * Static cover card for queue neighbours.
 *
 * Draws through the same [SeamlessArtworkImage] and Coil cache as [PlayerArtworkHero], with the
 * same shadow and hairline rim, without claiming the centre card's morph anchor, Canvas stream,
 * swipe offset or lyrics flip face.
 */
@Composable
internal fun PlayerArtworkCover(
    track: Track,
    artworkUrl: String,
    cornerRadius: Dp,
    modifier: Modifier = Modifier
) {
    val artworkShape = RoundedCornerShape(nonNegativeCornerRadius(cornerRadius))
    Box(
        modifier = modifier
            .shadow(
                elevation = 12.dp,
                shape = artworkShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.46f),
                spotColor = Color.Black.copy(alpha = 0.80f)
            )
            .clip(artworkShape)
            .background(Color.Black.copy(alpha = 0.24f), artworkShape)
    ) {
        if (track.isLiveRadio()) {
            LiveRadioLogoArtwork(track = track, artworkUrl = artworkUrl)
        } else {
            SeamlessArtworkImage(url = artworkUrl, modifier = Modifier.fillMaxSize()) {
                InstantArtworkPlaceholder(modifier = Modifier.fillMaxSize())
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = DerbisPlayerDesign.Hairline,
                    color = Color.White.copy(alpha = 0.10f),
                    shape = artworkShape
                )
        )
    }
}

@Composable
private fun rememberArtworkLanding(morphing: Boolean, animationsEnabled: Boolean): State<Float> =
    animateFloatAsState(
        targetValue = if (morphing) 0f else 1f,
        animationSpec = if (animationsEnabled && !morphing) {
            DerbisPlayerDesign.emphasizedTween(ArtworkLandingMs)
        } else {
            snap()
        },
        label = "player-artwork-hero-landing"
    )

@Composable
private fun LiveRadioLogoArtwork(track: Track, artworkUrl: String) {
    var failed by remember(artworkUrl) { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Color(track.accentStart).copy(alpha = 0.30f), Color(0xFF10242E), Color(0xFF070B10))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (artworkUrl.isBlank() || failed) {
            InstantArtworkPlaceholder(modifier = Modifier.fillMaxSize())
        } else {
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.High,
                onError = { failed = true },
                modifier = Modifier
                    .fillMaxSize(LIVE_RADIO_LOGO_FRACTION)
                    .clip(RoundedCornerShape(DerbisPlayerDesign.CornerMd))
            )
        }
    }
}

private const val LIVE_RADIO_LOGO_FRACTION = 0.6f
