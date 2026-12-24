@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.yasuda.derbis.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasuda.derbis.domain.AudioOffloadPreference
import com.yasuda.derbis.domain.DerbisAudioSettings
import com.yasuda.derbis.domain.ReplayGainMode
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.feature.audio.DerbisAudioOptimization
import com.yasuda.derbis.feature.audio.DerbisAudioOutputState
import com.yasuda.derbis.feature.audio.derbisOutputClassOf
import com.yasuda.derbis.feature.audio.label
import com.yasuda.derbis.feature.audio.DerbisPipelineQuality
import com.yasuda.derbis.feature.audio.DerbisPipelineQualityInput
import com.yasuda.derbis.feature.audio.DerbisQualityFix
import com.yasuda.derbis.feature.audio.derbisPipelineQuality
import com.yasuda.derbis.feature.audio.maxQualityAudioSettings
import com.yasuda.derbis.feature.audio.optimizedAudioSettings
import com.yasuda.derbis.player.PlaybackService
import com.yasuda.derbis.player.audio.DerbisDolbyAtmos
import com.yasuda.derbis.player.audio.isDolbyAtmosStream
import com.yasuda.derbis.ui.LocalAnimationsEnabled
import com.yasuda.derbis.ui.theme.DerbisCyan
import com.yasuda.derbis.ui.theme.DerbisIsPixel
import com.yasuda.derbis.ui.theme.DerbisMuted
import com.yasuda.derbis.ui.theme.DerbisPanel
import com.yasuda.derbis.ui.theme.DerbisText
import com.yasuda.derbis.ui.theme.PixelPalette
import kotlinx.coroutines.isActive
import java.util.Locale
import kotlin.math.abs

@Composable
internal fun DerbisAudioPipelineCard(
    track: Track?,
    audioSettings: DerbisAudioSettings,
    output: DerbisAudioOutputState,
    audioNormalization: Boolean = false,
    initiallyExpanded: Boolean = false,
    /** Applies audio settings (and loudness normalisation) from the pipeline card. Null hides the controls. */
    onApplyAudioSettings: ((DerbisAudioSettings, Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    var optimization by remember { mutableStateOf<DerbisAudioOptimization?>(null) }
    var qualityFix by remember { mutableStateOf<DerbisQualityFix?>(null) }
    val spec by rememberPlayerAudioSpec()
    val enhancedMetrics by PlaybackService.enhancedAudioMetricsFlow.collectAsStateWithLifecycle()
    val badgeLabel = remember(spec) { playerAudioBadgeLabel(spec) }
    val outputName = output.active?.displayName?.takeIf { it.isNotBlank() } ?: "System output"
    val outputClass = remember(output.active) { derbisOutputClassOf(output.active) }
    val qualityInput = derbisPipelineQualityInput(
        spec = spec,
        output = output,
        audioSettings = audioSettings,
        audioNormalization = audioNormalization
    )
    val quality = derbisPipelineQuality(qualityInput)
    val pixel = DerbisIsPixel
    val cardShape = if (pixel) RectangleShape else RoundedCornerShape(18.dp)
    val accent = if (pixel) PixelPalette.cyan else DerbisCyan
    val surfaceColor = if (pixel) PixelPalette.ink else DerbisPanel
    val borderColor = if (pixel) PixelPalette.outline else Color.White.copy(alpha = 0.12f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = cardShape,
        color = surfaceColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(if (pixel) RectangleShape else CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Audio Pipeline",
                        color = DerbisText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(badgeLabel.ifBlank { "Idle" })
                            append(" → ")
                            append(outputName)
                        },
                        color = DerbisMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = DerbisMuted,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(240)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(200))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (onApplyAudioSettings != null) {
                        DerbisPipelineQualityRow(
                            quality = quality,
                            accent = accent,
                            fix = qualityFix,
                            onFix = {
                                val result = maxQualityAudioSettings(
                                    current = audioSettings,
                                    audioNormalization = audioNormalization,
                                    input = qualityInput
                                )
                                qualityFix = result
                                onApplyAudioSettings(result.settings, result.audioNormalization)
                            }
                        )
                        DerbisPipelineOptimizeRow(
                            outputClassLabel = outputClass.label(),
                            accent = accent,
                            optimization = optimization,
                            onOptimize = {
                                val result = optimizedAudioSettings(output.active, audioSettings)
                                optimization = result
                                onApplyAudioSettings(result.settings, audioNormalization)
                            }
                        )
                    }
                    DerbisAudioPipelineStages(
                        track = track,
                        audioSettings = audioSettings,
                        output = output,
                        audioNormalization = audioNormalization,
                        accent = accent
                    )
                }
            }
        }
    }
}

