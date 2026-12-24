package com.yasuda.derbis.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import kotlinx.coroutines.launch
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.RepeatMode
import com.yasuda.derbis.ui.InstantArtworkPlaceholder
import com.yasuda.derbis.ui.components.derbisMarquee
import com.yasuda.derbis.ui.components.derbisPlayerFrostCircle
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.request.bitmapConfig
import coil3.request.crossfade
import coil3.toBitmap
import com.yasuda.derbis.ui.artwork.SeamlessArtworkImage
import com.yasuda.derbis.ui.artwork.rememberMeltBackdropTargets
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.FilterQuality
import kotlin.math.PI
import kotlin.math.sin

/**
 * Artwork-melt player — the "Now Playing" design authored in `preview/now-playing-player.html`
 * (the design brief for this task). Everything here is drawn on Canvas / built from the same SVG
 * path data as the mock, so the skin matches the design rather than approximating it with stock
 * icons.
 *
 * Variants and notes:
 *  - Background: the mock pre-renders a palette blur and drifts it with a 28 s sine; here the same
 *    harmonized artwork palette paints the gradient + elliptical colour blobs directly, with the same
 *    drift on the whole layer. The sharp cover sits on top with the mock's vertical alpha mask.
 *  - Play/pause is the true two-quad shape morph from the mock (480 ms, back-overshoot ease).
 *  - Tap bursts (rings, streaks) are lightweight Canvas overlays inside each control, so no shared
 *    state plumbing is required.
 *  - The dock's output glyph swaps per device kind using the mock's system-name sniffing rules.
 */

private val MeltHeartRed = Color(0xFFFF3B5C)

private fun meltMix(a: Color, b: Color, t: Float): Color {
    fun ch(x: Float, y: Float) = x + (y - x) * t
    return Color(ch(a.red, b.red), ch(a.green, b.green), ch(a.blue, b.blue), 1f)
}

private fun meltDeep(color: Color, maxLum: Float): Color {
    // The mock deepens dark tones until they sit below a luminance ceiling so sheets and scrims
    // keep white text legible. Same idea, working directly on Color.
    val lum = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
    if (lum <= maxLum) return color
    val factor = (maxLum / lum).coerceIn(0.15f, 1f)
    return Color(color.red * factor, color.green * factor, color.blue * factor, color.alpha)
}

private data class MeltBlob(
    val cx: Float, val cy: Float, val rx: Float, val ry: Float,
    val color: Color, val solidStop: Float, val fadeStop: Float
)

private fun parse(d: String): Path = PathParser().parsePathString(d).toPath()

/* ============================== Backdrop ============================== */

/**
 * BitChord-style full-cover melt source: the sleeve decoded once at [MeltBlurSourcePx], box-blurred
 * on a background thread (three passes, radius = min(w,h)/12 — a broad Gaussian at thumbnail scale),
 * and cached by URL so nothing re-blurs while the player moves. The same artwork URL the sharp cover
 * uses, so the small read shares that disk entry. No mirrored copy anywhere: the flip used to line
 * up column-for-column with the art above and read as a reflection on any cover with a face or a logo.
 */
private const val MeltBlurSourcePx = 128
private const val MeltBlurPasses = 3
private val MeltBlurCache = android.util.LruCache<String, Bitmap>(12)

@Composable
private fun MeltBackdropArt(artworkUrl: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var blurred by remember(artworkUrl) { mutableStateOf(MeltBlurCache.get(artworkUrl)?.asImageBitmap()) }
    LaunchedEffect(artworkUrl) {
        if (blurred != null) return@LaunchedEffect
        val source = withContext(Dispatchers.IO) {
            val request = ImageRequest.Builder(context)
                .data(artworkUrl)
                .size(MeltBlurSourcePx)
                .allowHardware(false)
                .bitmapConfig(Bitmap.Config.ARGB_8888)
                .crossfade(false)
                .build()
            try {
                (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.toBitmap()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                timber.log.Timber.d(error, "Melt backdrop blur source unavailable")
                null
            }
        } ?: return@LaunchedEffect
        val ready = withContext(Dispatchers.Default) { blurMeltSource(source) }
        source.recycle()
        MeltBlurCache.put(artworkUrl, ready)
        blurred = ready.asImageBitmap()
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize().background(Color(0xFF181512))) {
        val heightPx = with(density) { maxHeight.toPx() }
        val image = blurred
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.05f
                        scaleY = 1.05f
                        translationY = -0.085f * heightPx
                        alpha = 0.95f
                    }
            )
        }
    }
}

