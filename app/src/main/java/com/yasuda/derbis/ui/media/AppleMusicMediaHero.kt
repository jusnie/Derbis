package com.yasuda.derbis.ui.media

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import com.yasuda.derbis.ui.derbisSafeTopPadding
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.ui.components.DerbisLoadingIndicator
import com.yasuda.derbis.ui.AppleMusicSkinDesign
import com.yasuda.derbis.ui.theme.AppleMusicDesign

internal fun appleMusicMediaColors(): ImmersiveMediaColors = ImmersiveMediaColors(
    fieldTop = AppleMusicDesign.background, fieldMid = AppleMusicDesign.background, base = AppleMusicDesign.background,
    content = AppleMusicDesign.label, contentMuted = AppleMusicDesign.secondaryLabel, accent = AppleMusicSkinDesign.actionAccent,
    actionStart = AppleMusicDesign.fill, actionEnd = AppleMusicDesign.fill, actionContent = AppleMusicSkinDesign.actionAccent,
    secondaryFill = AppleMusicDesign.fill, hairline = AppleMusicDesign.separator
)

@Composable
internal fun AppleMusicMediaHero(
    title: String, overline: String, subtitle: String, metadata: String, colors: ImmersiveMediaColors,
    viewportWidth: Dp, topBarHeight: Dp, onSubtitleClick: (() -> Unit)?, actions: @Composable () -> Unit,
    artwork: @Composable BoxScope.() -> Unit, modifier: Modifier
) {
    Column(modifier.fillMaxWidth().background(colors.base).padding(top = topBarHeight), horizontalAlignment = Alignment.CenterHorizontally) {
        val art = min((viewportWidth - 32.dp).coerceAtLeast(0.dp), 300.dp)
        Box(
            Modifier.padding(top = 10.dp).size(art)
                .shadow(18.dp, AppleMusicDesign.artworkShape, clip = false, ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.26f))
                .clip(AppleMusicDesign.artworkShape).background(AppleMusicDesign.placeholder)
                .border(0.5.dp, AppleMusicDesign.artworkStroke, AppleMusicDesign.artworkShape)
        ) { artwork() }
        Text(
            title, color = colors.content, style = MaterialTheme.typography.titleLarge.copy(fontFamily = AppleMusicSkinDesign.font, fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 15.dp).semantics { heading() }
        )
        if (subtitle.isNotBlank()) {
            Text(
                subtitle, color = colors.accent, style = MaterialTheme.typography.titleLarge.copy(fontFamily = AppleMusicSkinDesign.font, fontSize = 23.sp, lineHeight = 29.sp, fontWeight = FontWeight.Normal),
                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp)
                    .then(if (onSubtitleClick != null) Modifier.clickable(role = Role.Button, onClick = onSubtitleClick) else Modifier)
            )
        }
        val caption = listOf(overline, metadata).filter(String::isNotBlank).joinToString(" · ")
        if (caption.isNotBlank()) {
            Text(
                caption.uppercase(), color = colors.contentMuted, style = MaterialTheme.typography.labelSmall.copy(fontFamily = AppleMusicSkinDesign.font),
                textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp)
            )
        }
        Box(Modifier.fillMaxWidth().padding(16.dp)) { actions() }
        HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp, color = AppleMusicDesign.separator)
    }
}

@Composable
internal fun AppleMusicMediaActionRow(
    primary: ImmersiveMediaPrimaryAction, shuffleLabel: String,
    shuffleEnabled: Boolean, onShuffle: () -> Unit, modifier: Modifier
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            AppleMediaPill(primary.label, primary.icon, primary.enabled, primary.loading, primary.contentDescription, primary.onClick, Modifier.weight(1f))
            AppleMediaPill(shuffleLabel, Icons.Rounded.Shuffle, shuffleEnabled, false, shuffleLabel, onShuffle, Modifier.weight(1f))
        }

    }
}

@Composable
private fun AppleMediaPill(
    label: String, icon: ImageVector, enabled: Boolean, loading: Boolean, description: String, onClick: () -> Unit, modifier: Modifier
) {
    Row(
        modifier.heightIn(min = 50.dp).clip(AppleMusicSkinDesign.actionShape).background(AppleMusicDesign.fill)
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }.padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
    ) {
        if (loading) DerbisLoadingIndicator(color = AppleMusicSkinDesign.actionAccent, modifier = Modifier.size(20.dp))
        else Icon(icon, null, tint = if (enabled) AppleMusicSkinDesign.actionAccent else AppleMusicDesign.tertiaryLabel, modifier = Modifier.size(30.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            label, color = if (enabled) AppleMusicSkinDesign.actionAccent else AppleMusicDesign.tertiaryLabel,
            fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
        )
    }
}

/** Reference-only chrome: 30dp circular drawing within a 48dp accessible target. */
@Composable
internal fun AppleReferenceMediaIcon(icon: ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    IconButton(onClick, enabled = enabled, modifier = Modifier.size(48.dp)) {
        Box(Modifier.size(30.dp).clip(androidx.compose.foundation.shape.CircleShape).background(AppleMusicDesign.fill), contentAlignment = Alignment.Center) {
            Icon(icon, label, tint = if (enabled) AppleMusicSkinDesign.actionAccent else AppleMusicDesign.tertiaryLabel, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
internal fun AppleReferenceMediaTopBar(title: String, collapsed: Boolean, height: Dp, backLabel: String, onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit, modifier: Modifier) {
    Row(modifier.fillMaxWidth().height(height).background(if (collapsed) AppleMusicDesign.background else Color.Transparent)
        .derbisSafeTopPadding().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, backLabel, tint = AppleMusicSkinDesign.actionAccent, modifier = Modifier.size(28.dp))
        }
        Text(if (collapsed) title else "", color = AppleMusicDesign.label, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}
