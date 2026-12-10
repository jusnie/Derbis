package com.yasuda.derbis.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.feature.audio.DerbisAudioOutputRoute
import com.yasuda.derbis.feature.audio.DerbisAudioRouteSelectionState
import com.yasuda.derbis.feature.audio.openDerbisSystemOutputSwitcher
import com.yasuda.derbis.feature.audio.rememberDerbisAudioOutputState
import com.yasuda.derbis.player.PlaybackService
import com.yasuda.derbis.ui.components.DerbisGlassIntensity
import com.yasuda.derbis.ui.components.DerbisGlassSurface
import com.yasuda.derbis.ui.i18n.DerbisSystemPlayerCopy
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.i18n.systemPlayerCopy
import com.yasuda.derbis.ui.theme.DerbisPlayerDesign

private val AudioRouteCardShape = RoundedCornerShape(20.dp)

@Composable
internal fun AudioRouteCenterSheet(
    surfaces: PlayerSurfaceTokens,
    animated: Boolean,
    playing: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val copy = LocalDerbisStrings.current.systemPlayerCopy()
    val output = rememberDerbisAudioOutputState()
    var expanded by rememberSaveable { mutableStateOf(false) }

    PlayerSheetFrame(
        surfaces = surfaces,
        animated = animated,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = copy.outputTitle,
                        color = surfaces.content,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = listOfNotNull(copy.currentOutput, output.active?.displayName)
                            .joinToString(" "),
                        color = surfaces.contentMuted,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                AudioRouteCloseButton(contentDescription = "Close", onClick = onDismiss)
            }
            Spacer(modifier = Modifier.height(18.dp))

            output.active?.let { active ->
                AudioRouteSectionLabel(copy.currentOutput, surfaces)
                AudioRouteCard(
                    route = active,
                    selected = true,
                    enabled = true,
                    pending = false,
                    copy = copy,
                    surfaces = surfaces,
                    expanded = expanded,
                    animated = animated,
                    playing = playing,
                    onClick = { expanded = !expanded }
                )
            }

            AnimatedVisibility(
                visible = expanded || output.active == null,
                enter = if (animated) expandVertically(DerbisPlayerDesign.smoothSpring()) else EnterTransition.None,
                exit = if (animated) shrinkVertically(DerbisPlayerDesign.smoothSpring()) else ExitTransition.None
            ) {
                Column(modifier = Modifier.padding(top = 18.dp).selectableGroup()) {
                    AudioRouteSectionLabel(copy.availableOutputs, surfaces)
                    val alternatives = output.connected.filterNot { it.routeKey == output.active?.routeKey }
                    if (alternatives.isEmpty()) {
                        Text(
                            text = copy.noOutputs,
                            color = surfaces.contentMuted,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 2.dp, vertical = 10.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            alternatives.forEach { route ->
                                val pending = route.routeKey == output.requestedRouteKey &&
                                    output.selectionState == DerbisAudioRouteSelectionState.Applying
                                AudioRouteCard(
                                    route = route,
                                    selected = false,
                                    enabled = output.directSelectionAvailable &&
                                        output.selectionState != DerbisAudioRouteSelectionState.Applying,
                                    pending = pending,
                                    copy = copy,
                                    surfaces = surfaces,
                                    onClick = { PlaybackService.requestAudioOutput(route.routeKey) }
                                )
                            }
                        }
                    }
                }
            }

            PlayerOutputVolume(
                contentColor = surfaces.content,
                mutedColor = surfaces.contentMuted,
                activeColor = surfaces.activeContent,
                trackColor = surfaces.control,
                modifier = Modifier.padding(top = 18.dp)
            )

            when (output.selectionState) {
                DerbisAudioRouteSelectionState.Applying -> AudioRouteStatus(
                    copy.switchingOutput,
                    surfaces
                )
                DerbisAudioRouteSelectionState.Failed -> AudioRouteStatus(
                    copy.outputChangeFailed,
                    surfaces
                )
                DerbisAudioRouteSelectionState.Idle -> Unit
            }

            DerbisGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp)
                    .defaultMinSize(minHeight = DerbisPlayerDesign.MinimumTouchTarget)
                    .clickable(role = Role.Button) { openDerbisSystemOutputSwitcher(context) },
                shape = AudioRouteCardShape,
                baseTint = surfaces.control,
                fallbackColor = surfaces.control,
                fallbackBorderColor = surfaces.outline,
                intensity = DerbisGlassIntensity.Subtle,
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = surfaces.activeContent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = copy.openSystemOutput,
                        color = surfaces.content,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = copy.systemManaged,
                color = surfaces.contentFaint,
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 2.dp, top = 8.dp)
            )
        }
    }
}