@Composable
internal fun DerbisAudioPipelineStages(
    track: Track?,
    audioSettings: DerbisAudioSettings,
    output: DerbisAudioOutputState,
    audioNormalization: Boolean = false,
    accent: Color = DerbisCyan,
    modifier: Modifier = Modifier
) {
    val spec by rememberPlayerAudioSpec()
    val player by PlaybackService.activePlayerFlow.collectAsStateWithLifecycle()
    val enhancedMetrics by PlaybackService.enhancedAudioMetricsFlow.collectAsStateWithLifecycle()
    val isPlaying by rememberAudioBadgeIsPlaying()
    val animationsEnabled = LocalAnimationsEnabled.current
    val isSignalActive = isPlaying && animationsEnabled
    val density = LocalDensity.current

    val flowAlpha by animateFloatAsState(
        targetValue = if (isSignalActive) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isSignalActive) 420 else 280,
            easing = if (isSignalActive) LinearOutSlowInEasing else FastOutLinearInEasing
        ),
        label = "derbis-pipeline-flow-alpha"
    )
    var pulseProgress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isSignalActive) {
        if (!isSignalActive) {
            pulseProgress = 0f
            return@LaunchedEffect
        }
        val anim = Animatable(0f)
        while (isActive) {
            anim.snapTo(0f)
            anim.animateTo(1f, tween(durationMillis = 2400, easing = LinearEasing)) {
                pulseProgress = value
            }
        }
    }

    var columnCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val stageCenters = remember { mutableStateMapOf<Int, Offset>() }
    val interactionRadiusPx = with(density) { 24.dp.toPx() }
    val stageActivation: (Int) -> Float = { idx ->
        pipelineStageActivation(idx, pulseProgress, flowAlpha, stageCenters, interactionRadiusPx)
    }
    val onStageIconPositioned: (Int, Offset) -> Unit = { idx, center ->
        if (stageCenters[idx] != center) stageCenters[idx] = center
    }

    val mime = spec.mimeType.lowercase(Locale.ROOT)
    val codecString = spec.codecString.lowercase(Locale.ROOT)
    val isAtmos = isDolbyAtmosStream(mime, codecString)
    val isLossless = isLosslessAudioStream(mime, codecString)
    val formatLabel = playerAudioBadgeLabel(spec).ifBlank { "Waiting for stream" }
    val sourceLabel = track?.source?.takeIf { it.isNotBlank() } ?: "Derbis Stream"
    val rateHz = spec.sampleRateHz
    val rateLabel = rateHz?.let(::formatPipelineRate) ?: "—"
    val bitrateLabel = spec.bitrateKbps?.let { "$it kbps" } ?: "—"
    val channelsLabel = when (spec.channels) {
        1 -> "Mono (1 ch)"
        2 -> "Stereo (2 ch)"
        null -> "—"
        else -> "${spec.channels} ch Surround"
    }

    val decoderLabel = when {
        isAtmos -> "Dolby E-AC-3 JOC Decoder"
        isLossless -> "Media3 Lossless PCM / FLAC"
        spec.codec.isNotBlank() -> "Media3 ${spec.codec} Decoder"
        else -> "Media3 ExoPlayer"
    }
    val atmosSupportLabel = if (DerbisDolbyAtmos.decoderAvailable) "Hardware / OS decoder ready" else "No E-AC-3 decoder on device"

    val outputRateHz = DerbisPipelineMixerRateHz
    // AAudio with automatic offload hands the stream to the device without passing through the
    // framework mixer, so nothing is resampled even when the rates differ.
    val aaudioDirect = audioSettings.aaudioOutputEnabled &&
        audioSettings.audioOffloadPreference == AudioOffloadPreference.AUTOMATIC
    val resamplerStatus = when {
        rateHz == null -> "—"
        aaudioDirect -> "${formatPipelineRate(rateHz)} (AAudio direct)"
        rateHz == outputRateHz -> "${formatPipelineRate(rateHz)} → ${formatPipelineRate(outputRateHz)} (Native)"
        else -> "${formatPipelineRate(rateHz)} → ${formatPipelineRate(outputRateHz)} (Android Mixer)"
    }

    val eqActive = audioSettings.equalizerEnabled
    val spatialActive = audioSettings.virtualizer > 0
    val enhancedActive = audioSettings.enhancedAudioEnabled && enhancedMetrics.isActive
    val normActive = audioNormalization || audioSettings.replayGainMode != ReplayGainMode.OFF
    val replayGainActive = audioSettings.replayGainEnabled && audioSettings.replayGainMode != ReplayGainMode.OFF
    val isBluetooth = output.active?.bluetooth == true
    val deviceName = output.active?.displayName?.takeIf { it.isNotBlank() } ?: "System default"

    val bitExactVerdict = when {
        !isLossless && !isAtmos && spec.codec.isNotBlank() -> "No — lossy source (${spec.codec})"
        isAtmos -> "Spatial object mix (E-AC-3 JOC)"
        eqActive -> "No — Equalizer active"
        spatialActive -> "No — Spatial 360 active"
        enhancedActive -> "No — Enhanced Audio active"
        normActive -> "No — Loudness / ReplayGain active"
        isBluetooth -> "No — Bluetooth A2DP ($deviceName)"
        isLossless -> "Clean lossless path (Android mixer)"
        else -> "Waiting for active stream"
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {}
                .drawBehind {
                    drawDerbisSignalFlow(stageCenters, flowAlpha, pulseProgress, interactionRadiusPx, accent)
                }
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { columnCoordinates = it }
                .padding(bottom = 10.dp)
        ) {
            DerbisPipelineDivider()
            DerbisPipelineStage(
                stageIndex = 0,
                icon = Icons.AutoMirrored.Rounded.InsertDriveFile,
                title = "Track & Source",
                accent = accent,
                columnCoordinates = columnCoordinates,
                stageActivation = stageActivation,
                onStageIconPositioned = onStageIconPositioned
            ) {
                DerbisPipelineRow("Source", sourceLabel)
                DerbisPipelineRow("Format", formatLabel)
                DerbisPipelineRow("Sample Rate", rateLabel)
                DerbisPipelineRow("Bitrate", bitrateLabel)
                DerbisPipelineRow("Channels", channelsLabel)
            }

            DerbisPipelineDivider()
            DerbisPipelineStage(
                stageIndex = 1,
                icon = Icons.Rounded.Memory,
                title = "Decoder",
                accent = accent,
                columnCoordinates = columnCoordinates,
                stageActivation = stageActivation,
                onStageIconPositioned = onStageIconPositioned
            ) {
                DerbisPipelineRow("Engine", decoderLabel)
                if (spec.mimeType.isNotBlank()) DerbisPipelineRow("MIME", spec.mimeType)
                DerbisPipelineRow("Dolby Atmos", atmosSupportLabel)
            }

            DerbisPipelineDivider()
            DerbisPipelineStage(
                stageIndex = 2,
                icon = Icons.Rounded.Tune,
                title = "Resampler",
                accent = accent,
                columnCoordinates = columnCoordinates,
                stageActivation = stageActivation,
                onStageIconPositioned = onStageIconPositioned
            ) {
                DerbisPipelineRow("I/O Rate", resamplerStatus)
                DerbisPipelineRow(
                    "Path",
                    when {
                        aaudioDirect -> "AAudio direct — no mixer resampling"
                        rateHz == outputRateHz -> "Matched rate"
                        else -> "Framework mixed"
                    }
                )
            }

            DerbisPipelineDivider()
            DerbisPipelineStage(
                stageIndex = 3,
                icon = Icons.Rounded.GraphicEq,
                title = "DSP & Integrity",
                accent = accent,
                columnCoordinates = columnCoordinates,
                stageActivation = stageActivation,
                onStageIconPositioned = onStageIconPositioned
            ) {
                DerbisPipelineRow("Equalizer", if (eqActive) "Active (${audioSettings.presetId})" else "Flat (Off)")
                DerbisPipelineRow("Spatial 360", if (spatialActive) "Active" else "Off")
                DerbisPipelineRow("Enhanced Audio", if (enhancedActive) "Active (${enhancedMetrics.spectralCutoffHz.toInt()} Hz)" else "Bypassed")
                DerbisPipelineRow(
                    "Replay Gain",
                    if (replayGainActive) "On (${audioSettings.replayGainMode.storageValue})" else "Off"
                )
                DerbisPipelineRow("Limiter", if (audioSettings.limiterEnabled) "On" else "Off")
                DerbisPipelineRow("Loudness", if (normActive) "Active" else "Off")
                DerbisPipelineRow("Bit-Exact", bitExactVerdict)
            }

            DerbisPipelineDivider()
            DerbisPipelineStage(
                stageIndex = 4,
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                title = "Output Device",
                accent = accent,
                columnCoordinates = columnCoordinates,
                stageActivation = stageActivation,
                onStageIconPositioned = onStageIconPositioned
            ) {
                DerbisPipelineRow("Device", deviceName)
                DerbisPipelineRow("Route", if (isBluetooth) "Bluetooth" else "Wired / Device")
                DerbisPipelineRow("Volume", "${output.volumePercent}%")
                player?.audioSessionId?.takeIf { it > 0 }?.let {
                    DerbisPipelineRow("Audio Session", it.toString())
                }
            }
        }
    }
}

