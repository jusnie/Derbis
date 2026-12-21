/*
 * The Liquid Glass "Background" sheet from the glass-skin mock, shaped as an inline settings
 * section for the Design category: mode picker, intensity/blur/brightness sliders with per-mode
 * gating, background motion switch, accent touch pad with swatches and "match artwork" auto, and
 * the custom image picker/removal. Real settings persisted through DerbisInterfaceSettings.
 */
package com.yasuda.derbis.ui

import android.net.Uri
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.yasuda.derbis.ui.theme.LiquidGlassGooEase
import com.yasuda.derbis.ui.theme.LiquidGlassGooTrail
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import com.yasuda.derbis.ui.theme.LiquidGlassPage
import com.yasuda.derbis.ui.theme.LiquidGlassSpring
import com.yasuda.derbis.ui.theme.liquidGlassSettingsTile
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.DerbisBackgroundMode
import com.yasuda.derbis.domain.DerbisInterfaceSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.unit.IntOffset
import java.io.File
import kotlin.math.roundToInt

// music-home.html: `.dsp .dcard.dpad/.dicons` — big, flat, dark cards:
// background rgba(18,19,24,.96), 1px rgba(255,255,255,.16), radius 30px.
private val SheetCard = Color(0xF2121318).copy(alpha = 0.96f)
private val SheetCardStrong = Color.White.copy(alpha = 0.10f)
private val SheetLine = Color.White.copy(alpha = 0.16f)
private val SheetDim = Color(0xFFA1A1AA)
private val SheetInk = Color(0xFFF5F5F7)

