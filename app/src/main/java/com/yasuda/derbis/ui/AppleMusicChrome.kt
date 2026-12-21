package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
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
    val barShape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    Box(
        modifier.fillMaxWidth()
            .shadow(16.dp, barShape, ambientColor = Color.Black.copy(alpha = 0.16f), spotColor = Color.Black.copy(alpha = 0.22f))
            .clip(barShape)
            .background(AppleMusicDesign.chrome)
            .border(0.5.dp, AppleMusicDesign.chromeStroke, barShape)
            .then(if (applySystemInset) Modifier.navigationBarsPadding() else Modifier),
        contentAlignment = Alignment.BottomCenter
    ) {
        Row(
            Modifier.widthIn(max = 630.dp).fillMaxWidth().height(AppleMusicDesign.navHeight)
                .selectableGroup()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ordered.forEach { entry ->
                val active = entry.tab == selected
                val tint = if (active) AppleMusicDesign.accent else AppleMusicDesign.secondaryLabel
                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                        .selectable(active, role = Role.Tab, onClick = { onSelect(entry, active) }),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                ) {
                    Icon(appleMusicTabIcon(entry.tab, entry.selectedIcon), null, tint = tint, modifier = Modifier.size(AppleMusicDesign.navIcon - 3.dp))
                    Spacer(Modifier.height(2.dp))
                    Text(
                        entry.label, color = tint, fontSize = 10.5.sp, lineHeight = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
