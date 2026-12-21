package com.yasuda.derbis.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.yasuda.derbis.R
import com.yasuda.derbis.feature.collab.CollabAvatarIcon
import com.yasuda.derbis.ui.components.derbisPressable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Immutable
internal data class OnboardingGlassTokens(
    val bg: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkSubtle: Color,
    val segOff: Color,
    val segOn: Color,
    val glassFill: Color,
    val cardFill: Color,
    val cardBorder: Color,
    val divider: Color,
    val pillInvBg: Color,
    val pillInvInk: Color,
    val rimTopLeft: Color,
    val rimMid: Color,
    val rimBottomRight: Color
)

@Composable
internal fun rememberOnboardingGlassTokens(lightProgress: Float): OnboardingGlassTokens {
    val p = lightProgress.coerceIn(0f, 1f)
    return remember(p) {
        OnboardingGlassTokens(
            bg = lerp(Color(0xFF000000), Color(0xFFF3F3F5), p),
            ink = lerp(Color(0xFFFFFFFF), Color(0xFF09090B), p),
            inkMuted = lerp(Color(0x94FFFFFF), Color(0x9409090B), p),
            inkSubtle = lerp(Color(0x70FFFFFF), Color(0x7009090B), p),
            segOff = lerp(Color(0x24FFFFFF), Color(0x2409090B), p),
            segOn = lerp(Color(0xFFFFFFFF), Color(0xFF09090B), p),
            glassFill = lerp(Color(0x5C18181C), Color(0x8FFFFFFF), p),
            cardFill = lerp(Color(0x0CFFFFFF), Color(0x0A09090B), p),
            cardBorder = lerp(Color(0x20FFFFFF), Color(0x1A09090B), p),
            divider = lerp(Color(0x14FFFFFF), Color(0x1409090B), p),
            pillInvBg = lerp(Color(0xFFFFFFFF), Color(0xFF09090B), p),
            pillInvInk = lerp(Color(0xFF000000), Color(0xFFFFFFFF), p),
            rimTopLeft = lerp(Color(0xF5FFFFFF), Color(0xFFFFFFFF), p),
            rimMid = lerp(Color(0x1CFFFFFF), Color(0x1A09090B), p),
            rimBottomRight = lerp(Color(0xF0FFFFFF), Color(0x3B09090B), p)
        )
    }
}

@Composable
internal fun OpticalLiquidGlassSurface(
    tokens: OnboardingGlassTokens,
    shape: Shape = RoundedCornerShape(24.dp),
    modifier: Modifier = Modifier,
    rimWidth: Dp = 1.5.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val rimBrush = remember(tokens.rimTopLeft, tokens.rimMid, tokens.rimBottomRight) {
        Brush.linearGradient(
            0.00f to tokens.rimTopLeft,
            0.18f to tokens.rimTopLeft.copy(alpha = 0.42f),
            0.44f to tokens.rimMid,
            0.66f to tokens.rimMid,
            0.86f to tokens.rimBottomRight.copy(alpha = 0.55f),
            1.00f to tokens.rimBottomRight
        )
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(tokens.glassFill, shape)
            .drawBehind {
                val radius = (size.maxDimension * 0.42f).coerceAtLeast(1f)
                if (size.width > 1f && size.height > 1f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(size.width * 0.08f, size.height * 0.12f),
                            radius = radius
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(size.width * 0.92f, size.height * 0.88f),
                            radius = radius
                        )
                    )
                }
            }
            .border(rimWidth, rimBrush, shape),
        content = content
    )
}

@Composable
internal fun OpticalLiquidGlassButton(
    text: String,
    tokens: OnboardingGlassTokens,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trailingArrow: Boolean = true
) {
    OpticalLiquidGlassSurface(
        tokens = tokens,
        shape = CircleShape,
        rimWidth = 1.6.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.56f }
            .derbisPressable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                color = tokens.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.15.sp
            )
            if (trailingArrow) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "→",
                    color = tokens.ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
internal fun OpticalLiquidGlassIconOrb(
    tokens: OnboardingGlassTokens,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    if (active) {
        Box(
            modifier = modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(tokens.pillInvBg, CircleShape)
                .derbisPressable(onClick = onClick),
            contentAlignment = Alignment.Center,
            content = content
        )
    } else {
        OpticalLiquidGlassSurface(
            tokens = tokens,
            shape = CircleShape,
            rimWidth = 1.3.dp,
            modifier = modifier
                .size(38.dp)
                .derbisPressable(onClick = onClick)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
                content = content
            )
        }
    }
}

