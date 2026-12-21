package com.yasuda.derbis.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.data.pluginbridge.DerbisPluginBridge
import com.yasuda.derbis.data.pluginbridge.PluginBridgeKind
import com.yasuda.derbis.data.pluginbridge.PluginBridgeSource
import com.yasuda.derbis.data.pluginbridge.PluginBridgeTestResult
import com.yasuda.derbis.player.audio.DerbisDolbyAtmos
import com.yasuda.derbis.player.audio.DerbisLosslessOutput
import com.yasuda.derbis.ui.theme.DerbisAdaptiveHairline
import com.yasuda.derbis.ui.theme.DerbisCyan
import com.yasuda.derbis.ui.theme.DerbisIsLiquidGlass
import com.yasuda.derbis.ui.theme.DerbisIsPixel
import com.yasuda.derbis.ui.theme.DerbisMuted
import com.yasuda.derbis.ui.theme.DerbisOnAccent
import com.yasuda.derbis.ui.theme.DerbisPanel
import com.yasuda.derbis.ui.theme.DerbisText
import com.yasuda.derbis.ui.theme.ObsidianSheetContainerColor
import com.yasuda.derbis.ui.theme.PixelDesign
import com.yasuda.derbis.ui.theme.PixelPalette
import com.yasuda.derbis.ui.theme.obsidianCardSurface
import androidx.compose.ui.graphics.RectangleShape
import kotlinx.coroutines.launch

