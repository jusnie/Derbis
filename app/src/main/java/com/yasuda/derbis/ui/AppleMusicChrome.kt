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
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Subscriptions
import com.yasuda.derbis.ui.i18n.AppleMusicReferenceCopy
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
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
    DerbisTab.Library -> Icons.Rounded.Subscriptions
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
    val copy = AppleMusicReferenceCopy(LocalDerbisStrings.current)
    val radio = LocalAppleSkinRadio.current
    val slots = ordered.flatMap { if (it.tab == DerbisTab.Explore) listOf(it to false, it to true) else listOf(it to false) }
    val tabShape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
    Box(
        modifier.fillMaxWidth().background(AppleMusicDesign.background)
            .then(if (applySystemInset) Modifier.navigationBarsPadding() else Modifier)
            .padding(bottom = 6.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 80.dp)
                .background(AppleMusicDesign.background)
                .selectableGroup()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            slots.forEach { (entry, radioSlot) ->
                val active = entry.tab == selected && if (entry.tab == DerbisTab.Explore) radio.open == radioSlot else true
                val tint = if (active) AppleMusicSkinDesign.navigationAccent else AppleMusicSkinDesign.inactiveTab
                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(tabShape)
                        .selectable(active, role = Role.Tab, onClick = {
                            radio.change(false)
                            onSelect(entry, active)
                            if (radioSlot) radio.change(true)
                        }).padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                ) {
                    Icon(if (radioSlot) Icons.Rounded.Sensors else appleMusicTabIcon(entry.tab, entry.selectedIcon), null, tint = tint, modifier = Modifier.size(35.dp))
                    Spacer(Modifier.height(1.dp))
                    Text(
                        (if (radioSlot) copy.radio else if (entry.tab == DerbisTab.Explore) copy.browse else entry.label), color = tint, fontSize = 13.sp, lineHeight = 16.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        style = MaterialTheme.typography.labelSmall, fontFamily = AppleMusicSkinDesign.font,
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
    (49f + 16f * fontScale.coerceAtLeast(1f)).coerceAtLeast(80f)