@Composable
internal fun DerbisPrismaticLogo(
    size: Dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.derbis_prismatic_glass_logo),
        contentDescription = "Derbis",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.26f))
    )
}

@Composable
internal fun YoutubeMusicAuthenticIcon(
    size: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(
                Brush.linearGradient(listOf(Color(0xFF1B1B1F), Color(0xFF0C0C0E)))
            )
            .border(
                width = 1.4.dp,
                brush = Brush.linearGradient(
                    0f to Color.White.copy(alpha = 0.85f),
                    0.3f to Color.White.copy(alpha = 0.20f),
                    0.7f to Color.White.copy(alpha = 0.12f),
                    1f to Color.White.copy(alpha = 0.72f)
                ),
                shape = RoundedCornerShape(size * 0.28f)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.68f)) {
            val r = this.size.minDimension / 2f
            if (r <= 0.5f) return@Canvas
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF294D), Color(0xFFFF0033), Color(0xFFCC0022)),
                    center = Offset(center.x * 0.82f, center.y * 0.72f),
                    radius = (r * 1.35f).coerceAtLeast(1f)
                ),
                radius = r,
                center = center
            )
            drawCircle(
                color = Color.White,
                radius = r * 0.60f,
                center = center,
                style = Stroke(width = r * 0.105f)
            )
            val tri = Path().apply {
                moveTo(center.x - r * 0.17f, center.y - r * 0.30f)
                lineTo(center.x + r * 0.34f, center.y)
                lineTo(center.x - r * 0.17f, center.y + r * 0.30f)
                close()
            }
            drawPath(path = tri, color = Color.White)
        }
    }
}

internal fun collabAvatarVector(icon: CollabAvatarIcon): ImageVector = when (icon) {
    CollabAvatarIcon.Headphones -> Icons.Rounded.Headphones
    CollabAvatarIcon.Album -> Icons.Rounded.Album
    CollabAvatarIcon.Spark -> Icons.Rounded.AutoAwesome
    CollabAvatarIcon.Star -> Icons.Rounded.Star
    CollabAvatarIcon.Heart -> Icons.Rounded.Favorite
    CollabAvatarIcon.MusicNote -> Icons.Rounded.MusicNote
    CollabAvatarIcon.GraphicEq -> Icons.Rounded.GraphicEq
    CollabAvatarIcon.Bolt -> Icons.Rounded.Bolt
    CollabAvatarIcon.Pets -> Icons.Rounded.Pets
    CollabAvatarIcon.LocalFire -> Icons.Rounded.LocalFireDepartment
    CollabAvatarIcon.Crown -> Icons.Rounded.EmojiEvents
    CollabAvatarIcon.Mic -> Icons.Rounded.Mic
}