@Composable
internal fun PluginBridgeSettingsSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(context) { DerbisPluginBridge.ensureLoaded(context) }
    val bridgeState by DerbisPluginBridge.state.collectAsState()
    val losslessCapable = remember(context) {
        runCatching { DerbisLosslessOutput.state(context).capable }.getOrDefault(false)
    }
    val atmosDecoderReady = remember { DerbisDolbyAtmos.decoderAvailable }

    var showAddDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var expandedPluginId by remember { mutableStateOf<String?>(null) }
    var testingPluginId by remember { mutableStateOf<String?>(null) }
    val testResults = remember { mutableStateMapOf<String, PluginBridgeTestResult>() }
    var importFeedback by remember { mutableStateOf<String?>(null) }

    val glass = DerbisIsLiquidGlass
    val pixel = DerbisIsPixel
    val cardShape = if (pixel) RectangleShape else RoundedCornerShape(22.dp)

    Surface(
        color = when {
            glass -> Color.Transparent
            pixel -> PixelPalette.ink
            else -> DerbisPanel
        },
        shape = cardShape,
        border = when {
            glass -> null
            pixel -> BorderStroke(PixelDesign.border, PixelPalette.outline)
            else -> BorderStroke(1.dp, DerbisAdaptiveHairline)
        },
        modifier = Modifier
            .fillMaxWidth()
            .then(
                when {
                    glass -> Modifier.obsidianCardSurface(cardShape)
                    pixel -> Modifier.padding(end = PixelDesign.shadowOffset, bottom = PixelDesign.shadowOffset).pixelHardShadow()
                    else -> Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(DerbisCyan.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Extension,
                        contentDescription = null,
                        tint = DerbisCyan,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Plugin Bridge",
                        color = DerbisText,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (bridgeState.enabled) {
                            "Active · resolves Lossless FLAC & Dolby Atmos before falling back to YouTube."
                        } else {
                            "Off · enable to use Derbis Lossless & Dolby Atmos plugins."
                        },
                        color = DerbisMuted,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
                Switch(
                    checked = bridgeState.enabled,
                    onCheckedChange = { DerbisPluginBridge.setEnabled(context, it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = DerbisOnAccent,
                        checkedTrackColor = DerbisCyan
                    )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BridgeCapabilityChip(
                    label = if (losslessCapable) "Lossless route ready" else "Lossless output: standard",
                    highlighted = losslessCapable
                )
                BridgeCapabilityChip(
                    label = if (atmosDecoderReady) "Dolby Atmos decoder ready" else "No Atmos decoder",
                    highlighted = atmosDecoderReady
                )
                val readyCount = bridgeState.plugins.count { it.enabled && it.isReady }
                BridgeCapabilityChip(
                    label = "$readyCount active ${if (readyCount == 1) "plugin" else "plugins"}",
                    highlighted = bridgeState.enabled && readyCount > 0
                )
            }

            AnimatedVisibility(visible = bridgeState.enabled) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "PLUGIN LIBRARY",
                        color = DerbisMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    bridgeState.plugins.forEachIndexed { index, plugin ->
                        PluginBridgeItemCard(
                            plugin = plugin,
                            expanded = expandedPluginId == plugin.id,
                            testing = testingPluginId == plugin.id,
                            testResult = testResults[plugin.id],
                            canMoveUp = index > 0,
                            canMoveDown = index < bridgeState.plugins.lastIndex,
                            onToggleExpand = {
                                expandedPluginId = if (expandedPluginId == plugin.id) null else plugin.id
                            },
                            onToggleEnabled = { enabled ->
                                DerbisPluginBridge.togglePlugin(context, plugin.id, enabled)
                            },
                            onSaveUrl = { url ->
                                DerbisPluginBridge.updatePluginUrl(context, plugin.id, url)
                            },
                            onSelectQuality = { quality ->
                                DerbisPluginBridge.updatePluginQuality(context, plugin.id, quality)
                            },
                            onTest = {
                                testingPluginId = plugin.id
                                scope.launch {
                                    val result = DerbisPluginBridge.testPlugin(context, plugin)
                                    testResults[plugin.id] = result
                                    testingPluginId = null
                                }
                            },
                            onMoveUp = { DerbisPluginBridge.movePlugin(context, plugin.id, -1) },
                            onMoveDown = { DerbisPluginBridge.movePlugin(context, plugin.id, 1) },
                            onDelete = if (plugin.builtIn) null else {
                                { DerbisPluginBridge.removePlugin(context, plugin.id) }
                            }
                        )
                    }

                    importFeedback?.let { msg ->
                        Text(
                            text = msg,
                            color = DerbisCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, DerbisAdaptiveHairline)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Plugin", fontSize = 12.5.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showImportDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, DerbisAdaptiveHairline)
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import Repo", fontSize = 12.5.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddCustomPluginDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { name, url ->
                DerbisPluginBridge.addCustomPlugin(context, name = name, rawUrl = url)
                showAddDialog = false
            }
        )
    }

    if (showImportDialog) {
        ImportPluginCatalogDialog(
            onDismiss = { showImportDialog = false },
            onImport = { catalogUrl ->
                showImportDialog = false
                scope.launch {
                    importFeedback = "Importing plugin library..."
                    val result = DerbisPluginBridge.importCatalogUrl(context, catalogUrl)
                    importFeedback = result.fold(
                        onSuccess = { added ->
                            if (added > 0) "Added $added plugins to your library."
                            else "All plugins from that catalog are already in your library."
                        },
                        onFailure = { err -> err.message ?: "Failed to import plugin catalog" }
                    )
                }
            }
        )
    }
}

@Composable
private fun BridgeCapabilityChip(label: String, highlighted: Boolean) {
    Surface(
        color = if (highlighted) DerbisCyan.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, if (highlighted) DerbisCyan.copy(alpha = 0.42f) else DerbisAdaptiveHairline)
    ) {
        Text(
            text = label,
            color = if (highlighted) DerbisCyan else DerbisMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun PluginBridgeItemCard(
    plugin: PluginBridgeSource,
    expanded: Boolean,
    testing: Boolean,
    testResult: PluginBridgeTestResult?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggleExpand: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSaveUrl: (String) -> Unit,
    onSelectQuality: (String) -> Unit,
    onTest: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: (() -> Unit)?
) {
    var draftUrl by remember(plugin.id, plugin.baseUrl) { mutableStateOf(plugin.baseUrl) }
    val itemShape = RoundedCornerShape(16.dp)

    Surface(
        color = Color.White.copy(alpha = 0.04f),
        shape = itemShape,
        border = BorderStroke(1.dp, if (plugin.enabled && plugin.isReady) DerbisCyan.copy(alpha = 0.36f) else DerbisAdaptiveHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = plugin.name,
                        color = DerbisText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = when {
                        plugin.kind == PluginBridgeKind.INTERNET_ARCHIVE_LOSSLESS -> "Built-in · Ready now (FLAC / WAV)"
                        plugin.kind == PluginBridgeKind.ARCHIVE_NETLABELS_FLAC -> "Built-in · Ready now (Live / Netlabel FLAC)"
                        plugin.kind == PluginBridgeKind.AUDIUS_OPEN -> "Built-in · Ready now (320 kbps Open)"
                        plugin.baseUrl.isBlank() -> "Tap to paste addon URL"
                        else -> plugin.baseUrl
                    }
                    Text(
                        text = subtitle,
                        color = DerbisMuted,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = DerbisMuted,
                    modifier = Modifier.size(20.dp)
                )
                Switch(
                    checked = plugin.enabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = DerbisOnAccent,
                        checkedTrackColor = DerbisCyan
                    )
                )
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (plugin.supportsLossless) BridgeCapabilityChip("FLAC Lossless", highlighted = plugin.enabled && plugin.isReady)
                if (plugin.supportsAtmos) BridgeCapabilityChip("Dolby Atmos", highlighted = plugin.enabled && plugin.isReady)
                if (plugin.builtIn) BridgeCapabilityChip("Built-in", highlighted = false)
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (plugin.description.isNotBlank()) {
                        Text(
                            text = plugin.description,
                            color = DerbisMuted,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }

                    if (plugin.kind == PluginBridgeKind.DERBIS_HTTP_ADDON) {
                        OutlinedTextField(
                            value = draftUrl,
                            onValueChange = { draftUrl = it },
                            label = { Text("Addon URL (https://... or http://LAN)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (plugin.qualityOptions.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            plugin.qualityOptions.forEach { option ->
                                val selected = plugin.preferredQuality.equals(option.value, ignoreCase = true)
                                Surface(
                                    color = if (selected) DerbisCyan else Color.White.copy(alpha = 0.06f),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.clickable { onSelectQuality(option.value) }
                                ) {
                                    Text(
                                        text = option.label,
                                        color = if (selected) DerbisOnAccent else DerbisText,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (plugin.kind == PluginBridgeKind.DERBIS_HTTP_ADDON && draftUrl.trim() != plugin.baseUrl) {
                            Button(
                                onClick = { onSaveUrl(draftUrl) },
                                colors = ButtonDefaults.buttonColors(containerColor = DerbisCyan, contentColor = DerbisOnAccent),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Save", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                if (plugin.kind == PluginBridgeKind.DERBIS_HTTP_ADDON && draftUrl.trim() != plugin.baseUrl) {
                                    onSaveUrl(draftUrl)
                                }
                                onTest()
                            },
                            enabled = !testing,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DerbisAdaptiveHairline)
                        ) {
                            if (testing) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(15.dp))
                            }
                            Spacer(Modifier.width(5.dp))
                            Text("Test", fontSize = 12.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = if (canMoveUp) DerbisText else DerbisMuted.copy(alpha = 0.4f), modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = if (canMoveDown) DerbisText else DerbisMuted.copy(alpha = 0.4f), modifier = Modifier.size(17.dp))
                        }
                        if (onDelete != null) {
                            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = Color(0xFFFF6B6B), modifier = Modifier.size(17.dp))
                            }
                        }
                    }

                    testResult?.let { res ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (res.ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (res.ok) Color(0xFF34D399) else Color(0xFFFF6B6B),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = res.message,
                                color = if (res.ok) Color(0xFF34D399) else Color(0xFFFF6B6B),
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddCustomPluginDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, url: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (DerbisIsLiquidGlass) ObsidianSheetContainerColor else AlertDialogDefaults.containerColor,
        title = { Text("Add Custom Plugin", color = DerbisText, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Paste any Derbis-compatible HTTP addon URL (/manifest.json is optional).",
                    color = DerbisMuted,
                    fontSize = 12.5.sp
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Plugin Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Addon URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onAdd(name, url) },
                enabled = url.trim().isNotBlank()
            ) {
                Text("Add", color = DerbisCyan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = DerbisMuted)
            }
        }
    )
}

@Composable
private fun ImportPluginCatalogDialog(
    onDismiss: () -> Unit,
    onImport: (catalogUrl: String) -> Unit
) {
    var url by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (DerbisIsLiquidGlass) ObsidianSheetContainerColor else AlertDialogDefaults.containerColor,
        title = { Text("Import Plugin Library", color = DerbisText, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Paste a JSON plugin repository URL to import multiple Derbis plugins at once.",
                    color = DerbisMuted,
                    fontSize = 12.5.sp
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Catalog JSON URL (https://...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onImport(url) },
                enabled = url.trim().isNotBlank()
            ) {
                Text("Import", color = DerbisCyan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = DerbisMuted)
            }
        }
    )
}