private fun blurMeltSource(source: Bitmap): Bitmap {
    val width = source.width
    val height = source.height
    val pixels = IntArray(width * height)
    source.getPixels(pixels, 0, width, 0, 0, width, height)
    val radius = (minOf(width, height) / 12).coerceAtLeast(2)
    repeat(MeltBlurPasses) {
        meltBlurPass(pixels, width, height, radius, horizontal = true)
        meltBlurPass(pixels, width, height, radius, horizontal = false)
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
}

private fun meltBlurPass(pixels: IntArray, width: Int, height: Int, radius: Int, horizontal: Boolean) {
    val lines = if (horizontal) height else width
    val length = if (horizontal) width else height
    val buffer = IntArray(length)
    for (line in 0 until lines) {
        for (index in 0 until length) {
            var a = 0
            var r = 0
            var g = 0
            var b = 0
            for (offset in -radius..radius) {
                val clamped = (index + offset).coerceIn(0, length - 1)
                val pixel = if (horizontal) pixels[line * width + clamped] else pixels[clamped * width + line]
                a += pixel ushr 24
                r += (pixel shr 16) and 0xFF
                g += (pixel shr 8) and 0xFF
                b += pixel and 0xFF
            }
            val count = radius * 2 + 1
            buffer[index] = (a / count shl 24) or (r / count shl 16) or (g / count shl 8) or b / count
        }
        for (index in 0 until length) {
            if (horizontal) pixels[line * width + index] = buffer[index] else pixels[index * width + line] = buffer[index]
        }
    }
}

/**
 * How far below the top edge the sharp cover sits on the artwork-melt stage. The cover is square and
 * full-bleed, so this is also what closes the gap between the art and the title beneath it.
 */
private val MeltArtworkTopOffset = 40.dp

/** Height of the mirrored, stretched echo drawn directly beneath the cover. */
private val MeltReflectionHeight = 240.dp

/**
 * How far the echo is pulled back up under the cover, so it begins inside the cover's own dissolve
 * rather than starting abruptly below an already-faded edge.
 */
private val MeltReflectionOverlap = 132.dp

@Composable
internal fun ArtworkMeltBackdrop(
    artworkUrl: String,
    primary: Color,
    secondary: Color,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val white = Color.White
    val black = Color.Black
    val meltTargets by rememberMeltBackdropTargets(
        artworkUrl = artworkUrl,
        fallbackPrimary = primary,
        fallbackSecondary = secondary
    )
    val blendPrimary = meltTargets.primary
    val blendSecondary = meltTargets.secondary
    val grad = remember(blendPrimary, blendSecondary) {
        arrayOf(
            0.00f to meltMix(blendPrimary, white, 0.82f),
            0.30f to meltMix(blendPrimary, white, 0.60f),
            0.48f to meltMix(blendPrimary, white, 0.18f),
            0.62f to meltMix(blendSecondary, blendPrimary, 0.35f),
            0.78f to meltMix(blendSecondary, black, 0.25f),
            1.00f to meltMix(blendSecondary, black, 0.40f)
        )
    }
    // Blank-art fallback keeps the translucent colour veil (text has to stay legible). Artwork
    // draws the tiny blurred mirror + soft art wash the way `drawBackground()` does.
    val veil = remember(grad) {
        grad.mapIndexed { index, stop -> stop.first to stop.second.copy(alpha = listOf(0.70f, 0.70f, 0.78f, 0.86f, 0.93f, 0.96f)[index]) }.toTypedArray()
    }
    val artWash = remember(grad) {
        arrayOf(
            0.00f to grad[0].second.copy(alpha = 0.35f),
            0.45f to grad[2].second.copy(alpha = 0.12f),
            1.00f to grad[5].second.copy(alpha = 0.70f)
        )
    }
    val blobs = remember(blendPrimary, blendSecondary) {
        listOf(
            MeltBlob(0.92f, 0.30f, 0.30f, 0.40f, meltMix(blendSecondary, blendPrimary, 0.30f), 0.35f, 0.78f),
            MeltBlob(0.66f, 0.40f, 0.20f, 0.14f, meltMix(blendPrimary, black, 0.42f), 0.40f, 0.75f),
            MeltBlob(0.30f, 0.38f, 0.22f, 0.16f, meltMix(blendPrimary, white, 0.30f), 0.45f, 0.75f),
            MeltBlob(0.28f, 0.58f, 0.30f, 0.14f, meltMix(blendPrimary, white, 0.78f), 0.35f, 0.75f),
            MeltBlob(0.84f, 0.62f, 0.18f, 0.10f, meltMix(blendPrimary, white, 0.90f), 0.30f, 0.70f),
            MeltBlob(0.82f, 0.48f, 0.35f, 0.22f, meltMix(blendPrimary, white, 0.52f), 0.40f, 0.70f)
        )
    }
    val shadeTop = remember(blendSecondary) { meltDeep(meltMix(blendSecondary, black, 0.35f), 0.45f) }
    val shadeBottom = remember(blendSecondary) { meltDeep(meltMix(blendSecondary, black, 0.20f), 0.30f) }

    // Slow 28 s sine drift, one composited transform — same as the mock.
    val transition = rememberInfiniteTransition(label = "melt-drift")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(28_000, easing = LinearEasing)),
        label = "melt-drift-phase"
    )
    val drift = if (animationsEnabled) phase else 0f
    val k = (sin(drift.toDouble()).toFloat() + 1f) / 2f
    val driftScale = 1.08f + 0.04f * k
    val driftX = -10f * k
    val driftY = 6f * k

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = driftScale
                    scaleY = driftScale
                    translationX = driftX
                    translationY = driftY
                }
        ) {
            if (artworkUrl.isBlank()) {
                // Fallback only (no art to sample): the mock paints this gradient + blobs scene.
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas
                    drawRect(brush = Brush.verticalGradient(colorStops = veil))
                    for (blob in blobs) {
                        withTransform({
                            translate(blob.cx * w, blob.cy * h)
                            scale(blob.rx * w, blob.ry * h, Offset.Zero)
                        }) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0f to blob.color,
                                        blob.solidStop to blob.color,
                                        blob.fadeStop to blob.color.copy(alpha = 0f),
                                        1f to blob.color.copy(alpha = 0f)
                                    )
                                ),
                                radius = 1f
                            )
                        }
                    }
                }
            } else {
                // Artwork-driven background, same as `drawBackground()` in the reference: the
                // tiny upscaled mirror reads soft everywhere; wash happens before the shade pass.
                MeltBackdropArt(artworkUrl = artworkUrl)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(brush = Brush.verticalGradient(colorStops = artWash))
                }
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.verticalGradient(
                        0.00f to Color.Black.copy(alpha = 0.05f),
                        0.40f to Color.Transparent,
                        0.66f to shadeTop.copy(alpha = 0.75f),
                        1.00f to shadeBottom.copy(alpha = 0.96f)
                    )
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // The cover used to be pinned to the very top edge, which left a wide empty
                    // band between where the art dissolved and the title. It now sits lower.
                    // offset, not padding: padding after aspectRatio shrinks the square instead of
                    // moving it, and the shrunken image's dissolve no longer lined up — it drew a
                    // hard horizontal seam across the artwork.
                    .offset(y = MeltArtworkTopOffset)
            ) {
                SeamlessArtworkImage(
                    url = artworkUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        // DstIn dissolve must live on its own offscreen layer — otherwise the mask
                        // erases the backdrop beneath too and the cover edge reads as a hard cut.
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    // The cover is no longer flush with the top of the screen, so the
                                    // mask fades its top edge in as well as dissolving the bottom;
                                    // without this the lifted cover would show a hard horizontal cut.
                                    0.00f to Color.Black.copy(alpha = 0f),
                                    0.10f to Color.Black,
                                    0.58f to Color.Black,
                                    0.82f to Color.Black.copy(alpha = 0.55f),
                                    1.00f to Color.Black.copy(alpha = 0f)
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        },
                    fallback = {
                        InstantArtworkPlaceholder(modifier = Modifier.fillMaxSize())
                    }
                )
                // A mirrored, stretched echo of the same cover sits directly beneath it. It is
                // flipped on Y and drawn with FillBounds so it stretches to the band rather than
                // cropping, then dissolves downward into the artwork-tinted field.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(MeltReflectionHeight)
                        // Tucked up under the cover's own dissolve so the two read as one surface
                        // instead of the reflection starting out of nowhere below a faded edge.
                        .offset(y = -MeltReflectionOverlap)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    // Fades in as well as out: starting the echo at full strength drew a
                                    // bright horizontal band across the screen where its top edge met
                                    // the cover's own dissolve.
                                    0.00f to Color.Black.copy(alpha = 0f),
                                    0.16f to Color.Black.copy(alpha = 0.78f),
                                    0.50f to Color.Black.copy(alpha = 0.44f),
                                    0.80f to Color.Black.copy(alpha = 0.14f),
                                    1.00f to Color.Black.copy(alpha = 0f)
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                ) {
                    SeamlessArtworkImage(
                        url = artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { scaleY = -1f },
                        fallback = {}
                    )
                }
            }
        }
        Box(
            Modifier.fillMaxWidth().height(120.dp).background(
                Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent))
            )
        )
    }
}