@Composable
internal fun AnimatedDerbisUserIcon(
    icon: CollabAvatarIcon,
    tint: Color,
    size: Dp,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalAnimationsEnabled.current && active
    if (!animationsEnabled) {
        Icon(
            imageVector = collabAvatarVector(icon),
            contentDescription = icon.label,
            tint = tint,
            modifier = modifier.size(size)
        )
        return
    }
    val transition = rememberInfiniteTransition(label = "user-icon-${icon.id}")
    val animModifier = when (icon) {
        CollabAvatarIcon.Album -> {
            val angle by transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing)),
                label = "vinyl-spin"
            )
            Modifier.graphicsLayer { rotationZ = angle }
        }
        CollabAvatarIcon.Headphones -> {
            val bob by transition.animateFloat(
                initialValue = -1f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "audio-bob"
            )
            Modifier.graphicsLayer {
                translationY = -1.8f * (bob + 1f)
                rotationZ = 4.5f * bob
            }
        }
        CollabAvatarIcon.Heart -> {
            val beat by transition.animateFloat(
                initialValue = 0.96f,
                targetValue = 1.15f,
                animationSpec = infiniteRepeatable(tween(720, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "heart-beat"
            )
            Modifier.graphicsLayer {
                scaleX = beat
                scaleY = beat
            }
        }
        CollabAvatarIcon.Spark -> {
            val pulse by transition.animateFloat(
                initialValue = 0.94f,
                targetValue = 1.14f,
                animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "spark-pulse"
            )
            val rot by transition.animateFloat(
                initialValue = -10f,
                targetValue = 14f,
                animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "spark-rot"
            )
            Modifier.graphicsLayer {
                scaleX = pulse
                scaleY = pulse
                rotationZ = rot
            }
        }
        CollabAvatarIcon.Star -> {
            val tilt by transition.animateFloat(
                initialValue = -8f,
                targetValue = 8f,
                animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "star-tilt"
            )
            Modifier.graphicsLayer { rotationZ = tilt }
        }
        CollabAvatarIcon.MusicNote -> {
            val lift by transition.animateFloat(
                initialValue = 0f,
                targetValue = -3.2f,
                animationSpec = infiniteRepeatable(tween(1150, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "note-lift"
            )
            Modifier.graphicsLayer {
                translationY = lift
                rotationZ = lift * 1.4f
            }
        }
        CollabAvatarIcon.GraphicEq -> {
            val eq by transition.animateFloat(
                initialValue = 0.86f,
                targetValue = 1.16f,
                animationSpec = infiniteRepeatable(tween(640, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "eq-scale"
            )
            Modifier.graphicsLayer { scaleY = eq }
        }
        CollabAvatarIcon.Bolt -> {
            val zip by transition.animateFloat(
                initialValue = 0.94f,
                targetValue = 1.12f,
                animationSpec = infiniteRepeatable(tween(880, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "bolt-zip"
            )
            Modifier.graphicsLayer {
                scaleX = zip
                scaleY = zip
                translationY = (1f - zip) * 8f
            }
        }
        CollabAvatarIcon.Pets -> {
            val tilt by transition.animateFloat(
                initialValue = -6f,
                targetValue = 6f,
                animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "cat-tilt"
            )
            Modifier.graphicsLayer { rotationZ = tilt }
        }
        CollabAvatarIcon.LocalFire -> {
            val stretch by transition.animateFloat(
                initialValue = 0.94f,
                targetValue = 1.10f,
                animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "flame-flicker"
            )
            Modifier.graphicsLayer {
                scaleY = stretch
                scaleX = 2f - stretch
            }
        }
        CollabAvatarIcon.Crown -> {
            val hover by transition.animateFloat(
                initialValue = 0f,
                targetValue = -3f,
                animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "crown-hover"
            )
            Modifier.graphicsLayer { translationY = hover }
        }
        CollabAvatarIcon.Mic -> {
            val breathe by transition.animateFloat(
                initialValue = 0.96f,
                targetValue = 1.09f,
                animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "mic-breathe"
            )
            Modifier.graphicsLayer {
                scaleX = breathe
                scaleY = breathe
            }
        }
    }
    Icon(
        imageVector = collabAvatarVector(icon),
        contentDescription = icon.label,
        tint = tint,
        modifier = modifier
            .size(size)
            .then(animModifier)
    )
}

private const val FISHEYE_LENS_AGSL = """
uniform shader content;
uniform float2 resolution;
uniform float strength;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(resolution, float2(1.0, 1.0));
    float2 p = uv * 2.0 - 1.0;
    float aspect = resolution.x / max(resolution.y, 1.0);
    p.x *= aspect;
    float r2 = dot(p, p);
    float factor = (1.0 - strength * 0.22) * (1.0 + strength * 0.40 * r2 + strength * 0.10 * r2 * r2);
    float2 warped = (p * factor);
    warped.x /= max(aspect, 0.001);
    float2 sampleUv = clamp(warped * 0.5 + 0.5, float2(0.001), float2(0.999));

    float dist = length(uv * 2.0 - 1.0);
    float ca = strength * 0.010 * dist * dist;
    float2 uvR = clamp(sampleUv + (uv - 0.5) * ca, float2(0.001), float2(0.999));
    float2 uvB = clamp(sampleUv - (uv - 0.5) * ca, float2(0.001), float2(0.999));

    half r = content.eval(uvR * resolution).r;
    half g = content.eval(sampleUv * resolution).g;
    half b = content.eval(uvB * resolution).b;
    half3 col = half3(r, g, b);

    float vig = 1.0 - strength * 0.30 * smoothstep(0.45, 1.38, dist);
    float lift = 1.0 + strength * 0.12 * (1.0 - smoothstep(0.0, 0.78, dist));
    col *= half(vig * lift);
    return half4(col, 1.0);
}
"""

private data class IntroArtistTile(
    val id: Int,
    val imageUrl: String
)

private val GOOGLE_WH_REGEX = Regex("=w\\d+-h\\d+[^/?&]*")
private val GOOGLE_S_REGEX = Regex("=s\\d+[^/?&]*")

private fun optimizeIntroArtworkUrl540p(url: String): String {
    val trimmed = url.trim()
    if (trimmed.isEmpty()) return trimmed
    return when {
        GOOGLE_WH_REGEX.containsMatchIn(trimmed) ->
            GOOGLE_WH_REGEX.replace(trimmed, "=w540-h540-l80-rj")
        GOOGLE_S_REGEX.containsMatchIn(trimmed) ->
            GOOGLE_S_REGEX.replace(trimmed, "=s540-c-k-c0x00ffffff-no-rj")
        trimmed.contains("i.ytimg.com/vi/") && trimmed.contains("maxresdefault") ->
            trimmed.replace("maxresdefault", "sddefault")
        else -> trimmed
    }
}

private fun buildUniqueDisjointArtistRows(
    artwork: Map<String, List<String>>,
    rows: Int = 5,
    colsPerRow: Int = 5
): List<List<IntroArtistTile>> {
    val uniqueUrls = artwork.values
        .flatten()
        .map(::optimizeIntroArtworkUrl540p)
        .filter { it.isNotEmpty() }
        .distinctBy { it.substringBefore('?').substringBefore('=').lowercase() }

    if (uniqueUrls.isEmpty()) return emptyList()

    val totalNeeded = rows * colsPerRow
    return List(rows) { r ->
        List(colsPerRow) { c ->
            val slot = r * colsPerRow + c
            val url = if (uniqueUrls.size >= totalNeeded) {
                uniqueUrls[slot]
            } else {
                val offset = (r * 3 + c) % uniqueUrls.size
                uniqueUrls[offset]
            }
            IntroArtistTile(id = slot, imageUrl = url)
        }
    }
}

@Composable
internal fun OnboardingIntroFullStage(
    artwork: Map<String, List<String>>,
    continueLabel: String,
    onContinue: () -> Unit
) {
    val animated = LocalAnimationsEnabled.current
    val darkTokens = rememberOnboardingGlassTokens(0f)

    val brandReveal = remember { Animatable(if (animated) 0f else 1f) }
    val brandTopProgress = remember { Animatable(if (animated) 0f else 1f) }
    val wallAlpha = remember { Animatable(if (animated) 0f else 1f) }
    val bottomAlpha = remember { Animatable(if (animated) 0f else 1f) }

    var activeLegalSheet by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(animated) {
        if (!animated) {
            brandReveal.snapTo(1f)
            brandTopProgress.snapTo(1f)
            wallAlpha.snapTo(1f)
            bottomAlpha.snapTo(1f)
            return@LaunchedEffect
        }
        brandReveal.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        delay(280)
        launch { brandTopProgress.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
        delay(180)
        launch { wallAlpha.animateTo(1f, tween(950, easing = FastOutSlowInEasing)) }
        delay(320)
        bottomAlpha.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
    }

    val artistRows = remember(artwork) { buildUniqueDisjointArtistRows(artwork) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040407))
    ) {
        if (artistRows.isNotEmpty()) {
            OnboardingFisheyeArtistWall(
                rows = artistRows,
                animated = animated,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = wallAlpha.value
                        val s = 1.06f - 0.06f * wallAlpha.value
                        scaleX = s
                        scaleY = s
                    }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color(0xCC040407),
                        0.20f to Color(0x38040407),
                        0.45f to Color(0x0A040407),
                        0.72f to Color(0x2E040407),
                        0.89f to Color(0xB8040407),
                        1.00f to Color(0xE6040407)
                    )
                )
        )

        val verticalBias = -0.82f * brandTopProgress.value
        val brandScale = (0.86f + 0.14f * brandReveal.value) * (1f - 0.18f * brandTopProgress.value)
        val letterSpaceSp = (13f - 6f * brandReveal.value).sp

        Box(
            modifier = Modifier
                .align(BiasAlignment(0f, verticalBias))
                .derbisSafeTopPadding()
                .graphicsLayer {
                    alpha = brandReveal.value
                    scaleX = brandScale
                    scaleY = brandScale
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "DERBIS",
                color = Color.White,
                fontSize = 36.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = letterSpaceSp
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .graphicsLayer {
                    alpha = bottomAlpha.value
                    translationY = (1f - bottomAlpha.value) * 36f
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Your sound, without limits.",
                color = Color.White,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp,
                lineHeight = 28.sp,
                textAlign = TextAlign.Center
            )

            OpticalLiquidGlassButton(
                text = continueLabel.ifBlank { "Continue" },
                tokens = darkTokens,
                onClick = onContinue,
                trailingArrow = false
            )

            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text(
                    text = "By continuing, you agree to our ",
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 11.sp
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(textDecoration = TextDecoration.Underline, fontWeight = FontWeight.SemiBold)) {
                            append("Terms & Conditions")
                        }
                    },
                    color = Color.White.copy(alpha = 0.94f),
                    fontSize = 11.sp,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { activeLegalSheet = "Terms & Conditions" }
                )
                Text(
                    text = " & ",
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 11.sp
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(textDecoration = TextDecoration.Underline, fontWeight = FontWeight.SemiBold)) {
                            append("Privacy Policy")
                        }
                    },
                    color = Color.White.copy(alpha = 0.94f),
                    fontSize = 11.sp,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { activeLegalSheet = "Privacy Policy" }
                )
            }
        }

        AnimatedVisibility(
            visible = activeLegalSheet != null,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(160))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { activeLegalSheet = null }
            )
        }

        AnimatedVisibility(
            visible = activeLegalSheet != null,
            enter = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val sheetTitle = activeLegalSheet.orEmpty()
            val sheetBody = if (sheetTitle == "Privacy Policy") {
                "Derbis respects your privacy. No account login is required, no personal analytics or tracking are collected, and your library, downloads, and preferences stay under your control on your device."
            } else {
                "By using Derbis, you agree to use the app responsibly for personal listening. Optional third-party media integrations remain subject to their respective terms."
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .background(Color(0xFF0B0B0E))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.24f))
                )
                Text(
                    text = sheetTitle,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = sheetBody,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                OpticalLiquidGlassButton(
                    text = "Got it",
                    tokens = darkTokens,
                    onClick = { activeLegalSheet = null },
                    trailingArrow = false
                )
            }
        }
    }
}