/**
 * The rate Android's mixer runs at on the device, used by both the Resampler stage row and the
 * quality score so the two can never disagree about whether the signal is being resampled.
 */
private const val DerbisPipelineMixerRateHz = 48_000

/**
 * Builds the quality model's inputs from what the pipeline already knows: the decoded stream, the
 * routed output device and the current audio settings.
 */
@Composable
internal fun derbisPipelineQualityInput(
    spec: PlayerAudioSpec,
    output: DerbisAudioOutputState,
    audioSettings: DerbisAudioSettings,
    audioNormalization: Boolean
): DerbisPipelineQualityInput {
    val route = output.active
    val source = spec.sampleRateHz
    val mime = spec.mimeType.lowercase(Locale.ROOT)
    val codecs = spec.codecString.lowercase(Locale.ROOT)
    return remember(spec, output, audioSettings, audioNormalization) {
        DerbisPipelineQualityInput(
            // HI-FI is a lossless tier too (hi-res or 24-bit), so ask the same helper the rest of
            // the pipeline uses rather than comparing the badge's tier string.
            losslessSource = isLosslessAudioStream(mime, codecs),
            atmosSource = isDolbyAtmosStream(mime, codecs),
            sampleRateHz = source,
            outputSampleRateHz = DerbisPipelineMixerRateHz,
            bluetoothOutput = route?.bluetooth == true,
            wiredOrUsbOutput = route != null && (route.wired || route.external),
            aaudioDirectPath = audioSettings.aaudioOutputEnabled &&
                audioSettings.audioOffloadPreference == AudioOffloadPreference.AUTOMATIC,
            builtInSpeakerOutput = route?.speaker == true,
            audioSettings = audioSettings,
            audioNormalization = audioNormalization
        )
    }
}