@Composable
internal fun GlassBackgroundSettingsSection(
    settings: DerbisInterfaceSettings,
    onSettings: (DerbisInterfaceSettings) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var importFailed by rememberSaveable { mutableStateOf(false) }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                val target = File(context.filesDir, "glass_background_${System.currentTimeMillis()}.jpg")
                val ok = runCatching {
                    val resolver = context.contentResolver
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                        ?: error("Cannot read the picked file")
                    check(bounds.outWidth > 0 && bounds.outHeight > 0) { "Not a decodable image" }
                    var sample = 1
                    while (bounds.outWidth / (sample * 2) >= 1080 && bounds.outHeight / (sample * 2) >= 1080) {
                        sample *= 2
                    }
                    val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sample }
                    val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOptions) }
                        ?: error("Cannot read the picked file")
                    val longest = maxOf(decoded.width, decoded.height)
                    var scaled: Bitmap? = null
                    try {
                        scaled = if (longest > 1080) {
                            val factor = 1080f / longest
                            val width = (decoded.width * factor).toInt().coerceAtLeast(1)
                            val height = (decoded.height * factor).toInt().coerceAtLeast(1)
                            Bitmap.createScaledBitmap(decoded, width, height, true)
                        } else {
                            decoded
                        }
                        java.io.FileOutputStream(target).use { output ->
                            check(scaled.compress(Bitmap.CompressFormat.JPEG, 82, output)) { "Failed to write background JPEG" }
                        }
                    } finally {
                        if (scaled != null && scaled !== decoded) scaled.recycle()
                        decoded.recycle()
                    }
                    context.filesDir.listFiles { file ->
                        file.name.startsWith("glass_background") && file.name.endsWith(".jpg") && file != target
                    }?.forEach { old -> runCatching { old.delete() } }
                }.isSuccess
                if (ok) target.absolutePath else {
                    runCatching { target.delete() }
                    null
                }
            }
            if (savedPath != null) {
                importFailed = false
                onSettings(settings.copy(glassBackgroundMode = DerbisBackgroundMode.CustomImage, glassBackgroundImage = savedPath))
            } else {
                importFailed = true
            }
        }
    }

    val mode = settings.glassBackgroundMode
    val showIntensity = mode == DerbisBackgroundMode.Glow || mode == DerbisBackgroundMode.Animated || mode == DerbisBackgroundMode.ArtworkBlur
    val showBlur = mode == DerbisBackgroundMode.ArtworkBlur || mode == DerbisBackgroundMode.CustomImage
    val showAccent = mode != DerbisBackgroundMode.CustomImage
    val showImageControls = mode == DerbisBackgroundMode.CustomImage

    val sectionCard: @Composable (content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) -> Unit = { content ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(SheetCard)
                .border(1.dp, SheetLine, RoundedCornerShape(30.dp))
                .padding(14.dp)
        ) { content() }
    }

    // music-home.html `.dbgsec` — a .dr tile header (purple palette glyph, title, live
    // subtitle "<Mode> · Tap to customize", chevron that rotates 90° when open) over a
    // grid-rows collapse (`.dcoll`), closed by default.
    var expanded by rememberSaveable { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = tween(350, easing = LiquidGlassSpring),
        label = "dsBg-chevron"
    )
    // The .dr tile and the collapsible artwork use the same accent pair as the background
    // field: the manual hue/lightness override, or the fallback #8b5cf6 when set to auto.
    val accentPair = androidx.compose.runtime.remember(settings.glassAccentHue, settings.glassAccentLightness) {
        resolveGlassAccents(settings, Color(0xFF8B5CF6))
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSettingsTile(RoundedCornerShape(22.dp), accentPair.primary, accentPair.secondary)
                .clickable { expanded = !expanded }
                .padding(start = 14.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFD48CFF), Color(0xFFA54BE0)),
                            start = androidx.compose.ui.geometry.Offset(0f, 0f),
                            end = androidx.compose.ui.geometry.Offset(14.3f, 39.4f)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Icon(
                    Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Background",
                    color = SheetInk,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = mode.label + " · Tap to customize",
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 13.sp
                )
            }
            androidx.compose.material3.Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = if (expanded) "Collapse background settings" else "Expand background settings",
                tint = Color.White.copy(alpha = 0.62f),
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = chevronRotation }
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(animationSpec = tween(500, easing = LiquidGlassPage), expandFrom = Alignment.Top) + fadeIn(tween(350)),
            exit = shrinkVertically(animationSpec = tween(450, easing = LiquidGlassPage), shrinkTowards = Alignment.Top) + fadeOut(tween(300))
        ) {
            Column {
                // .dbgp — the one-line description, dim, indented under the tile.
                Text(
                    text = "Choose how the black backdrop looks.",
                    color = SheetDim,
                    fontSize = 13.5.sp,
                    modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 2.dp, bottom = 10.dp)
                )
        sectionCard {
            // Mode segmented control — music-home.html `.seg`: 4px padding on white@.07,
            // 16px radius, 40px cells, white goo pill that slides between cells.
            GooeySegmentedControl(
                options = DerbisBackgroundMode.entries.map { it.label },
                selectedIndex = DerbisBackgroundMode.entries.indexOf(mode),
                onSelect = { selectedIndex ->
                    val option = DerbisBackgroundMode.entries[selectedIndex]
                    onSettings(settings.copy(glassBackgroundMode = option))
                    if (option == DerbisBackgroundMode.CustomImage && settings.glassBackgroundImage.isBlank()) {
                        pickImage.launch(arrayOf("image/*"))
                    }
                }
            )

            if (showImageControls) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SheetButton(
                        text = if (settings.glassBackgroundImage.isNotBlank()) "Change image" else "Choose image",
                        primary = true
                    ) { pickImage.launch(arrayOf("image/*")) }
                    SheetButton(
                        text = "Remove",
                        primary = false,
                        enabled = settings.glassBackgroundImage.isNotBlank()
                    ) {
                        val toDelete = settings.glassBackgroundImage
                        scope.launch(Dispatchers.IO) { runCatching { File(toDelete).delete() } }
                        onSettings(settings.copy(glassBackgroundImage = "", glassBackgroundMode = DerbisBackgroundMode.Glow))
                    }
                }
                if (importFailed) {
                    Spacer(Modifier.height(6.dp))
                    Text("Couldn't load that image. Try another one.", color = Color(0xFFFF8A80), fontSize = 12.sp)
                }
            }

            if (showIntensity) {
                SheetSlider(
                    label = "Intensity",
                    value = settings.glassBackgroundIntensity,
                    range = 20..100,
                    suffix = "%",
                    accent = accentPair.primary
                ) { onSettings(settings.copy(glassBackgroundIntensity = it)) }
            }
            if (showBlur) {
                SheetSlider(
                    label = "Blur",
                    value = settings.glassBackgroundBlur,
                    range = 0..80,
                    suffix = "px",
                    accent = accentPair.primary
                ) { onSettings(settings.copy(glassBackgroundBlur = it)) }
            }
            SheetSlider(
                label = "Brightness",
                value = settings.glassBackgroundBrightness,
                range = 15..100,
                suffix = "%",
                accent = accentPair.primary
            ) { onSettings(settings.copy(glassBackgroundBrightness = it)) }

            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSettings(settings.copy(glassBackgroundMotion = !settings.glassBackgroundMotion)) }
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    text = "Background motion",
                    color = SheetInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                com.yasuda.derbis.ui.theme.SkinSwitch(checked = settings.glassBackgroundMotion)
            }

            if (showAccent) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Accent color",
                    color = SheetInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                AccentTouchPad(settings, onSettings)
                Spacer(Modifier.height(10.dp))
                AccentSwatches(settings, onSettings)
            }
        }
            }
        }
    }
}