@Composable
private fun OnboardingFisheyeArtistWall(
    rows: List<List<IntroArtistTile>>,
    animated: Boolean,
    modifier: Modifier = Modifier
) {
    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(FISHEYE_LENS_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    BoxWithConstraints(modifier = modifier.clipToBounds()) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val cachedRenderEffect = remember(shader, widthPx, heightPx) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null && widthPx > 1f && heightPx > 1f) {
                runCatching {
                    shader.setFloatUniform("resolution", widthPx, heightPx)
                    shader.setFloatUniform("strength", 0.62f)
                    RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
                }.getOrNull()
            } else {
                null
            }
        }

        val rowCount = rows.size.coerceAtLeast(1)
        val tileSizeDp = maxHeight / rowCount
        val tileSizePx = with(density) { tileSizeDp.toPx() }
        val infinite = rememberInfiniteTransition(label = "intro-artist-wall")

        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (cachedRenderEffect != null) {
                        renderEffect = cachedRenderEffect
                    }
                }
        ) {
            rows.forEachIndexed { rowIndex, rowTiles ->
                val durationMs = 26_000 + (rowIndex % 3) * 5_500
                val progress = if (animated) {
                    infinite.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(tween(durationMs, easing = LinearEasing)),
                        label = "intro-row-$rowIndex"
                    ).value
                } else {
                    0f
                }
                val stripWidthPx = tileSizePx * rowTiles.size
                val dir = if (rowIndex % 2 == 0) -1f else 1f
                val offsetPx = if (dir < 0f) -progress * stripWidthPx else (progress - 1f) * stripWidthPx
                val doubledWidthDp = tileSizeDp * (rowTiles.size * 2)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(tileSizeDp)
                        .clipToBounds(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier
                            .requiredWidth(doubledWidthDp)
                            .fillMaxHeight()
                            .graphicsLayer { translationX = offsetPx }
                    ) {
                        repeat(2) {
                            rowTiles.forEach { tile ->
                                IntroBorderlessArtistTile(
                                    tile = tile,
                                    size = tileSizeDp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IntroBorderlessArtistTile(
    tile: IntroArtistTile,
    size: Dp
) {
    val context = LocalContext.current
    val request = remember(context, tile.imageUrl) {
        ImageRequest.Builder(context)
            .data(tile.imageUrl)
            .size(540, 540)
            .crossfade(220)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
    }
    Box(
        modifier = Modifier
            .size(size)
            .background(Color(0xFF060609))
    ) {
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}