/**
 * The signal-purity score plus the one-tap "fix to 100%" control.
 *
 * The score is what the chain is currently taking out of the recording, so the number and the
 * list underneath it always agree. The fix bypasses every stage that alters the samples; anything
 * the app cannot repair — a lossy source, or Bluetooth re-encoding — is stated plainly instead of
 * being papered over with a fake 100%.
 */
@Composable
private fun DerbisPipelineQualityRow(
    quality: DerbisPipelineQuality,
    accent: Color,
    fix: DerbisQualityFix?,
    onFix: () -> Unit
) {
    val pixel = DerbisIsPixel
    val scoreColor = when {
        quality.percent >= 95 -> accent
        quality.percent >= 75 -> Color(0xFFFFC24D)
        else -> Color(0xFFFF6B6B)
    }
    Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SIGNAL QUALITY",
                color = DerbisMuted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${quality.percent}%",
                color = scoreColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(if (pixel) RectangleShape else RoundedCornerShape(3.dp))
                .background(accent.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(quality.percent / 100f)
                    .height(6.dp)
                    .clip(if (pixel) RectangleShape else RoundedCornerShape(3.dp))
                    .background(scoreColor)
            )
        }

        if (quality.losses.isNotEmpty() || quality.unfixable.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                quality.losses.forEach { loss ->
                    PipelineBullet(loss, accent)
                }
                quality.unfixable.forEach { loss ->
                    PipelineBullet(loss, DerbisMuted)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .clip(if (pixel) RectangleShape else RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = if (quality.alreadyMaximal) 0.07f else 0.14f))
                .border(
                    BorderStroke(1.dp, accent.copy(alpha = if (quality.alreadyMaximal) 0.18f else 0.34f)),
                    if (pixel) RectangleShape else RoundedCornerShape(14.dp)
                )
                .clickable(role = Role.Button, onClick = onFix)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.HighQuality,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (quality.alreadyMaximal) "Already at 100% signal quality" else "Fix pipeline to 100% quality",
                    color = DerbisText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Bypasses every stage that alters the signal",
                    color = DerbisMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        fix?.let { result ->
            Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp)) {
                Text(
                    text = "SIGNAL QUALITY ${result.percentAfter}%",
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                result.changes.forEach { change -> PipelineBullet(change, accent) }
            }
        }
    }
}

