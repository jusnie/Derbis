package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.DerbisTab
import com.yasuda.derbis.ui.theme.AppleMusicDesign

private val AppleMusicTabOrder = listOf(DerbisTab.Home, DerbisTab.Explore, DerbisTab.Library, DerbisTab.Search)

private fun appleMusicTabIcon(tab: DerbisTab, fallback: ImageVector): ImageVector = when (tab) {
    DerbisTab.Home -> Icons.Rounded.Home
    DerbisTab.Explore -> Icons.Rounded.GridView
    DerbisTab.Library -> Icons.Rounded.LibraryMusic
    DerbisTab.Search -> Icons.Rounded.Search
    else -> fallback
}

@Composable
internal fun AppleMusicBottomTabs(
    entries: List<DerbisTabEntry>, selected: DerbisTab, applySystemInset: Boolean, modifier: Modifier,
    onSelect: (DerbisTabEntry, Boolean) -> Unit
) {
    val ordered = remember(entries) {
        AppleMusicTabOrder.mapNotNull { tab -> entries.firstOrNull { it.tab == tab } } + entries.filter { it.tab !in AppleMusicTabOrder }
    }
    val tabShape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
    Box(
        modifier.fillMaxWidth().background(AppleMusicDesign.background)
            .then(if (applySystemInset) Modifier.navigationBarsPadding() else Modifier)
            .padding(bottom = 6.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = AppleMusicDesign.navHeight)
                .background(AppleMusicDesign.background)
                .selectableGroup()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ordered.forEach { entry ->
                val active = entry.tab == selected
                val tint = if (active) AppleMusicSkinDesign.accent else AppleMusicSkinDesign.inactiveTab
                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(tabShape)
                        .selectable(active, role = Role.Tab, onClick = { onSelect(entry, active) }).padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                ) {
                    Icon(appleMusicTabIcon(entry.tab, entry.selectedIcon), null, tint = tint, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(1.dp))
                    Text(
                        entry.label, color = tint, fontSize = 13.sp, lineHeight = 16.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** Two scaled 16sp lines plus vertical breathing room, without shrinking accessible text. */
internal fun appleMiniContentHeightDp(fontScale: Float): Float =
    (32f * fontScale.coerceAtLeast(1f) + 12f).coerceAtLeast(48f)

/** 32dp glyph, gap, scaled 16sp line and vertical padding; outer gap is separate. */
internal fun appleNavigationContentHeightDp(fontScale: Float): Float =
    (46f + 16f * fontScale.coerceAtLeast(1f)).coerceAtLeast(62f)