/* ============================== Top bar ============================== */

@Composable
internal fun MeltTopBar(
    eyebrow: String,
    source: String,
    collapseLabel: String,
    moreLabel: String,
    onCollapse: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * The round chevron (top left) and ellipsis (top right) flank the album label. The Apple Music
     * 13 deck shows neither, so it turns them off and the label keeps the full width, still centred.
     */
    showButtons: Boolean = true
) {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val btn = (screenWidthDp * 0.095f).coerceIn(36f, 40f).dp
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (showButtons) {
            MeltGlassRoundButton(
                onClick = onCollapse,
                contentDescription = collapseLabel,
                size = btn
            ) {
                Canvas(modifier = Modifier.size(btn * 0.46f)) {
                    val path = parse("M5 9l7 7 7-7")
                    val scale = size.minDimension / 24f
                    withTransform({ scale(scale, scale, Offset.Zero) }) {
                        drawPath(
                            path,
                            Color.White,
                            style = Stroke(width = 2.3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = eyebrow.uppercase(),
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.1.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = source,
                color = Color.White,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.15).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showButtons) {
            MeltGlassRoundButton(
                onClick = onMore,
                contentDescription = moreLabel,
                size = btn
            ) {
                Canvas(modifier = Modifier.size(btn * 0.46f)) {
                    val r = size.minDimension * 0.085f
                    val cy = size.height / 2f
                    val xs = listOf(size.width * 0.18f, size.width * 0.5f, size.width * 0.82f)
                    xs.forEach { x -> drawCircle(Color.White, radius = r, center = Offset(x, cy)) }
                }
            }
        }
    }
}

@Composable
private fun MeltGlassRoundButton(
    onClick: () -> Unit,
    contentDescription: String,
    size: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .derbisPlayerFrostCircle()
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) { content() }
}

/* ============================== Meta row ============================== */

@Composable
internal fun MeltMetadataRow(
    title: String,
    artist: String,
    explicit: Boolean,
    activeLyric: String?,
    isFavorite: Boolean,
    favoritesLabel: String,
    openLyrics: () -> Unit,
    onToggleFavorite: () -> Unit,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .derbisMarquee(
                        enabled = animationsEnabled,
                        repeatDelayMillis = 2400
                    )
            )
            Row(
                modifier = Modifier.padding(top = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (explicit) MeltExplicitBadge(size = 15.dp)
                Text(
                    text = artist,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            activeLyric?.takeIf { it.isNotBlank() }?.let { line ->
                Row(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .clickable(role = Role.Button) { openLyrics() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "\u266B",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 19.sp
                    )
                    Text(
                        text = line,
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "›",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Light
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        MeltHeartButton(
            isFavorite = isFavorite,
            label = favoritesLabel,
            onToggleFavorite = onToggleFavorite,
            animationsEnabled = animationsEnabled
        )
    }
}

@Composable
internal fun MeltExplicitBadge(size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(3.dp))
            .background(Color.White.copy(alpha = 0.58f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "E",
            color = Color(0xFF2B2B2B),
            fontSize = (size.value * 0.62f).sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun MeltHeartButton(
    isFavorite: Boolean,
    label: String,
    onToggleFavorite: () -> Unit,
    animationsEnabled: Boolean
) {
    var pulse by remember { mutableIntStateOf(0) }
    val beat = remember { Animatable(1f) }
    LaunchedEffect(pulse) {
        if (pulse == 0 || !animationsEnabled) return@LaunchedEffect
        beat.snapTo(0.5f)
        // v2 heartBeat .75s cubic-bezier(.3,1.6,.45,1): .5 → 1.4 (40%) → .9 (65%) → 1
        beat.animateTo(1.4f, tween(durationMillis = 300, easing = MeltBackEase16))
        beat.animateTo(0.9f, tween(durationMillis = 188, easing = MeltBackEase16))
        beat.animateTo(1.0f, tween(durationMillis = 262, easing = MeltBackEase16))
    }
    val heartPath = remember {
        parse("M12 21s-8-5-8-11a4.5 4.5 0 0 1 8-2.8A4.5 4.5 0 0 1 20 10c0 6-8 11-8 11z")
    }
    Box(
        modifier = Modifier
            .size(40.dp)
            .graphicsLayer { scaleX = beat.value; scaleY = beat.value }
            .clickable(
                role = Role.Button,
                onClickLabel = label,
                onClick = {
                    pulse += 1
                    onToggleFavorite()
                }
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(26.dp)) {
            val scale = size.minDimension / 24f
            withTransform({ scale(scale, scale, Offset.Zero) }) {
                if (isFavorite) {
                    drawPath(heartPath, MeltHeartRed)
                } else {
                    drawPath(
                        heartPath,
                        Color.White,
                        style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
        if (pulse > 0) {
            MeltTapRing(pulse = pulse, color = MeltHeartRed, maxRadius = 46.dp)
        }
    }
}

/* ============================== Transport ============================== */

private val MeltPauseQuads = floatArrayOf(
    7.5f, 5.5f, 15.5f, 5.5f, 15.5f, 42.5f, 7.5f, 42.5f,
    28.5f, 5.5f, 36.5f, 5.5f, 36.5f, 42.5f, 28.5f, 42.5f
)
private val MeltPlayQuads = floatArrayOf(
    11f, 7.5f, 24.5f, 15.6f, 24.5f, 32.4f, 11f, 40.5f,
    24.5f, 15.6f, 38.5f, 24f, 38.5f, 24f, 24.5f, 32.4f
)

/** Back-overshoot ease identical to the mock's back(x) with c = 1.9. */
private val MeltBackEase = androidx.compose.animation.core.Easing { x ->
    val c = 1.9f
    val t = x - 1f
    1f + (c + 1f) * t * t * t + c * t * t
}

/** v2 press pops use cubic-bezier(.3,1.5,.45,1) ≈ back c = 1.5. */
private val MeltBackEase15 = androidx.compose.animation.core.Easing { x ->
    val c = 1.5f
    val t = x - 1f
    1f + (c + 1f) * t * t * t + c * t * t
}

/** v2 heartBeat uses cubic-bezier(.3,1.6,.45,1) ≈ back c = 1.6. */
private val MeltBackEase16 = androidx.compose.animation.core.Easing { x ->
    val c = 1.6f
    val t = x - 1f
    1f + (c + 1f) * t * t * t + c * t * t
}

@Composable
private fun MeltPlayPauseMorph(
    isPlaying: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val t by animateFloatAsState(
        targetValue = if (isPlaying) 0f else 1f,
        animationSpec = tween(durationMillis = 480, easing = MeltBackEase),
        label = "melt-play-morph"
    )
    Canvas(modifier = modifier) {
        val sx = size.width / 44f
        val sy = size.height / 48f
        val path = Path()
        for (quad in 0..1) {
            // Both quads are packed into 16-float arrays (8 floats per quad) — stride 8.
            val o = quad * 8
            fun px(i: Int) = MeltPauseQuads[o + i] + (MeltPlayQuads[o + i] - MeltPauseQuads[o + i]) * t
            path.moveTo(px(0) * sx, px(1) * sy)
            path.lineTo(px(2) * sx, px(3) * sy)
            path.lineTo(px(4) * sx, px(5) * sy)
            path.lineTo(px(6) * sx, px(7) * sy)
            path.close()
        }
        drawPath(path, tint)
    }
}

private val MeltPrevPath: Path get() = parse(
    "M27 6.6v22.8a2 2 0 0 1-3.1 1.6L6.6 19.6a2 2 0 0 1 0-3.2L23.9 5a2 2 0 0 1 3.1 1.6Z" +
        "M53 6.6v22.8a2 2 0 0 1-3.1 1.6L32.6 19.6a2 2 0 0 1 0-3.2L49.9 5a2 2 0 0 1 3.1 1.6Z"
)

private val MeltNextPath: Path get() = parse(
    "M5 6.6v22.8a2 2 0 0 0 3.1 1.6l17.3-11.4a2 2 0 0 0 0-3.2L8.1 5A2 2 0 0 0 5 6.6Z" +
        "M31 6.6v22.8a2 2 0 0 0 3.1 1.6l17.3-11.4a2 2 0 0 0 0-3.2L34.1 5A2 2 0 0 0 31 6.6Z"
)

private val MeltShufflePath: Path get() = parse(
    "M3 6h3c5 0 7 12 12 12h3M3 18h3c1.7 0 3-1.3 4.1-3M14 9c1-1.7 2.3-3 4-3h3M18 3l3 3-3 3M18 15l3 3-3 3"
)

private val MeltRepeatPath: Path get() = parse(
    "M10 19H7a3 3 0 0 1-3-3V8a3 3 0 0 1 3-3h10a3 3 0 0 1 3 3v8a3 3 0 0 1-3 3h-3M12.5 16.5 10 19l2.5 2.5"
)

@Composable
internal fun MeltTransportControls(
    isPlaying: Boolean,
    shuffleOn: Boolean,
    repeatMode: RepeatMode,
    accent: Color,
    labels: com.yasuda.derbis.ui.components.PlayerControlLabels,
    onShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onRepeat: () -> Unit,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    var prevPulse by remember { mutableIntStateOf(0) }
    var nextPulse by remember { mutableIntStateOf(0) }
    var playPulse by remember { mutableIntStateOf(0) }
    var shufflePulse by remember { mutableIntStateOf(0) }
    var repeatPulse by remember { mutableIntStateOf(0) }
    val tint = Color.White
    val smallTint = Color.White.copy(alpha = 0.92f)
    val prevPath = remember { MeltPrevPath }
    val nextPath = remember { MeltNextPath }
    val shufflePath = remember { MeltShufflePath }
    val repeatPath = remember { MeltRepeatPath }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        MeltSmallToggle(
            active = shuffleOn,
            accent = accent,
            label = labels.shuffle,
            pulse = shufflePulse,
            onClick = { shufflePulse += 1; onShuffle() }
        ) {
            Canvas(modifier = Modifier.size(26.dp)) {
                val s = size.minDimension / 24f
                withTransform({ scale(s, s, Offset.Zero) }) {
                    drawPath(
                        shufflePath,
                        if (shuffleOn) accent else smallTint,
                        style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .size(64.dp, 56.dp)
                .clickable(role = Role.Button, onClickLabel = labels.previous) {
                    prevPulse += 1
                    onPrevious()
                }
                .semantics { contentDescription = labels.previous },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(58.dp, 36.dp)) {
                val sx = size.width / 58f
                val sy = size.height / 36f
                withTransform({ scale(sx, sy, Offset.Zero) }) {
                    drawPath(prevPath, tint)
                }
            }
            if (prevPulse > 0) MeltStreakFx(pulse = prevPulse, direction = -1, color = Color.White)
        }
        Box(
            modifier = Modifier
                .size(76.dp, 64.dp)
                .clickable(
                    role = Role.Button,
                    onClickLabel = if (isPlaying) labels.pause else labels.play
                ) {
                    playPulse += 1
                    onTogglePlay()
                }
                .semantics { contentDescription = if (isPlaying) labels.pause else labels.play },
            contentAlignment = Alignment.Center
        ) {
            MeltPlayPauseMorph(
                isPlaying = isPlaying,
                tint = tint,
                modifier = Modifier.size(46.dp, 50.dp)
            )
            if (playPulse > 0) MeltTapRing(pulse = playPulse, color = Color.White, maxRadius = 58.dp)
        }
        Box(
            modifier = Modifier
                .size(64.dp, 56.dp)
                .clickable(role = Role.Button, onClickLabel = labels.next) {
                    nextPulse += 1
                    onNext()
                }
                .semantics { contentDescription = labels.next },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(58.dp, 36.dp)) {
                val sx = size.width / 58f
                val sy = size.height / 36f
                withTransform({ scale(sx, sy, Offset.Zero) }) {
                    drawPath(nextPath, tint)
                }
            }
            if (nextPulse > 0) MeltStreakFx(pulse = nextPulse, direction = 1, color = Color.White)
        }
        val repeatOn = repeatMode != RepeatMode.Off
        MeltSmallToggle(
            active = repeatOn,
            accent = accent,
            label = labels.repeat,
            pulse = repeatPulse,
            onClick = { repeatPulse += 1; onRepeat() }
        ) {
            Canvas(modifier = Modifier.size(26.dp)) {
                val s = size.minDimension / 24f
                withTransform({ scale(s, s, Offset.Zero) }) {
                    drawPath(
                        repeatPath,
                        if (repeatOn) accent else smallTint,
                        style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}

@Composable
private fun MeltSmallToggle(
    active: Boolean,
    accent: Color,
    label: String,
    pulse: Int,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .size(40.dp, 52.dp)
            .clickable(role = Role.Button, onClickLabel = label) { onClick() }
            .semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
            if (pulse > 0) MeltTapRing(pulse = pulse, color = accent, maxRadius = 34.dp)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (active) accent else Color.Transparent)
        )
    }
}

/* ============================== Dock ============================== */

@Composable
internal fun MeltDock(
    lyricsActive: Boolean,
    queueActive: Boolean,
    deviceLabel: String?,
    lyricsLabel: String,
    queueLabel: String,
    outputLabel: String,
    onLyrics: () -> Unit,
    onOutput: () -> Unit,
    onQueue: () -> Unit,
    accent: Color,
    playing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val idle = Color.White.copy(alpha = 0.86f)
    val lyricsTint = if (lyricsActive) accent else idle
    val queueTint = if (queueActive) accent else idle
    val lyricsBubble = remember {
        parse("M5 3.5h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2h-8l-4.5 3.5v-3.5H5a2 2 0 0 1-2-2v-10a2 2 0 0 1 2-2Z")
    }
    val lyricsNotes = remember {
        parse("M9.3 8.3a1.4 1.4 0 1 0 0 2.4c0 1-.6 1.7-1.3 2M15 8.3a1.4 1.4 0 1 0 0 2.4c0 1-.6 1.7-1.3 2")
    }
    val queueLines = remember { parse("M4.5 14.5h15M4.5 19.5h15") }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 46.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        MeltDockButton(label = lyricsLabel, onClick = onLyrics) {
            Canvas(modifier = Modifier.size(26.dp)) {
                val s = size.minDimension / 24f
                withTransform({ scale(s, s, Offset.Zero) }) {
                    val style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    drawPath(lyricsBubble, lyricsTint, style = style)
                    drawPath(lyricsNotes, lyricsTint, style = style)
                }
            }
        }
        // Output status button: glyph swaps per device kind; device name sits under it.
        Column(
            modifier = Modifier
                .width(112.dp)
                .clickable(role = Role.Button, onClickLabel = outputLabel) { onOutput() }
                .semantics { contentDescription = outputLabel },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(44.dp),
                contentAlignment = Alignment.Center
            ) {
                MeltOutputIcon(
                    kind = meltOutputKindOf(deviceLabel),
                    playing = playing,
                    tint = idle,
                    size = 26.dp,
                    swapKey = deviceLabel
                )
            }
            deviceLabel?.takeIf { it.isNotBlank() }?.let { name ->
                Text(
                    text = name,
                    color = idle.copy(alpha = 0.72f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
        }
        MeltDockButton(label = queueLabel, onClick = onQueue) {
            Canvas(modifier = Modifier.size(26.dp)) {
                val s = size.minDimension / 24f
                withTransform({ scale(s, s, Offset.Zero) }) {
                    drawRoundRect(
                        color = queueTint,
                        topLeft = Offset(4f, 3.5f),
                        size = Size(16f, 6f),
                        cornerRadius = CornerRadius(2f, 2f),
                        style = Stroke(1.8f)
                    )
                    drawPath(
                        queueLines,
                        queueTint,
                        style = Stroke(1.8f, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

@Composable
private fun MeltDockButton(
    label: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clickable(role = Role.Button, onClickLabel = label) { onClick() }
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) { content() }
}

/* ============================== Output device glyphs ============================== */

internal enum class MeltOutputKind { Speaker, Bluetooth, Buds, Wired, Car, BtSpeaker }

/** Port of the mock's typeOf() system-name sniffing. */
internal fun meltOutputKindOf(label: String?): MeltOutputKind {
    val l = label.orEmpty().lowercase()
    if (l.isBlank()) return MeltOutputKind.Speaker
    if (Regex("car|auto|carplay|android auto|sync|uconnect").containsMatchIn(l)) return MeltOutputKind.Car
    if (Regex("buds|airpods|pods|wf-|earbud|freebuds|tws|liberty|jabra elite").containsMatchIn(l)) return MeltOutputKind.Buds
    if (Regex("jbl (flip|charge|go|clip|xtreme)|soundlink|boom|megaboom|speaker|soundcore motion|echo|homepod").containsMatchIn(l)) return MeltOutputKind.BtSpeaker
    if (Regex("bluetooth|headset|wh-|beats|bose|sony|sennheiser|jbl|hands-?free|a2dp").containsMatchIn(l)) return MeltOutputKind.Bluetooth
    if (Regex("head(phone|set)|wired|usb|3\\.5|jack|line out").containsMatchIn(l)) return MeltOutputKind.Wired
    return MeltOutputKind.Speaker
}

/* ---------- v2 animated-output curves (mock "animated output icons", 1:1) ---------- */

private fun meltSmooth(t: Float) = t * t * (3f - 2f * t)

/** v2 phW / aWave: lo at 0%/100%, hi at 40% (smoothstepped). */
private fun meltPulse40(u: Float, lo: Float, hi: Float): Float {
    val s = if (u < 0.4f) meltSmooth(u / 0.4f) else meltSmooth((1f - u) / 0.6f)
    return lo + (hi - lo) * s
}

/** v2 aWave: scale .85 → 1.05 at 40%. */
private fun meltWaveScale(u: Float): Float =
    if (u < 0.4f) 0.85f + 0.20f * meltSmooth(u / 0.4f) else 1.05f - 0.20f * meltSmooth((u - 0.4f) / 0.6f)

/** v2 aCone: 1 → .9 → 1 (applied to scaleX). */
private fun meltConeScaleX(u: Float) = 1f - 0.1f * sin(PI * u).toFloat()

/** v2 aBt: opacity 1 → .35 → 1. */
private fun meltBtAlpha(u: Float) = 1f - 0.65f * sin(PI * u).toFloat()

/** v2 aBud: rotation 0 → 6° → 0 about the bud top. */
private fun meltBudRot(u: Float) = 6f * sin(PI * u).toFloat()

/** v2 aNote: opacity 0 → 1 (25%) → 0; travel translate(0,2) → (3,-7), ease-out. */
private fun meltNoteAlpha(u: Float) = if (u < 0.25f) u / 0.25f else 1f - (u - 0.25f) / 0.75f
private fun meltNoteEase(u: Float) = 1f - (1f - u) * (1f - u)

/** v2 phB body shake: 0 →(25%) −.5px →(75%) +.5px → 0 (24-unit px). */
private fun meltBodyShake(u: Float): Float = when {
    u < 0.25f -> -0.5f * meltSmooth(u / 0.25f)
    u < 0.75f -> -0.5f + meltSmooth((u - 0.25f) / 0.5f)
    else -> 0.5f * (1f - meltSmooth((u - 0.75f) / 0.25f))
}

private class MeltOutputPhases(
    val t500: Float,
    val t700: Float,
    val t1400: Float,
    val t1600: Float,
    val t1800: Float,
    val t2200: Float
)

@Composable
private fun rememberMeltOutputPhases(): MeltOutputPhases {
    val transition = rememberInfiniteTransition(label = "melt-output")
    val t500 by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(500, easing = LinearEasing)),
        label = "melt-output-body"
    )
    val t700 by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing)),
        label = "melt-output-cone"
    )
    val t1400 by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "melt-output-wave"
    )
    val t1600 by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "melt-output-bt"
    )
    val t1800 by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "melt-output-bud"
    )
    val t2200 by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "melt-output-note"
    )
    return MeltOutputPhases(t500, t700, t1400, t1600, t1800, t2200)
}

@Composable
internal fun MeltOutputIcon(
    kind: MeltOutputKind,
    playing: Boolean,
    tint: Color,
    size: Dp,
    swapKey: Any? = null,
    modifier: Modifier = Modifier
) {
    // v2 #outIco.swap: the glyph pops in (scale .4 rotate −20) whenever the route changes.
    val swapScale = remember { Animatable(1f) }
    val swapRotation = remember { Animatable(0f) }
    var firstSwap by remember { mutableStateOf(true) }
    LaunchedEffect(swapKey) {
        if (firstSwap) {
            firstSwap = false
            return@LaunchedEffect
        }
        swapScale.snapTo(0.4f)
        swapRotation.snapTo(-20f)
        launch { swapScale.animateTo(1f, tween(550, easing = MeltBackEase15)) }
        launch { swapRotation.animateTo(0f, tween(550, easing = MeltBackEase15)) }
    }
    // Idle renders static; while playing the v2 per-glyph loops run (phW/phB, aWave, aCone, aBud, aBt, aNote).
    val phases = if (playing) rememberMeltOutputPhases() else null
    Box(
        modifier = modifier.size(size).graphicsLayer {
            scaleX = swapScale.value
            scaleY = swapScale.value
            rotationZ = swapRotation.value
        },
        contentAlignment = Alignment.Center
    ) {
        MeltOutputIconCanvas(kind, phases, tint, iconSize = size)
    }
}

@Composable
private fun MeltOutputIconCanvas(
    kind: MeltOutputKind,
    phases: MeltOutputPhases?,
    tint: Color,
    iconSize: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.minDimension / 24f
        withTransform({ scale(s, s, Offset.Zero) }) {
            val stroke = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            when (kind) {
                MeltOutputKind.Speaker -> {
                    // v2: body trembles (phB), waves pulse opacity (phW) with the outer pair delayed .25s.
                    val shake = phases?.let { meltBodyShake(it.t500) } ?: 0f
                    val aInner = phases?.let { meltPulse40(it.t1400, 0.2f, 1f) } ?: 0.3f
                    val aOuter = phases?.let { meltPulse40((it.t1400 + 0.75f) % 1f, 0.2f, 1f) } ?: 0.3f
                    withTransform({ translate(shake, 0f) }) {
                        drawRoundRect(
                            color = tint,
                            topLeft = Offset(7f, 2.5f),
                            size = Size(10f, 19f),
                            cornerRadius = CornerRadius(2.6f, 2.6f),
                            style = Stroke(1.8f)
                        )
                        drawLine(tint, Offset(10.5f, 5.6f), Offset(13.5f, 5.6f), 1.6f, StrokeCap.Round)
                        drawLine(tint, Offset(11f, 18.6f), Offset(13f, 18.6f), 1.6f, StrokeCap.Round)
                    }
                    drawPath(parse("M19.4 9.6a3.4 3.4 0 0 1 0 4.8"), tint.copy(alpha = aInner), style = stroke)
                    drawPath(parse("M4.6 9.6a3.4 3.4 0 0 0 0 4.8"), tint.copy(alpha = aInner), style = stroke)
                    drawPath(parse("M21.6 7.6a6.4 6.4 0 0 1 0 8.8"), tint.copy(alpha = aOuter), style = stroke)
                    drawPath(parse("M2.4 7.6a6.4 6.4 0 0 0 0 8.8"), tint.copy(alpha = aOuter), style = stroke)
                }
                MeltOutputKind.Bluetooth -> {
                    drawPath(parse("M3.5 17v-4a8.5 8.5 0 0 1 14.6-5.9"), tint, style = stroke)
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(3f, 14f),
                        size = Size(4.4f, 6.6f),
                        cornerRadius = CornerRadius(1.8f, 1.8f),
                        style = Stroke(1.8f)
                    )
                    // v2 aBt: the rune blinks 1 → .35 → 1 over 1.6s.
                    val rune = phases?.let { tint.copy(alpha = meltBtAlpha(it.t1600)) } ?: tint
                    drawPath(parse("M14.6 14.2l5.2 4.2-2.6 2.2v-8.8l2.6 2.2-5.2 4.2"), rune, style = stroke)
                }
                MeltOutputKind.Buds -> {
                    // v2 aBud: each bud sways ±6° about its top; the right one is half a period behind.
                    val bud1 = parse("M8 4.5a3.2 3.2 0 0 0-3.2 3.2c0 1.8 1.4 3 2.4 3.3v8.2a1.2 1.2 0 0 0 2.4 0V7.4A3 3 0 0 0 8 4.5Z")
                    val bud2 = parse("M16 4.5a3.2 3.2 0 0 1 3.2 3.2c0 1.8-1.4 3-2.4 3.3v8.2a1.2 1.2 0 0 1-2.4 0V7.4A3 3 0 0 1 16 4.5Z")
                    val a1 = phases?.let { meltBudRot(it.t1800) } ?: 0f
                    val a2 = phases?.let { meltBudRot((it.t1800 + 0.5f) % 1f) } ?: 0f
                    withTransform({ translate(8f, 4.5f); rotate(a1, Offset.Zero); translate(-8f, -4.5f) }) {
                        drawPath(bud1, tint, style = stroke)
                    }
                    withTransform({ translate(16f, 4.5f); rotate(a2, Offset.Zero); translate(-16f, -4.5f) }) {
                        drawPath(bud2, tint, style = stroke)
                    }
                }
                MeltOutputKind.Wired -> {
                    drawPath(parse("M4 16v-3a8 8 0 0 1 16 0v3"), tint, style = stroke)
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(3.5f, 14f),
                        size = Size(4.5f, 6.5f),
                        cornerRadius = CornerRadius(1.8f, 1.8f),
                        style = Stroke(1.8f)
                    )
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(16f, 14f),
                        size = Size(4.5f, 6.5f),
                        cornerRadius = CornerRadius(1.8f, 1.8f),
                        style = Stroke(1.8f)
                    )
                    // v2 aNote: little notes float up and fade, second one half a period behind.
                    if (phases != null) {
                        val u1 = phases.t2200
                        val u2 = (u1 + 0.5f) % 1f
                        drawWiredNote(parse("M11 12.5v-3l2-.5"), u1, tint)
                        drawWiredNote(parse("M13 15v-3l2-.5"), u2, tint)
                    }
                }
                MeltOutputKind.Car -> {
                    drawPath(parse("M6.2 12 7.8 8.4A2 2 0 0 1 9.6 7.2h4.8a2 2 0 0 1 1.8 1.2l1.6 3.6"), tint, style = stroke)
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(3.5f, 12f),
                        size = Size(17f, 5.5f),
                        cornerRadius = CornerRadius(2f, 2f),
                        style = Stroke(1.8f)
                    )
                    drawLine(tint, Offset(6f, 17.5f), Offset(6f, 19.5f), 1.8f, StrokeCap.Round)
                    drawLine(tint, Offset(18f, 17.5f), Offset(18f, 19.5f), 1.8f, StrokeCap.Round)
                    drawCircle(tint, radius = 0.6f, center = Offset(7.5f, 14.8f))
                    drawCircle(tint, radius = 0.6f, center = Offset(16.5f, 14.8f))
                    // v2 aWave: roof arcs breathe (opacity .25→1, scale .85→1.05), outer one .18s behind.
                    if (phases != null) {
                        val u2 = (phases.t1400 + (1f - 0.1286f)) % 1f // .18 s of a 1.4 s loop ≈ 12.86%
                        withTransform({
                            translate(10f, 3.45f); scale(meltWaveScale(phases.t1400), meltWaveScale(phases.t1400), Offset.Zero); translate(-10f, -3.45f)
                        }) {
                            drawPath(parse("M10 4.2a3 3 0 0 1 4 0"), tint.copy(alpha = meltPulse40(phases.t1400, 0.25f, 1f)), style = stroke)
                        }
                        withTransform({
                            translate(8.4f, 1.55f); scale(meltWaveScale(u2), meltWaveScale(u2), Offset.Zero); translate(-8.4f, -1.55f)
                        }) {
                            drawPath(parse("M8.4 2.6a5.4 5.4 0 0 1 7.2 0"), tint.copy(alpha = meltPulse40(u2, 0.25f, 1f)), style = stroke)
                        }
                    } else {
                        drawPath(parse("M10 4.2a3 3 0 0 1 4 0"), tint.copy(alpha = 0.3f), style = stroke)
                        drawPath(parse("M8.4 2.6a5.4 5.4 0 0 1 7.2 0"), tint.copy(alpha = 0.3f), style = stroke)
                    }
                }
                MeltOutputKind.BtSpeaker -> {
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(6f, 2.8f),
                        size = Size(12f, 18.4f),
                        cornerRadius = CornerRadius(3f, 3f),
                        style = Stroke(1.8f)
                    )
                    // v2 aCone (.7s): the woofer breathes to .9 about its right edge.
                    val cone = phases?.let { meltConeScaleX(it.t700) } ?: 1f
                    withTransform({
                        translate(15.4f, 14.5f)
                        scale(cone, 1f, Offset.Zero)
                        translate(-15.4f, -14.5f)
                    }) {
                        drawCircle(tint, radius = 3.4f, center = Offset(12f, 14.5f), style = Stroke(1.8f))
                    }
                    drawCircle(tint, radius = 1.2f, center = Offset(12f, 7f), style = Stroke(1.6f))
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWiredNote(
    path: Path,
    u: Float,
    tint: Color
) {
    val alpha = meltNoteAlpha(u)
    if (alpha <= 0.01f) return
    val e = meltNoteEase(u)
    val stroke = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    withTransform({ translate(3f * e, 2f - 9f * e) }) {
        drawPath(path, tint.copy(alpha = alpha), style = stroke)
    }
}

/* ============================== Tap bursts ============================== */

@Composable
private fun MeltTapRing(
    pulse: Int,
    color: Color,
    maxRadius: Dp,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(pulse) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 620, easing = EaseOutCubic))
    }
    val p = progress.value
    if (p >= 1f) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val maxR = maxRadius.toPx()
        val r = maxR * (0.25f + 0.75f * p)
        val alpha = (1f - p).coerceIn(0f, 1f) * 0.9f
        if (alpha <= 0.01f) return@Canvas
        drawCircle(
            color = color.copy(alpha = alpha),
            radius = r,
            center = center,
            style = Stroke(width = 2.dp.toPx() * (1f - p * 0.6f))
        )
    }
}

@Composable
private fun MeltStreakFx(
    pulse: Int,
    direction: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(pulse) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 430, easing = EaseOutCubic))
    }
    val p = progress.value
    if (p >= 1f) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val eased = EaseOutCubic.transform(p)
        val alpha = (1f - p).coerceIn(0f, 1f) * 0.85f
        for (k in 0..3) {
            val yy = center.y + (k - 1.5f) * 9f
            val w = 26f + k * 6f
            val travel = (18f + 44f * eased) * direction
            val x0 = center.x + travel - direction * w
            drawLine(
                color = color.copy(alpha = alpha),
                start = Offset(x0, yy),
                end = Offset(x0 + direction * w * (1f - eased * 0.6f), yy),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        }
    }
}