@Composable
private fun PipelineBullet(text: String, bulletColor: Color) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = bulletColor)) { append("• ") }
            withStyle(SpanStyle(color = DerbisMuted)) { append(text) }
        },
        fontSize = 11.5.sp,
        lineHeight = 15.5.sp,
        modifier = Modifier.padding(vertical = 1.dp)
    )
}

/**
 * The pipeline's device-aware optimize control: one tap re-tunes the audio chain for whatever the
 * music is actually coming out of — DAC, wired headphones, Bluetooth headset or speaker — and
 * spells out every knob it moved instead of silently changing the sound.
 */
@Composable
private fun DerbisPipelineOptimizeRow(
    outputClassLabel: String,
    accent: Color,
    optimization: DerbisAudioOptimization?,
    onOptimize: () -> Unit
) {
    val pixel = DerbisIsPixel
    Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(if (pixel) RectangleShape else RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.14f))
                .border(
                    BorderStroke(1.dp, accent.copy(alpha = 0.34f)),
                    if (pixel) RectangleShape else RoundedCornerShape(14.dp)
                )
                .clickable(role = Role.Button, onClick = onOptimize)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Optimize for $outputClassLabel",
                    color = DerbisText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Tunes the pipeline to the device you are listening on",
                    color = DerbisMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        optimization?.let { result ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 2.dp)
            ) {
                Text(
                    text = result.headline.uppercase(Locale.ROOT),
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                )
                Text(
                    text = result.profile,
                    color = DerbisText.copy(alpha = 0.9f),
                    fontSize = 11.5.sp,
                    lineHeight = 15.5.sp,
                    modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                )
                result.changes.forEach { change -> PipelineBullet(change, accent) }
            }
        }
    }
}