@Composable
private fun AudioRouteSectionLabel(label: String, surfaces: PlayerSurfaceTokens) {
    Text(
        text = label,
        color = surfaces.activeContent,
        fontSize = 10.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.2.sp,
        modifier = Modifier
            .padding(start = 2.dp, bottom = 8.dp)
            .semantics { heading() }
    )
}

@Composable
private fun AudioRouteCard(
    route: DerbisAudioOutputRoute,
    selected: Boolean,
    enabled: Boolean,
    pending: Boolean,
    copy: DerbisSystemPlayerCopy,
    surfaces: PlayerSurfaceTokens,
    modifier: Modifier = Modifier,
    expanded: Boolean? = null,
    animated: Boolean = false,
    playing: Boolean = false,
    onClick: () -> Unit = {}
) {
    val category = routeCategory(route, copy)
    val cardTint = if (selected) surfaces.active else surfaces.controlQuiet
    DerbisGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 68.dp)
            .then(audioRouteSelectionModifier(selected, enabled, expanded, copy.chooseOutput, onClick)),
        shape = if (selected) DerbisPlayerDesign.ShapeLg else AudioRouteCardShape,
        baseTint = cardTint,
        fallbackColor = cardTint,
        fallbackBorderColor = if (selected) surfaces.activeContent.copy(alpha = 0.35f) else surfaces.outline,
        intensity = if (selected) DerbisGlassIntensity.Standard else DerbisGlassIntensity.Subtle,
        contentAlignment = Alignment.CenterStart
    ) {
        AudioRouteCardContent(
            route = route,
            category = category,
            details = routeDetails(route, category, copy),
            selected = selected,
            pending = pending,
            expanded = expanded,
            animated = animated,
            playing = playing,
            surfaces = surfaces
        )
    }
}

private fun audioRouteSelectionModifier(
    selected: Boolean,
    enabled: Boolean,
    expanded: Boolean?,
    onClickLabel: String,
    onClick: () -> Unit
): Modifier = if (expanded == null) {
    Modifier.selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
} else {
    Modifier.clickable(role = Role.Button, onClickLabel = onClickLabel, onClick = onClick)
        .semantics {
            if (expanded) collapse { onClick(); true } else expand { onClick(); true }
        }
}

private fun audioRouteKind(route: DerbisAudioOutputRoute): MeltOutputKind = when {
    route.speaker -> MeltOutputKind.Speaker
    route.wired -> MeltOutputKind.Wired
    route.bluetooth -> when (val k = meltOutputKindOf(route.displayName)) {
        MeltOutputKind.Buds, MeltOutputKind.Car, MeltOutputKind.BtSpeaker -> k
        else -> MeltOutputKind.Bluetooth
    }
    else -> when (val k = meltOutputKindOf(route.displayName)) {
        MeltOutputKind.Buds, MeltOutputKind.Car -> k
        else -> MeltOutputKind.BtSpeaker
    }
}

