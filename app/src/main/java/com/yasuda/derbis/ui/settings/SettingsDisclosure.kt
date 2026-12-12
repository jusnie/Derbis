package com.yasuda.derbis.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.DerbisMuted
import com.yasuda.derbis.ui.theme.DerbisText

/** Help is optional reading, never an ellipsized paragraph or a nested toggle action. */
@Composable
internal fun SettingsPreferenceText(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    subtitleAsHelp: Boolean = false,
    helpText: String? = null,
) {
    val strings = LocalDerbisStrings.current
    val explanation = helpText ?: subtitle.takeIf { subtitleAsHelp }.orEmpty()
    var helpOpen by rememberSaveable(title) { mutableStateOf(false) }
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = DerbisText, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f))
            if (explanation.isNotBlank()) {
                IconButton(onClick = { helpOpen = true }, modifier = Modifier.size(48.dp)) {
                    Icon(SettingsIcons.Info, "${strings.more}: $title", tint = DerbisMuted, modifier = Modifier.size(19.dp))
                }
            }
        }
        if (!subtitleAsHelp && subtitle.isNotBlank()) {
            Text(subtitle, color = DerbisMuted, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
    if (helpOpen) AlertDialog(
        modifier = Modifier.settingsMonochrome(),
        onDismissRequest = { helpOpen = false },
        title = { Text(title) },
        text = { Text(explanation, modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = { helpOpen = false }) { Text(strings.close) } },
    )
}

@Composable
internal fun SettingsDisclosureRow(title: String, expanded: Boolean, onToggle: () -> Unit, summary: String = "") {
    val strings = LocalDerbisStrings.current
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp)
        .semantics { stateDescription = if (expanded) strings.showLess else strings.showMore }
        .clickable(role = Role.Button, onClickLabel = if (expanded) strings.showLess else strings.showMore, onClick = onToggle)
        .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, color = DerbisText, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (summary.isNotBlank()) Text(summary, color = DerbisMuted, fontSize = 13.sp)
        }
        Icon(if (expanded) SettingsIcons.ChevronDown else SettingsIcons.Chevron,
            null, tint = DerbisMuted, modifier = Modifier.size(22.dp))
    }
}

/** State belongs to the caller so closing a form cannot discard its unsaved drafts. */
@Composable
internal fun SettingsDisclosure(title: String, expanded: Boolean, onToggle: () -> Unit,
    summary: String = "", content: @Composable () -> Unit) {
    Column {
        SettingsDisclosureRow(title, expanded, onToggle, summary)
        if (expanded) content()
    }
}

internal fun LazyListScope.settingsDisclosure(key: String, title: String, expanded: Boolean,
    onToggle: () -> Unit, content: LazyListScope.() -> Unit) {
    item(key = "settings_disclosure_$key") { SettingsDisclosureRow(title, expanded, onToggle) }
    if (expanded) content()
}

/** Compact row callers expose only the selected value; the full option list is on demand. */
@Composable
internal fun SettingsChoiceDialog(title: String, description: String, options: List<Pair<String, String>>,
    selected: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    val strings = LocalDerbisStrings.current
    AlertDialog(modifier = Modifier.settingsMonochrome(), onDismissRequest = onDismiss, title = { Text(title) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()).selectableGroup()) {
                if (description.isNotBlank()) Text(description, color = DerbisMuted,
                    modifier = Modifier.padding(bottom = 12.dp))
                options.forEach { (value, label) ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp)
                        .selectable(selected = value == selected, role = Role.RadioButton,
                            onClick = { onSelect(value); onDismiss() })
                        .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = value == selected, onClick = null)
                        Text(label, modifier = Modifier.weight(1f).padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(strings.close) } },
    )
}

/** Settings-local navigation; never changes the shared app/player back button. */
@Composable
internal fun SettingsBackButton(onClick: () -> Unit, contentDescription: String) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)
        .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.08f),
            androidx.compose.foundation.shape.CircleShape)) {
        Icon(SettingsIcons.ArrowBack, contentDescription, tint = DerbisText, modifier = Modifier.size(24.dp))
    }
}