@Composable
private fun SheetButton(
    text: String,
    primary: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (primary) Color.White else SheetCardStrong)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (primary) Color.Black else SheetInk,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SheetSlider(
    label: String,
    value: Int,
    range: IntRange,
    suffix: String,
    accent: Color,
    onValue: (Int) -> Unit
) {
    Spacer(Modifier.height(12.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = SheetInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(78.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onValue(it.roundToInt().coerceIn(range.first, range.last)) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
            )
        )
        Text(
            text = "$value$suffix",
            color = SheetDim,
            fontSize = 12.sp,
            modifier = Modifier.width(38.dp)
        )
    }
}

/** 2D hue/lightness pad: horizontal axis hue 0..360, vertical axis 80..25 lightness. */
@Composable
private fun AccentTouchPad(
    settings: DerbisInterfaceSettings,
    onSettings: (DerbisInterfaceSettings) -> Unit
) {
    val hue = (settings.glassAccentHue.takeIf { it >= 0 } ?: 265).toFloat()
    val lightness = settings.glassAccentLightness.toFloat()

    fun padSet(x: Float, y: Float, padWidth: Float, padHeight: Float) {
        val h = ((x / padWidth).coerceIn(0f, 1f) * 360f).roundToInt()
        val l = (80f - (y / padHeight).coerceIn(0f, 1f) * 55f).roundToInt().coerceIn(25, 80)
        onSettings(settings.copy(glassAccentHue = h, glassAccentLightness = l))
    }

    var padSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }
    val hueBrush = Brush.horizontalGradient(
        colors = listOf(0, 60, 120, 180, 240, 300, 360).map { degrees ->
            Color(android.graphics.Color.HSVToColor(floatArrayOf(degrees.toFloat(), 0.85f, 0.55f)))
        }
    )
    val lumaOverlay = Brush.verticalGradient(
        colors = listOf(Color.White.copy(alpha = 0.85f), Color.Transparent, Color.Black.copy(alpha = 0.70f))
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(124.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(hueBrush)
            .background(lumaOverlay)
            .border(1.dp, SheetLine, RoundedCornerShape(18.dp))
            .pointerInput(settings.glassAccentHue, settings.glassAccentLightness) {
                val w = size.width.toFloat()
                val h = size.height.toFloat()
                detectTapGestures { offset -> padSet(offset.x, offset.y, w, h) }
            }
            .pointerInput(settings.glassAccentHue, settings.glassAccentLightness) {
                val w = size.width.toFloat()
                val h = size.height.toFloat()
                detectDragGestures { change: PointerInputChange, _ ->
                    change.consume()
                    padSet(change.position.x, change.position.y, w, h)
                }
            }
            .onGloballyPositioned { coordinates -> padSize = androidx.compose.ui.geometry.Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()) }
    ) {
        if (padSize != androidx.compose.ui.geometry.Size.Zero) {
            val w = padSize.width
            val h = padSize.height
            val x = (hue / 360f) * w
            val y = ((80f - lightness) / 55f) * h
            Box(
                modifier = Modifier
                    .offset { IntOffset((x - 13f).roundToInt(), (y - 13f).roundToInt()) }
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(
                        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.85f, lightness / 100f)))
                    )
                    .border(3.dp, Color.White, CircleShape)
            )
        }
    }
}

