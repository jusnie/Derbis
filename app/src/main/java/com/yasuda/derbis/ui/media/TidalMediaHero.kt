package com.yasuda.derbis.ui.media

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.ui.theme.TidalDesign
import com.yasuda.derbis.ui.theme.TidalIcons

/** Collection/album detail continuation of the Home language. All media actions stay owned by callers. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TidalMediaHero(title: String, subtitle: String, metadata: String, topBarHeight: Dp,
    onSubtitleClick: (() -> Unit)?, actions: @Composable () -> Unit,
    artwork: @Composable BoxScope.() -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxWidth().background(TidalDesign.black)
        .padding(start = 16.dp, end = 16.dp, top = topBarHeight + 16.dp, bottom = 24.dp)
        .testTag("tidal-media-hero").semantics { testTagsAsResourceId = true },
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.widthIn(max = 320.dp).fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(2.dp))) { artwork() }
        }
        Text(title, color = TidalDesign.white, fontSize = 28.sp, lineHeight = 34.sp,
            fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() })
        if (subtitle.isNotBlank()) Text(subtitle, color = TidalDesign.white, fontSize = 15.sp, lineHeight = 22.sp,
            maxLines = 3, overflow = TextOverflow.Ellipsis,
            modifier = if (onSubtitleClick != null) Modifier.heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onSubtitleClick).wrapContentHeight() else Modifier)
        if (metadata.isNotBlank()) Text(metadata, color = TidalDesign.muted, fontSize = 13.sp,
            lineHeight = 20.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        actions()
    }
}

@Composable
internal fun TidalMediaActions(primary: ImmersiveMediaPrimaryAction, shuffleLabel: String, downloadLabel: String,
    shuffleEnabled: Boolean, downloadEnabled: Boolean, onShuffle: () -> Unit, onDownload: () -> Unit,
    modifier: Modifier, secondary: @Composable RowScope.() -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = primary.onClick, enabled = primary.enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .semantics { contentDescription = primary.contentDescription }, shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = TidalDesign.white, contentColor = TidalDesign.black)) {
            if (primary.loading) CircularProgressIndicator(Modifier.size(22.dp), color = TidalDesign.black, strokeWidth = 2.dp)
            else Icon(primary.icon, null, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
            Text(primary.label, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        androidx.compose.foundation.lazy.LazyRow(Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { IconButton(onClick = onShuffle, enabled = shuffleEnabled, modifier = Modifier.size(48.dp)) {
                Icon(TidalIcons.Shuffle, shuffleLabel, tint = if (shuffleEnabled) TidalDesign.white else TidalDesign.muted)
            } }
            item { Row(verticalAlignment = Alignment.CenterVertically) { secondary() } }
            item { IconButton(onClick = onDownload, enabled = downloadEnabled, modifier = Modifier.size(48.dp)) {
                Icon(TidalIcons.Download, downloadLabel, tint = if (downloadEnabled) TidalDesign.white else TidalDesign.muted)
            } }
        }
    }
}
