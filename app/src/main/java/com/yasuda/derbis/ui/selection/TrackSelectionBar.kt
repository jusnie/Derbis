package com.yasuda.derbis.ui.selection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.ui.components.DerbisExpressiveIconButton
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.DerbisGlass
import com.yasuda.derbis.ui.theme.DerbisGlassBorder
import com.yasuda.derbis.ui.theme.DerbisIsLiquidGlass
import com.yasuda.derbis.ui.theme.DerbisMuted
import com.yasuda.derbis.ui.theme.DerbisText
import com.yasuda.derbis.ui.theme.LiquidGlassCard
import com.yasuda.derbis.ui.theme.LiquidGlassCardBorder
import com.yasuda.derbis.ui.theme.LiquidGlassDim
import com.yasuda.derbis.ui.theme.LiquidGlassInk
import com.yasuda.derbis.ui.theme.LiquidGlassInter
import com.yasuda.derbis.ui.theme.LiquidGlassOnAccent

internal data class TrackSelectionActions(
    val onPlayNext: (() -> Unit)? = null,
    val onAddToQueue: (() -> Unit)? = null,
    val onAddToPlaylist: (() -> Unit)? = null,
    val onFavorite: (() -> Unit)? = null,
    val onDownload: (() -> Unit)? = null
)

@Composable
internal fun TrackSelectionBar(
    state: TrackSelectionState,
    allVisibleIds: List<String>,
    actions: TrackSelectionActions,
    modifier: Modifier = Modifier
) {
    if (!state.isActive) return
    val strings = LocalDerbisStrings.current
    if (DerbisIsLiquidGlass) {
        Surface(
            color = LiquidGlassCard,
            border = BorderStroke(1.dp, LiquidGlassCardBorder),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
            shadowElevation = 14.dp,
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SelectionAction(
                    label = strings.close,
                    icon = { Icon(Icons.Rounded.Close, contentDescription = null, tint = LiquidGlassDim) },
                    onClick = state::exit,
                    tint = LiquidGlassDim
                )
                Text(
                    text = strings.formatTrackCount(state.count),
                    color = LiquidGlassInk,
                    fontFamily = LiquidGlassInter,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                SelectionAction(
                    label = strings.selectAll,
                    icon = { Icon(Icons.Rounded.SelectAll, contentDescription = null, tint = LiquidGlassOnAccent) },
                    onClick = { state.toggleSelectAll(allVisibleIds) },
                    tint = LiquidGlassOnAccent
                )
                Spacer(Modifier.size(2.dp))
                actions.onPlayNext?.let {
                    SelectionAction(
                        label = strings.playNext,
                        icon = { Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = LiquidGlassDim) },
                        onClick = it,
                        tint = LiquidGlassDim
                    )
                }
                actions.onAddToQueue?.let {
                    SelectionAction(
                        label = strings.addToQueue,
                        icon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, tint = LiquidGlassDim) },
                        onClick = it,
                        tint = LiquidGlassDim
                    )
                }
                actions.onAddToPlaylist?.let {
                    SelectionAction(
                        label = strings.addToPlaylist,
                        icon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, tint = LiquidGlassDim) },
                        onClick = it,
                        tint = LiquidGlassDim
                    )
                }
                actions.onFavorite?.let {
                    SelectionAction(
                        label = strings.favorite,
                        icon = { Icon(Icons.Rounded.Favorite, contentDescription = null, tint = LiquidGlassDim) },
                        onClick = it,
                        tint = LiquidGlassDim
                    )
                }
                actions.onDownload?.let {
                    SelectionAction(
                        label = strings.download,
                        icon = { Icon(Icons.Rounded.Download, contentDescription = null, tint = LiquidGlassDim) },
                        onClick = it,
                        tint = LiquidGlassDim
                    )
                }
            }
        }
        return
    }

    Surface(
        color = DerbisGlass,
        border = BorderStroke(1.dp, DerbisGlassBorder),
        shape = MaterialTheme.shapes.large,
        shadowElevation = 14.dp,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SelectionAction(
                label = strings.close,
                icon = { Icon(Icons.Rounded.Close, contentDescription = null) },
                onClick = state::exit
            )
            Text(
                text = strings.formatTrackCount(state.count),
                color = DerbisText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            SelectionAction(
                label = strings.selectAll,
                icon = { Icon(Icons.Rounded.SelectAll, contentDescription = null) },
                onClick = { state.toggleSelectAll(allVisibleIds) }
            )
            Spacer(Modifier.size(2.dp))
            actions.onPlayNext?.let {
                SelectionAction(
                    label = strings.playNext,
                    icon = { Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null) },
                    onClick = it
                )
            }
            actions.onAddToQueue?.let {
                SelectionAction(
                    label = strings.addToQueue,
                    icon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null) },
                    onClick = it
                )
            }
            actions.onAddToPlaylist?.let {
                SelectionAction(
                    label = strings.addToPlaylist,
                    icon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
                    onClick = it
                )
            }
            actions.onFavorite?.let {
                SelectionAction(
                    label = strings.favorite,
                    icon = { Icon(Icons.Rounded.Favorite, contentDescription = null) },
                    onClick = it
                )
            }
            actions.onDownload?.let {
                SelectionAction(
                    label = strings.download,
                    icon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                    onClick = it
                )
            }
        }
    }
}

@Composable
private fun SelectionAction(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    tint: androidx.compose.ui.graphics.Color = DerbisMuted
) {
    DerbisExpressiveIconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .semantics { contentDescription = label },
        colors = IconButtonDefaults.iconButtonColors(contentColor = tint)
    ) {
        icon()
    }
}
