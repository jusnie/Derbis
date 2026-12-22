package com.yasuda.derbis.ui.media

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.ui.components.DerbisLoadingIndicator
import com.yasuda.derbis.ui.components.DerbisPressScale
import com.yasuda.derbis.ui.components.derbisPressable
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.DefaultSkinDesign

internal class MediaQueueActions(
    val onPlayNext: () -> Unit,
    val onAddToQueue: () -> Unit,
    val onStartMix: () -> Unit
)

@Composable
internal fun DefaultMediaHero(
    title: String,
    overline: String,
    subtitle: String,
    metadata: String,
    colors: ImmersiveMediaColors,
    viewportWidth: Dp,
    topBarHeight: Dp,
    onSubtitleClick: (() -> Unit)?,
    actions: @Composable () -> Unit,
    artwork: @Composable BoxScope.() -> Unit,
    modifier: Modifier
) {
    val size = minOf(251.dp, viewportWidth - 40.dp)
    Column(
        modifier = modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = topBarHeight + 20.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(size)
                .shadow(16.dp, DefaultSkinDesign.coverShape, clip = false)
                .clip(DefaultSkinDesign.coverShape),
            content = artwork
        )
        Text(
            text = title,
            color = colors.content,
            fontSize = 21.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = if (subtitle.isBlank()) 15.dp else 30.dp).semantics { heading() }
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                color = colors.content,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = if (onSubtitleClick != null) {
                    Modifier
                        .derbisPressable(onClick = onSubtitleClick, role = Role.Button, pressedScale = DerbisPressScale.Row)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                } else {
                    Modifier.padding(vertical = 4.dp)
                }
            )
        }
        val detail = listOf(overline, metadata).filter { it.isNotBlank() }.joinToString(" \u25CF ")
        if (detail.isNotBlank()) {
            Text(
                text = detail,
                color = colors.contentMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(Modifier.fillMaxWidth().padding(top = 18.dp)) { actions() }
    }
}

@Composable
internal fun DefaultMediaActionRow(
    primary: ImmersiveMediaPrimaryAction,
    shuffleLabel: String,
    downloadLabel: String,
    colors: ImmersiveMediaColors,
    shuffleEnabled: Boolean,
    downloadEnabled: Boolean,
    onShuffle: () -> Unit,
    onDownload: () -> Unit,
    queueActions: MediaQueueActions?,
    modifier: Modifier,
    secondary: @Composable RowScope.() -> Unit
) {
    val strings = LocalDerbisStrings.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DefaultMediaButton(
                label = primary.label,
                icon = primary.icon,
                iconSize = 35.dp,
                content = colors.actionContent,
                container = colors.actionStart,
                outline = Color.Transparent,
                shape = DefaultSkinDesign.playShape,
                enabled = primary.enabled,
                loading = primary.loading,
                actionLabel = primary.contentDescription,
                onClick = primary.onClick,
                modifier = Modifier.weight(1f)
            )
            DefaultMediaButton(
                label = shuffleLabel,
                icon = Icons.Rounded.Shuffle,
                iconSize = 30.dp,
                content = colors.content,
                container = Color.Transparent,
                outline = colors.content,
                shape = DefaultSkinDesign.shuffleShape,
                enabled = shuffleEnabled,
                loading = false,
                actionLabel = shuffleLabel,
                onClick = onShuffle,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            if (queueActions != null) {
                ImmersiveMediaQuietAction(Icons.AutoMirrored.Rounded.PlaylistPlay, strings.playNext, downloadEnabled, colors, queueActions.onPlayNext)
                ImmersiveMediaQuietAction(Icons.AutoMirrored.Rounded.PlaylistAdd, strings.addToQueue, downloadEnabled, colors, queueActions.onAddToQueue)
                ImmersiveMediaQuietAction(Icons.Rounded.Radio, strings.mix, downloadEnabled, colors, queueActions.onStartMix)
            }
            secondary()
            ImmersiveMediaQuietAction(Icons.Rounded.Download, downloadLabel, downloadEnabled, colors, onDownload)
        }
    }
}

@Composable
private fun DefaultMediaButton(
    label: String,
    icon: ImageVector,
    iconSize: Dp,
    content: Color,
    container: Color,
    outline: Color,
    shape: Shape,
    enabled: Boolean,
    loading: Boolean,
    actionLabel: String,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val strength = if (enabled) 1f else 0.4f
    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(container.copy(alpha = container.alpha * strength))
            .border(1.dp, outline.copy(alpha = outline.alpha * strength), shape)
            .derbisPressable(
                onClick = onClick,
                enabled = enabled && !loading,
                role = Role.Button,
                onClickLabel = actionLabel,
                pressedScale = DerbisPressScale.Control
            )
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (loading) {
            DerbisLoadingIndicator(color = content, modifier = Modifier.size(iconSize))
        } else {
            Icon(icon, contentDescription = null, tint = content.copy(alpha = strength), modifier = Modifier.size(iconSize))
        }
        Text(
            text = label,
            color = content.copy(alpha = strength),
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}
