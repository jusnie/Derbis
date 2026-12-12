package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.TidalDesign

/** Shared visual language, not a claim of an independently verified Collection/Explore screenshot. */
@Composable
internal fun TidalPageHeader(title: String, onBack: (() -> Unit)? = null,
    onSearch: (() -> Unit)? = null, onSettings: (() -> Unit)? = null) {
    val s = LocalDerbisStrings.current
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        onBack?.let { action -> IconButton(onClick = action, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, s.back, tint = TidalDesign.white)
        } }
        Text(title, color = TidalDesign.white, fontSize = 30.sp, lineHeight = 36.sp,
            fontWeight = FontWeight.Bold, letterSpacing = (-0.7).sp, maxLines = 2,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).semantics { heading() })
        onSearch?.let { action -> TidalCircleAction(Icons.Rounded.Search, s.search, action) }
        onSettings?.let { action -> TidalCircleAction(Icons.Rounded.Settings, s.settings, action) }
    }
}

@Composable
internal fun TidalCircleAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp).background(TidalDesign.surface, CircleShape)) {
        Icon(icon, label, tint = TidalDesign.white, modifier = Modifier.size(24.dp))
    }
}

@Composable
internal fun TidalFilterPills(entries: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit,
    modifier: Modifier = Modifier) {
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        entries.forEach { (id, label) -> TidalFilterPill(label, id == selected, { onSelect(id) }) }
    }
}

/** Non-scrolling primitive: safe as a LazyRow child in the real Library controller. */
@Composable
internal fun TidalFilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(Modifier.heightIn(min = 48.dp).clip(CircleShape)
        .background(if (selected) TidalDesign.white else TidalDesign.surface)
        .selectable(selected = selected, role = Role.Tab, onClick = onClick)
        .padding(horizontal = 18.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
        Text(label, color = if (selected) Color.Black else TidalDesign.white,
            fontSize = 14.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun TidalDestinationRow(icon: ImageVector, title: String, subtitle: String = "", onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp)
        .clickable(onClickLabel = title, role = Role.Button, onClick = onClick)
        .padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Icon(icon, null, tint = TidalDesign.white, modifier = Modifier.size(26.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TidalDesign.white, fontSize = 17.sp, lineHeight = 23.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) Text(subtitle, color = TidalDesign.muted, fontSize = 13.sp,
                lineHeight = 19.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = TidalDesign.muted)
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun TidalCategoryTile(label: String, modifier: Modifier = Modifier, active: Boolean = false,
    onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    Box(modifier.heightIn(min = 88.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
        .background(if (active) TidalDesign.elevated else TidalDesign.surface)
        .semantics { this.selected = active }
        .combinedClickable(role = Role.Button, onClickLabel = label, onLongClick = onLongClick, onClick = onClick)
        .padding(16.dp), contentAlignment = Alignment.CenterStart) {
        Text(label, color = TidalDesign.white, fontSize = 17.sp, lineHeight = 24.sp,
            fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}
