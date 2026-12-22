package com.yasuda.derbis.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.activity.compose.BackHandler
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.DerbisSkin
import com.yasuda.derbis.ui.LocalNavArtworkSeed
import com.yasuda.derbis.ui.components.DerbisBackButton
import com.yasuda.derbis.ui.derbisSafeTopPadding
import com.yasuda.derbis.ui.i18n.DerbisSkinStrings
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.i18n.homeStudioCopy
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import kotlinx.coroutines.launch

/**
 * The Liquid Glass skin showcase — music-home.html `.skp`. A full-screen page: two-blob hero
 * with a floating pair of skin sketches and a pointer-tracked glare, a skin carousel with
 * dots and an Apply button (or "In use" once applied), plus the reset-to-default affordance.
 * LG skin only.
 */
@Composable
internal fun DerbisSkinShowcaseOverlay(
    applied: DerbisSkin,
    onApply: (DerbisSkin) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val strings = LocalDerbisStrings.current
    val studioCopy = strings.homeStudioCopy
    val code = strings.code
    val lgSeed = LocalNavArtworkSeed.current
    val accent = lgSeed?.primary ?: LiquidGlassAccentFallback
    val a2 = lgSeed?.secondary ?: LiquidGlassAccentFallback2

    var preview by remember { mutableStateOf(applied) }
    LaunchedEffect(applied) { preview = applied }

    val density = LocalDensity.current
    val scroll = rememberScrollState()
    var tilt by remember { mutableStateOf(Offset.Zero) }
    var glare by remember { mutableStateOf(Offset(0.3f, 0.05f)) }

    val resetToDefault: () -> Unit = { onApply(DerbisSkin.Default) }
    val skinNames = remember { DerbisSkin.entries.joinToString(" · ") { it.displayName() } }
    val previewTitle = preview.displayName()
    val isApplied = preview == applied

    Box(
        modifier = Modifier
            .fillMaxSize()
            .liquidGlassSettingsBackdrop(accent, a2, expanded = true)
            .derbisSafeTopPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 16.dp)
        ) {
            // .sk-t
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)) {
                DerbisBackButton(onClick = onClose, contentDescription = strings.back)
                Spacer(modifier = Modifier.width(4.dp))
            }
            Column(modifier = Modifier.padding(start = 4.dp)) {
                Text(
                    DerbisSkinStrings.forCode(code).title,
                    color = LiquidGlassInk,
                    fontSize = 34.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.68).sp,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    skinNames,
                    color = LiquidGlassDim,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // .skh — the preview hero: two accent blobs, a tracked glare and the floating sketches.
            val blob = remember(preview) { blobColors(preview) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp)
                    .height(380.dp)
                    .clip(RoundedCornerShape(36.dp))
                    .drawBehind {
                        drawRect(LiquidGlassPanelDeep)
                        drawRect(
                            Brush.radialGradient(
                                listOf(blob.first.copy(alpha = 0.85f), Color.Transparent),
                                center = Offset(size.width * 0.08f, size.height * 0.12f),
                                radius = size.width * 0.72f
                            )
                        )
                        drawRect(
                            Brush.radialGradient(
                                listOf(blob.second.copy(alpha = 0.80f), Color.Transparent),
                                center = Offset(size.width * 0.92f, size.height * 0.95f),
                                radius = size.width * 0.72f
                            )
                        )
                        // .skh .gl — the pointer-tracked glare
                        drawRect(
                            Brush.radialGradient(
                                listOf(Color.White.copy(alpha = 0.20f), Color.Transparent),
                                center = Offset(glare.x * size.width, glare.y * size.height),
                                radius = size.width * 0.45f
                            )
                        )
                    }
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(36.dp))
                    .liquidGlassRim(RoundedCornerShape(36.dp), sheenTop = 0.54f, sheenBottom = 0.18f)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                val pos = event.changes.firstOrNull { it.id == down.id }?.position
                                val w = size.width.toFloat()
                                val hPx = size.height.toFloat()
                                if (pos != null && w > 0f && hPx > 0f) {
                                    val nx = (pos.x / w).coerceIn(0f, 1f)
                                    val ny = (pos.y / hPx).coerceIn(0f, 1f)
                                    tilt = Offset((nx - 0.5f) * 18f, -(ny - 0.5f) * 14f)
                                    glare = Offset(nx, ny)
                                }
                            } while (event.changes.any { it.pressed })
                            tilt = Offset.Zero
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                // .skpill — Preview while drafting, In use once applied.
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                        .height(30.dp)
                        .background(Color(0xFF0A0A14).copy(alpha = 0.42f), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    val pillOn = isApplied
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(if (pillOn) Color(0xFF34D399) else Color(0xFFFFB84D), CircleShape)
                    )
                    Text(
                        if (pillOn) studioCopy.inUse else studioCopy.preview,
                        color = LiquidGlassInk,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp
                    )
                }
                // .skst — two floating sketches, home behind and player in front, with 3D tilt.
                val cameraDistance = 10f * density.density
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            rotationY = tilt.x
                            rotationX = tilt.y
                            this.cameraDistance = cameraDistance
                        },
                    contentAlignment = Alignment.Center
                ) {
                    SkinPhonePreview(
                        preview,
                        14.dp,
                        Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 46.dp, top = 12.dp)
                            .size(width = 116.dp, height = 252.dp)
                            .graphicsLayer { rotationZ = -8f; alpha = 0.92f }
                    )
                    SkinPhonePreview(
                        preview,
                        14.dp,
                        Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 46.dp, bottom = 4.dp)
                            .size(width = 128.dp, height = 278.dp)
                            .graphicsLayer { shadowElevation = 24f }
                    )
                }
            }

            // .sk-info
            Column(
                modifier = Modifier.padding(horizontal = 4.dp).padding(top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    previewTitle,
                    color = LiquidGlassInk,
                    fontSize = 26.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.52).sp,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    skinBodyFor(preview, code),
                    color = LiquidGlassDim,
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp
                )
            }

            // .skrow + .skdots
            val skins = DerbisSkin.entries
            val initialIndex = remember(applied) { skins.indexOf(applied).coerceAtLeast(0) }
            val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
            val carouselScope = rememberCoroutineScope()
            LazyRow(
                state = listState,
                flingBehavior = rememberSnapFlingBehavior(listState),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
            ) {
                items(skins.size, key = { skins[it].name }) { index ->
                    val skin = skins[index]
                    val isSelected = skin == preview
                    val isOn = skin == applied
                    Box(
                        modifier = Modifier
                            .width(138.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(Color.White.copy(alpha = if (isSelected) 0.14f else 0.05f))
                            .border(
                                1.5.dp,
                                if (isSelected) accent else Color.White.copy(alpha = 0.16f),
                                RoundedCornerShape(28.dp)
                            )
                            .clickable(role = Role.RadioButton) {
                                preview = skin
                                carouselScope.launch { listState.animateScrollToItem(index) }
                            }
                            .padding(9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SkinPhonePreview(
                                skin,
                                18.dp,
                                Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(18.dp))
                            )
                            Text(
                                skin.displayName(),
                                color = LiquidGlassInk,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isOn) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(24.dp)
                                    .background(Color(0xFF34D399), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF05281C), modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(skins.size) { index ->
                    val on = skins[index] == preview
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp, vertical = 4.dp)
                            .height(6.dp)
                            .width(if (on) 20.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (on) accent else Color.White.copy(alpha = 0.28f))
                    )
                }
            }

            // .sknote — the localized managed-appearance caption, only once applied.
            if (isApplied) {
                Text(
                    DerbisSkinStrings.managedForCode(code, previewTitle),
                    color = LiquidGlassDim,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 14.dp, bottom = 4.dp)
                )
            }

            // .skbtn — Apply, or the inert "In use" state. The accent gradient follows the
            // artwork, like every other accent in the skin.
            if (isApplied) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .height(54.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(22.dp)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(studioCopy.inUse, color = Color(0xFF34D399), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .height(54.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(accent.copy(alpha = 1f), accent)
                            )
                        )
                        .clickable(role = Role.Button) { onApply(preview) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        studioCopy.apply,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // The reset affordance, only when the applied skin is not Derbis Default.
            if (applied != DerbisSkin.Default) {
                Spacer(modifier = Modifier.height(4.dp))
                if (isApplied) {
                    TextButton(onClick = resetToDefault) {
                        Text(DerbisSkin.Default.displayName(), color = Color.White.copy(alpha = 0.78f))
                    }
                } else {
                    SkinManagedNotice(resetToDefault)
                }
            }
            Spacer(modifier = Modifier.height(36.dp))
        }
    }
}

/** `.skp` blob pair per skin (the reference hexes). */
private fun blobColors(skin: DerbisSkin): Pair<Color, Color> = when (skin) {
    DerbisSkin.Default -> Color(0xFFFA2E47) to Color(0xFF1A1A1E)
    DerbisSkin.Pixel -> Color(0xFFAAC7FF) to Color(0xFF6E56CF)
    DerbisSkin.LiquidGlass -> Color(0xFF6AA6FF) to Color(0xFFD36BFF)

    DerbisSkin.SpotifyStyle -> Color(0xFF1ED760) to Color(0xFF3B4A8A)
    DerbisSkin.AppleMusicStyle -> Color(0xFF377AFF) to Color(0xFF141218)
    DerbisSkin.TidalStyle -> Color(0xFFFFFFFF) to Color(0xFF1C1C1C)
    DerbisSkin.YouTubeMusicStyle -> Color(0xFFFF2E4D) to Color(0xFF7A0F1F)
}