@Composable
private fun DerbisPipelineStage(
    stageIndex: Int,
    icon: ImageVector,
    title: String,
    accent: Color,
    columnCoordinates: LayoutCoordinates?,
    stageActivation: (Int) -> Float,
    onStageIconPositioned: (Int, Offset) -> Unit,
    content: @Composable () -> Unit
) {
    var iconCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    fun reportCenter(child: LayoutCoordinates?, parent: LayoutCoordinates?) {
        if (child == null || parent == null || !child.isAttached || !parent.isAttached) return
        val center = parent.localPositionOf(child, Offset(child.size.width / 2f, child.size.height / 2f))
        onStageIconPositioned(stageIndex, center)
    }

    LaunchedEffect(iconCoordinates, columnCoordinates) {
        reportCenter(iconCoordinates, columnCoordinates)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 16.dp, top = 11.dp, bottom = 11.dp)
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier
                    .size(16.dp)
                    .onGloballyPositioned { coords ->
                        iconCoordinates = coords
                        reportCenter(coords, columnCoordinates)
                    }
                    .graphicsLayer {
                        val act = stageActivation(stageIndex)
                        alpha = (0.72f + 0.28f * act).coerceIn(0f, 1f)
                    }
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title.uppercase(Locale.ROOT),
                color = DerbisText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
                modifier = Modifier
                    .padding(top = 3.dp)
                    .graphicsLayer {
                        val act = stageActivation(stageIndex)
                        alpha = (0.68f + 0.32f * act).coerceIn(0f, 1f)
                    }
            )
            Spacer(Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
private fun DerbisPipelineRow(label: String, value: String) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = DerbisText)) {
                append("$label: ")
            }
            withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = DerbisMuted)) {
                append(value)
            }
        },
        fontSize = 12.sp,
        lineHeight = 16.5.sp,
        modifier = Modifier.padding(vertical = 1.dp)
    )
}

@Composable
private fun DerbisPipelineDivider() {
    Box(
        modifier = Modifier
            .padding(start = 50.dp, end = 16.dp)
            .fillMaxWidth()
            .height(0.5.dp)
            .background(Color.White.copy(alpha = 0.10f))
    )
}

private fun formatPipelineRate(hz: Int): String =
    if (hz >= 1000) String.format(Locale.ROOT, "%.1f kHz", hz / 1000f) else "$hz Hz"

private fun pipelineStageActivation(
    stageIndex: Int,
    pulseProgress: Float,
    flowAlpha: Float,
    stageCenters: Map<Int, Offset>,
    radiusPx: Float
): Float {
    if (flowAlpha <= 0.01f || stageCenters.size < 2) return 0f
    val top = stageCenters.values.minOfOrNull { it.y } ?: return 0f
    val bottom = stageCenters.values.maxOfOrNull { it.y } ?: return 0f
    val span = (bottom - top).coerceAtLeast(1f)
    val pulseY = top + span * pulseProgress
    val center = stageCenters[stageIndex] ?: return 0f
    val dist = abs(pulseY - center.y)
    return ((1f - dist / (radiusPx * 1.4f)).coerceIn(0f, 1f)) * flowAlpha
}

private fun DrawScope.drawDerbisSignalFlow(
    stageCenters: Map<Int, Offset>,
    flowAlpha: Float,
    pulseProgress: Float,
    radiusPx: Float,
    accent: Color
) {
    if (size.width <= 0f || size.height <= 0f || stageCenters.size < 2) return
    val ordered = stageCenters.entries.sortedBy { it.key }.map { it.value }
    val railX = ordered.first().x
    val topY = ordered.first().y
    val bottomY = ordered.last().y
    if (bottomY <= topY) return

    val gap = 14.dp.toPx()
    for (i in 0 until ordered.lastIndex) {
        val y1 = ordered[i].y + gap
        val y2 = ordered[i + 1].y - gap
        if (y2 > y1) {
            drawLine(
                color = Color.White.copy(alpha = 0.14f),
                start = Offset(railX, y1),
                end = Offset(railX, y2),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    if (flowAlpha > 0.01f) {
        val pulseY = topY + (bottomY - topY) * pulseProgress
        val trail = 56.dp.toPx()
        val startY = (pulseY - trail).coerceAtLeast(topY)
        val endY = (pulseY + 12.dp.toPx()).coerceAtMost(bottomY)
        if (endY > startY) {
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, accent.copy(alpha = 0.85f * flowAlpha), Color.Transparent),
                    startY = startY,
                    endY = endY
                ),
                start = Offset(railX, startY),
                end = Offset(railX, endY),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        ordered.forEach { center ->
            val dist = abs(pulseY - center.y)
            val act = ((1f - dist / (radiusPx * 1.4f)).coerceIn(0f, 1f)) * flowAlpha
            if (act > 0.02f) {
                drawCircle(
                    color = accent.copy(alpha = 0.45f * act),
                    radius = (11.dp.toPx() + 3.dp.toPx() * act).coerceAtLeast(1f),
                    center = center,
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
        }
    }
}
