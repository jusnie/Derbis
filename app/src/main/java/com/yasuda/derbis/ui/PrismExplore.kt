package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yasuda.derbis.ui.components.DerbisGlassIntensity
import com.yasuda.derbis.ui.components.derbisGlass
import com.yasuda.derbis.ui.components.derbisPressable
import com.yasuda.derbis.ui.theme.*
import com.yasuda.derbis.domain.Track

@Composable
internal fun RowScope.PrismMoodTile(label: String, portrait: String, active: Boolean, onClick: () -> Unit, onMix: (() -> Unit)?, mixLabel: String, onPortraitError: () -> Unit = {}) {
    when {
        DerbisIsTidal -> TidalCategoryTile(label, Modifier.weight(1f), active, onMix, onClick)

        DerbisIsSpotify -> SpotifyBrowseTile(
            label, portrait, Modifier.weight(1f).height(100.dp), active = active,
            onLongClick = onMix, onLongClickLabel = mixLabel.takeIf { onMix != null }, onArtworkError = onPortraitError, onClick = onClick
        )

        DerbisIsYouTubeMusic -> YouTubeMusicMoodTile(label, exploreCategoryPalette(label).first, onClick, Modifier.weight(1f), onMix)
        DerbisIsAppleMusic -> AppleMusicCategoryTile(label, portrait, active, onClick, onMix, mixLabel, onPortraitError, Modifier.weight(1f))
        else -> PrismFacetMoodTile(label, portrait, active, onClick, onMix, mixLabel, onPortraitError)
    }
}

@Composable
private fun RowScope.PrismFacetMoodTile(label: String, portrait: String, active: Boolean, onClick: () -> Unit, onMix: (() -> Unit)?, mixLabel: String, onPortraitError: () -> Unit) {
    val shape = PrismDesign.cut(PrismDesign.surfaceCorner)
    val hasPortrait = portrait.isNotBlank()
    val moodSurface = if (DerbisIsLiquidGlass) {
        Modifier.derbisGlass(
            shape = shape,
            baseTint = if (active) DerbisCyan else DerbisPanelSoft,
            fallbackColor = DerbisPanel.copy(alpha = 0.76f),
            fallbackBorderColor = Color.White.copy(alpha = if (active) 0.56f else 0.32f),
            intensity = if (active) DerbisGlassIntensity.Standard else DerbisGlassIntensity.Subtle,
            artworkTint = DerbisActivePalette.cyan
        )
    } else {
        Modifier.background(if (hasPortrait) DerbisPanelSoft else DerbisPanel)
    }
    Box(
        Modifier.weight(1f).aspectRatio(1.05f).clip(shape)
            .then(moodSurface)
            .then(if (active) Modifier.border(2.dp, DerbisCyan, shape) else Modifier)
            .semantics { selected = active }
            .derbisPressable(onClick = onClick, onClickLabel = label, role = Role.Button, onLongClick = onMix, onLongClickLabel = if (onMix != null) mixLabel else null)
    ) {
        if (hasPortrait) {
            AsyncImage(portrait, contentDescription = null, contentScale = ContentScale.Crop, onError = { onPortraitError() }, modifier = Modifier.fillMaxSize())
            if (DerbisIsLiquidGlass) {
                Box(
                    Modifier.fillMaxSize().derbisGlass(
                        shape = shape,
                        baseTint = DerbisPanelSoft,
                        fallbackColor = DerbisPanel.copy(alpha = 0.58f),
                        fallbackBorderColor = Color.Transparent,
                        intensity = DerbisGlassIntensity.Subtle,
                        artworkTint = DerbisActivePalette.cyan,
                        borderWidth = 0.dp
                    )
                )
            }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.82f))))
        } else {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(PrismAccent.Tint, Color.Transparent))))
        }
        if (active) Box(Modifier.align(Alignment.TopEnd).padding(12.dp).size(10.dp).clip(CircleShape).background(PrismAccent.gradient()))
        Text(
            label, color = if (hasPortrait) Color.White else DerbisText, style = MaterialTheme.typography.titleMedium,
            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)
        )
    }
}

@Composable
internal fun PrismFreshRelease(track: Track, title: String, subtitle: String, label: String, enabled: Boolean, onOpen: () -> Unit, actions: @Composable () -> Unit) {
    if (DerbisIsSpotify) {
        SpotifyReleaseCard(track, title, subtitle, label, enabled, onOpen, actions)
        return
    }

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(PrismDesign.artworkCorner))
            .derbisPressable(onClick = onOpen, enabled = enabled, onClickLabel = label, role = Role.Button),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(PrismDesign.artworkCorner))) { CoverImage(track, Modifier.fillMaxSize(), highRes = true) }
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = DerbisText, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = DerbisMuted, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            actions()
        }
    }
}