@Composable
private fun AudioRouteCardContent(
    route: DerbisAudioOutputRoute,
    category: String,
    details: String,
    selected: Boolean,
    pending: Boolean,
    expanded: Boolean?,
    animated: Boolean,
    playing: Boolean,
    surfaces: PlayerSurfaceTokens
) {
    val strings = LocalDerbisStrings.current
    Row(
        modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Device-kind glyph in its own frosted circle — the mock's output rows.
        Box(
            modifier = Modifier
                .size(if (expanded != null) 46.dp else 40.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            MeltOutputIcon(
                kind = audioRouteKind(route),
                playing = playing,
                tint = Color.White,
                size = if (expanded != null) 24.dp else 22.dp
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(
                text = route.displayName.ifBlank { category },
                color = surfaces.content,
                fontSize = if (expanded != null) 17.sp else 15.5.sp,
                fontWeight = if (expanded != null) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (expanded != null) {
                // Live status line for the playing route — green pulse dot + route class.
                Row(
                    modifier = Modifier.padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (route.bluetooth || route.wired || route.speaker) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF34D399))
                        )
                    }
                    Text(
                        text = when {
                            route.bluetooth -> "${strings.connected} · ${category}"
                            else -> category
                        },
                        color = surfaces.contentMuted,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = details,
                    color = surfaces.contentFaint,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp)
                )
            } else {
                Text(
                    text = details,
                    color = surfaces.contentMuted,
                    fontSize = 12.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        AudioRouteCardIndicator(pending, selected, surfaces)
        if (expanded != null) {
            AudioRouteExpansionIndicator(expanded, animated, surfaces)
        }
    }
}

@Composable
private fun AudioRouteCardIndicator(
    pending: Boolean,
    selected: Boolean,
    surfaces: PlayerSurfaceTokens
) {
    when {
        pending -> CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            color = surfaces.activeContent,
            strokeWidth = 2.dp
        )
        selected -> Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = surfaces.activeContent,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun AudioRouteExpansionIndicator(
    expanded: Boolean,
    animated: Boolean,
    surfaces: PlayerSurfaceTokens
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = DerbisPlayerDesign.motion(animated, DerbisPlayerDesign.snappySpring()),
        label = "audioRouteExpansion"
    )
    Icon(
        imageVector = Icons.Rounded.ExpandMore,
        contentDescription = null,
        tint = surfaces.activeContent,
        modifier = Modifier.padding(start = 8.dp).size(24.dp)
            .graphicsLayer { rotationZ = chevronRotation }
    )
}

@Composable
private fun AudioRouteStatus(label: String, surfaces: PlayerSurfaceTokens) {
    Text(
        text = label,
        color = surfaces.contentMuted,
        fontSize = 12.sp,
        modifier = Modifier.padding(start = 2.dp, top = 12.dp)
    )
}

private fun routeDetails(
    route: DerbisAudioOutputRoute,
    category: String,
    copy: DerbisSystemPlayerCopy
): String = buildList {
    add(category)
    route.sampleRates.takeIf { it.isNotEmpty() }?.let { rates ->
        add("${copy.sampleRates}: ${rates.joinToString(" / ") { formatTechnicalSampleRate(it) }}")
    }
    route.channelCounts.maxOrNull()?.let { count ->
        add("${copy.channels}: ${formatTechnicalChannels(count)}")
    }
}.joinToString(" · ")

private fun routeCategory(route: DerbisAudioOutputRoute, copy: DerbisSystemPlayerCopy): String = when {
    route.bluetooth -> copy.bluetooth
    route.wired -> copy.wired
    route.external -> copy.external
    route.speaker -> copy.speaker
    else -> copy.systemManaged
}

@Composable
private fun AudioRouteCloseButton(contentDescription: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            .clickable(role = Role.Button, onClickLabel = contentDescription) { onClick() }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val s = this.size.minDimension / 24f
            fun pt(x: Float, y: Float) = androidx.compose.ui.geometry.Offset(x * s, y * s)
            drawLine(Color.White, pt(6f, 6f), pt(18f, 18f), 2.4f * s, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(Color.White, pt(18f, 6f), pt(6f, 18f), 2.4f * s, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}