@Composable
private fun AccentSwatches(
    settings: DerbisInterfaceSettings,
    onSettings: (DerbisInterfaceSettings) -> Unit
) {
    val swatches = listOf(
        0 to 55, 28 to 55, 50 to 52, 150 to 45, 190 to 50, 265 to 62, 330 to 58
    )
    val auto = settings.glassAccentHue < 0
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        // Auto — follow the artwork/theme accent
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    Brush.sweepGradient(
                        listOf(
                            Color(0xFFF97316), Color(0xFFFACC15), Color(0xFF34D399),
                            Color(0xFF22D3EE), Color(0xFF8B5CF6), Color(0xFFF43F5E), Color(0xFFF97316)
                        )
                    )
                )
                .border(if (auto) 3.dp else 1.5.dp, if (auto) Color.White else SheetLine, CircleShape)
                .clickable { onSettings(settings.copy(glassAccentHue = -1)) }
        )
        swatches.forEach { (swatchHue, swatchLightness) ->
            val selected = settings.glassAccentHue == swatchHue && settings.glassAccentLightness == swatchLightness
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        Color(android.graphics.Color.HSVToColor(floatArrayOf(swatchHue.toFloat(), 0.85f, swatchLightness / 100f)))
                    )
                    .border(if (selected) 3.dp else 1.5.dp, if (selected) Color.White else SheetLine, CircleShape)
                    .clickable {
                        onSettings(
                            settings.copy(
                                glassAccentHue = swatchHue,
                                glassAccentLightness = swatchLightness
                            )
                        )
                    }
            )
        }
    }
}


/**
 * music-home.html `.seg` — a 4px-padded white@.07 track with a white pill that slides
 * between cells (`.seg .goo i`, two blobs chasing each other; the mock's SVG metaball
 * filter was removed — it blew out on-device; idle end state is identical). Below the
 * motion setting the pill snaps.
 */
@Composable
private fun GooeySegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val animated = LocalAnimationsEnabled.current
    var trackWidth by remember { mutableStateOf(0) }
    val cellWidth = remember(trackWidth, options.size) {
        if (trackWidth <= 0) 0f else (trackWidth - 8f - 4f * (options.size - 1)) / options.size
    }
    val targetX = 4f + selectedIndex * (cellWidth + 4f)
    val specMain = if (animated) tween<Float>(durationMillis = 400, easing = LiquidGlassGooEase) else androidx.compose.animation.core.snap()
    val specTrail = if (animated) tween<Float>(durationMillis = 750, easing = LiquidGlassGooTrail) else androidx.compose.animation.core.snap()
    val mainX by animateFloatAsState(targetX, specMain, label = "goo-main")
    val trailX by animateFloatAsState(targetX, specTrail, label = "goo-trail")

    Box(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .onGloballyPositioned { trackWidth = it.size.width }
    ) {
        if (cellWidth > 0f) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(48.dp)) {
                val cellHeightPx = size.height - 8f
                val corner = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx())
                drawRoundRect(
                    Color.White,
                    androidx.compose.ui.geometry.Offset(trailX, 4f),
                    androidx.compose.ui.geometry.Size(cellWidth, cellHeightPx),
                    corner
                )
                drawRoundRect(
                    Color.White,
                    androidx.compose.ui.geometry.Offset(mainX, 4f),
                    androidx.compose.ui.geometry.Size(cellWidth, cellHeightPx),
                    corner
                )
            }
        }
        Row(Modifier.matchParentSize().padding(4.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (selected) Color.Black else SheetDim,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
