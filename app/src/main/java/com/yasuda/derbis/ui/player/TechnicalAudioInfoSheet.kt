@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.yasuda.derbis.ui.player

import android.media.AudioFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasuda.derbis.domain.DerbisAudioSettings
import com.yasuda.derbis.domain.PlaybackStreamDescriptor
import com.yasuda.derbis.domain.PlaybackStreamKind
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.feature.audio.DerbisAudioOutputRoute
import com.yasuda.derbis.feature.audio.DerbisAudioOutputState
import com.yasuda.derbis.feature.audio.rememberDerbisAudioOutputState
import com.yasuda.derbis.feature.cast.RemotePlaybackState
import com.yasuda.derbis.player.NativeAudioIntegration
import com.yasuda.derbis.player.PlaybackService
import com.yasuda.derbis.player.audio.DerbisAtmosStatus
import com.yasuda.derbis.player.audio.DerbisDolbyAtmos
import com.yasuda.derbis.player.audio.DerbisLosslessOutput
import com.yasuda.derbis.player.audio.derbisAtmosStatus
import com.yasuda.derbis.player.enhanced.EnhancedAudioMetrics
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import kotlin.math.roundToInt
import com.yasuda.derbis.ui.i18n.TechnicalAudioInfoCopy
import com.yasuda.derbis.ui.i18n.systemPlayerCopy
import com.yasuda.derbis.ui.i18n.technicalAudioInfoCopy
import com.yasuda.derbis.ui.theme.DerbisCyan
import com.yasuda.derbis.ui.theme.DerbisGlassBorder
import com.yasuda.derbis.ui.theme.DerbisIsPixel
import com.yasuda.derbis.ui.theme.DerbisMuted
import com.yasuda.derbis.ui.theme.DerbisPanel
import com.yasuda.derbis.ui.theme.DerbisText
import com.yasuda.derbis.ui.theme.PixelDesign
import com.yasuda.derbis.ui.theme.PixelPalette
import java.util.Locale

private val TechnicalAudioCardShape = RoundedCornerShape(18.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TechnicalAudioInfoSheet(
    track: Track,
    audioSettings: DerbisAudioSettings,
    audioNormalization: Boolean,
    /** Applies audio settings (and loudness normalisation) from the pipeline card. Null hides the controls. */
    onApplyAudioSettings: ((DerbisAudioSettings, Boolean) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val strings = LocalDerbisStrings.current
    val copy = strings.technicalAudioInfoCopy()
    val systemCopy = strings.systemPlayerCopy()
    val runtime by rememberPlayerAudioSpec()
    val player by PlaybackService.activePlayerFlow.collectAsStateWithLifecycle()
    val remotePlayback by PlaybackService.remotePlaybackStateFlow.collectAsStateWithLifecycle()
    val output = rememberDerbisAudioOutputState()
    val effectiveRuntime = remember(runtime, remotePlayback.connected) {
        technicalRuntimeSpec(runtime, remotePlayback.connected)
    }
    val source = remember(track.playbackManifest) { selectedAudioDescriptor(track) }
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    val runtimeRows = remember(effectiveRuntime, player?.audioSessionId, copy, remotePlayback.connected) {
        if (remotePlayback.connected) {
            emptyList()
        } else {
            buildList {
                add(copy.codec to effectiveRuntime.codec.ifBlank { copy.unavailable })
                effectiveRuntime.bitrateKbps?.let { add(copy.bitrate to "$it kbps") }
                effectiveRuntime.sampleRateHz?.let { add(copy.sampleRate to formatTechnicalSampleRate(it)) }
                effectiveRuntime.channels?.let { add(copy.channels to formatTechnicalChannels(it)) }
                effectiveRuntime.mimeType.takeIf(String::isNotBlank)?.let { add(copy.mime to it) }
                effectiveRuntime.codecString.takeIf(String::isNotBlank)?.let { add(copy.codecId to it) }
                player?.audioSessionId?.takeIf { it > 0 }?.let { add(copy.audioSession to it.toString()) }
            }
        }
    }

    val sourceRows = remember(track.playbackManifest, track.source, copy) {
        buildSourceRows(track, source, copy)
    }

    val enhancedMetrics by PlaybackService.enhancedAudioMetricsFlow.collectAsStateWithLifecycle()
    val enhancedRows = remember(
        audioSettings.enhancedAudioEnabled,
        enhancedMetrics,
        effectiveRuntime.sampleRateHz,
        copy
    ) {
        buildEnhancedAudioRows(
            enabled = audioSettings.enhancedAudioEnabled,
            metrics = enhancedMetrics,
            sourceSampleRateHz = effectiveRuntime.sampleRateHz ?: source?.sampleRate,
            copy = copy
        )
    }

    val atmosDecoderAvailable = remember { DerbisDolbyAtmos.decoderAvailable }
    val outputRows = remember(
        output,
        audioSettings,
        audioNormalization,
        copy,
        systemCopy,
        remotePlayback,
        atmosDecoderAvailable
    ) {
        buildTechnicalOutputRows(
            output = output,
            settings = audioSettings,
            audioNormalization = audioNormalization,
            copy = copy,
            systemCopy = systemCopy,
            remotePlayback = remotePlayback,
            dolbyAtmosSupported = atmosDecoderAvailable
        )
    }

    val pixel = DerbisIsPixel
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = if (pixel) RectangleShape else androidx.compose.material3.BottomSheetDefaults.ExpandedShape,
        containerColor = if (pixel) PixelPalette.black else DerbisPanel
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 28.dp)
        ) {
            Text(
                text = copy.title,
                color = DerbisText,
                fontSize = 23.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = copy.subtitle,
                color = DerbisMuted,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
            )

            TechnicalAudioHero(
                codec = effectiveRuntime.codec.ifBlank { technicalSourceCodec(source).orEmpty().ifBlank { copy.unavailable } },
                quality = effectiveRuntime.bitrateKbps?.let { "$it kbps" }
                    ?: technicalSourceBitrateKbps(source)?.let { "$it kbps" }
                    ?: track.playbackManifest?.alternativeSource?.bitrateKbps?.takeIf { it > 0 }?.let { "$it kbps" }
                    ?: source?.qualityLabel?.takeIf(String::isNotBlank)
                    ?: copy.unavailable,
                sampleRate = effectiveRuntime.sampleRateHz?.let(::formatTechnicalSampleRate)
                    ?: source?.sampleRate?.takeIf { it > 0 }?.let(::formatTechnicalSampleRate)
                    ?: copy.unavailable,
                codecLabel = copy.codec,
                qualityLabel = copy.bitrate,
                sampleRateLabel = copy.sampleRate
            )

            DerbisAudioPipelineCard(
                track = track,
                audioSettings = audioSettings,
                output = output,
                audioNormalization = audioNormalization,
                initiallyExpanded = true,
                onApplyAudioSettings = onApplyAudioSettings,
                modifier = Modifier.padding(top = 14.dp)
            )

            TechnicalAudioSection(copy.runtime, runtimeRows)
            TechnicalAudioSection(copy.source, sourceRows)
            TechnicalAudioSection(copy.enhancedAudio, enhancedRows)
            TechnicalAudioSection(copy.outputAndDsp, outputRows)
        }
    }
}

/**
 * The format bar under the sheet's title: codec, bitrate and sample rate as three equal columns.
 *
 * Each column is centred and labelled. Previously the values were left-aligned inside equal
 * thirds, which left the codec flush against the pill's left edge and a dead gap after the last
 * value, so the bar read as broken rather than as a row of statistics.
 */
@Composable
private fun TechnicalAudioHero(
    codec: String,
    quality: String,
    sampleRate: String,
    codecLabel: String,
    qualityLabel: String,
    sampleRateLabel: String
) {
    val pixel = DerbisIsPixel
    val accent = if (pixel) PixelPalette.cyan else DerbisCyan
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 18.dp),
        shape = if (pixel) RectangleShape else RoundedCornerShape(22.dp),
        color = if (pixel) PixelPalette.panel else DerbisCyan.copy(alpha = 0.08f),
        border = BorderStroke(
            if (pixel) PixelDesign.border else 1.dp,
            if (pixel) PixelPalette.outline else DerbisCyan.copy(alpha = 0.22f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TechnicalHeroMetric(
                label = codecLabel,
                value = codec,
                valueColor = accent,
                modifier = Modifier.weight(1f)
            )
            TechnicalHeroDivider(accent)
            TechnicalHeroMetric(
                label = qualityLabel,
                value = quality,
                modifier = Modifier.weight(1f)
            )
            TechnicalHeroDivider(accent)
            TechnicalHeroMetric(
                label = sampleRateLabel,
                value = sampleRate,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TechnicalHeroDivider(accent: Color) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(26.dp)
            .background(accent.copy(alpha = 0.22f))
    )
}

@Composable
private fun TechnicalHeroMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = DerbisText
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label.uppercase(Locale.ROOT),
            color = DerbisMuted,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 3.dp)
        )
    }
}

@Composable
private fun TechnicalAudioSection(title: String, rows: List<Pair<String, String>>) {
    if (rows.isEmpty()) return
    val pixel = DerbisIsPixel
    Text(
        text = title,
        color = DerbisCyan,
        fontSize = 10.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.25.sp,
        modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 18.dp),
        shape = if (pixel) RectangleShape else TechnicalAudioCardShape,
        color = if (pixel) PixelPalette.ink else DerbisText.copy(alpha = 0.025f),
        border = BorderStroke(1.dp, if (pixel) PixelPalette.outline else DerbisGlassBorder.copy(alpha = 0.7f))
    ) {
        Column {
            rows.forEachIndexed { index, row ->
                TechnicalAudioRow(row.first, row.second)
                if (index != rows.lastIndex) {
                    HorizontalDivider(
                        color = if (pixel) PixelPalette.panel else DerbisGlassBorder.copy(alpha = 0.55f),
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TechnicalAudioRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 15.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = label,
            color = DerbisMuted,
            fontSize = 12.sp,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            color = DerbisText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.58f)
        )
    }
}

internal fun technicalRuntimeSpec(runtime: PlayerAudioSpec, remoteConnected: Boolean): PlayerAudioSpec =
    if (remoteConnected) PlayerAudioSpec() else runtime

internal fun buildTechnicalOutputRows(
    output: DerbisAudioOutputState,
    settings: DerbisAudioSettings,
    audioNormalization: Boolean,
    copy: TechnicalAudioInfoCopy,
    systemCopy: com.yasuda.derbis.ui.i18n.DerbisSystemPlayerCopy,
    remotePlayback: RemotePlaybackState,
    dolbyAtmosSupported: Boolean = true
): List<Pair<String, String>> {
    if (remotePlayback.connected) {
        val device = remotePlayback.deviceName?.trim()?.takeIf(String::isNotBlank) ?: copy.remotePlayback
        return listOf(
            copy.output to device,
            copy.route to copy.remotePlayback,
            copy.engine to "Google Cast",
            copy.processing to copy.receiverManaged
        )
    }

    val route = output.active
    val routeType = technicalRouteLabel(route, systemCopy)
    return listOf(
        copy.output to (route?.displayName?.ifBlank { routeType } ?: routeType),
        copy.route to routeType,
        copy.volume to "${output.volumePercent}%",
        copy.engine to "Media3 · ExoPlayer",
        copy.path to technicalOutputPath(settings, copy),
        copy.processing to buildProcessingLabel(settings, audioNormalization, copy),
        copy.lossless to technicalLosslessOutputLabel(route),
        copy.dolbyAtmos to technicalDolbyAtmosLabel(settings.dolbyAtmosEnabled, dolbyAtmosSupported)
    )
}

/**
 * Whether an Atmos rendition would actually be taken, and why not when it would not.
 *
 * Neither half alone is the answer: a phone with the decoder and the switch off will not play
 * Atmos, and neither will one with the switch on and no decoder — that one is the case that
 * ends in silence rather than in sound.
 */
internal fun technicalDolbyAtmosLabel(enabled: Boolean, decoderAvailable: Boolean): String =
    when (derbisAtmosStatus(decoderAvailable, enabled)) {
        DerbisAtmosStatus.WANTED -> "Yes · E-AC-3 decoder available"
        DerbisAtmosStatus.DISABLED -> "Off · switched off in Settings"
        DerbisAtmosStatus.NO_DECODER -> "No · no E-AC-3 decoder on this phone"
    }

/**
 * Whether the connected route can carry the source's samples without a lossy step, and whether
 * the sink is able to keep them above 16-bit. Same rule the player itself applies when it picks
 * float or PCM16 output.
 */
internal fun technicalLosslessOutputLabel(route: DerbisAudioOutputRoute?): String {
    if (route == null) return "Unavailable"
    val decision = DerbisLosslessOutput.decide(setOf(route.type))
    return when {
        !decision.capable -> "No · 16-bit path"
        route.encodings.contains(AudioFormat.ENCODING_PCM_FLOAT) -> "Yes · 24-bit capable"
        else -> "Yes · 16-bit path"
    }
}

/**
 * Builds a [PlayerAudioSpec] from what the track's own resolved playback manifest says.
 *
 * The live player only publishes a stream once it has actually resolved one, so every quality
 * badge in the app was blank on a paused or still-loading track even though the track already knew
 * its codec, bitrate and sample rate. This derives the same fields from the manifest so a badge
 * has something true to show straight away.
 */
internal fun trackAudioSpecFallback(track: Track?): PlayerAudioSpec {
    val descriptor = track?.let(::selectedAudioDescriptor) ?: return PlayerAudioSpec()
    val codec = descriptor.codec.trim()
    val mime = descriptor.mimeType.trim()
    return PlayerAudioSpec(
        codec = codec.uppercase(Locale.ROOT)
            .ifBlank { playerAudioCodecLabel(mime, codec).uppercase(Locale.ROOT) },
        bitrateKbps = technicalSourceBitrateKbps(descriptor),
        sampleRateHz = descriptor.sampleRate.takeIf { it > 0 },
        mimeType = mime,
        codecString = codec,
        quality = descriptor.qualityLabel.trim().takeIf { it.isNotBlank() }
    )
}

internal fun selectedAudioDescriptor(track: Track): PlaybackStreamDescriptor? {
    val streams = track.playbackManifest?.streams.orEmpty()
    return streams.firstOrNull { it.selected && it.kind == PlaybackStreamKind.AUDIO }
        ?: streams.firstOrNull { it.selected && it.kind == PlaybackStreamKind.MUXED }
        ?: streams.firstOrNull { it.selected && it.kind == PlaybackStreamKind.HLS }
}

internal fun buildSourceRows(
    track: Track,
    stream: PlaybackStreamDescriptor?,
    copy: TechnicalAudioInfoCopy
): List<Pair<String, String>> {
    val manifest = track.playbackManifest
    val alternative = manifest?.alternativeSource
    return buildList {
        val provider = alternative?.providerId?.takeIf(String::isNotBlank)
            ?: manifest?.provider?.takeIf(String::isNotBlank)
            ?: track.source.takeIf(String::isNotBlank)
        provider?.let { add(copy.provider to it) }
        stream?.deliveryMethod?.name?.let { add(copy.delivery to it) }
        stream?.container?.takeIf(String::isNotBlank)?.uppercase(Locale.ROOT)?.let { add(copy.container to it) }
        technicalSourceCodec(stream)?.let { add(copy.codec to it) }
        technicalSourceBitrateKbps(stream)?.let { add(copy.bitrate to "$it kbps") }
        stream?.sampleRate?.takeIf { it > 0 }?.let { add(copy.sampleRate to formatTechnicalSampleRate(it)) }
        stream?.bitDepth?.takeIf { it > 0 }?.let { add(copy.bitDepth to "$it-bit") }
        stream?.qualityLabel?.takeIf(String::isNotBlank)?.let { add(copy.quality to it) }
        stream?.itag?.takeIf { it >= 0 }?.let { add(copy.streamId to "itag $it") }
        manifest?.loudnessDb?.takeIf { it.isFinite() }?.let {
            add(copy.loudness to String.format(Locale.ROOT, "%+.1f dB", it))
        }
        technicalLosslessState(stream)?.let { isLossless ->
            add(copy.lossless to if (isLossless) copy.yes else copy.no)
        }
        alternative?.let {
            add(copy.verifiedSource to "${it.providerId} · ${it.bitrateKbps} kbps · ${it.verdict.name}")
            add(copy.confidence to "${it.confidence.coerceIn(0, 100)}%")
        }
    }
}

private fun technicalLosslessState(stream: PlaybackStreamDescriptor?): Boolean? {
    val descriptor = stream ?: return null

    val codec = descriptor.codec.trim().lowercase(Locale.ROOT)
    val container = descriptor.container.trim().lowercase(Locale.ROOT)
    val mime = descriptor.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
    if (
        codec.contains("flac") || codec.contains("alac") || codec.contains("pcm") ||
        container == "flac" || container == "alac" || container == "wav" ||
        mime == "audio/flac" || mime == "audio/x-flac" || mime == "audio/alac" || mime == "audio/wav"
    ) {
        return true
    }

    val knownLossy = codec.contains("mp4a") || codec.contains("aac") || codec.contains("opus") ||
        codec.contains("vorbis") || codec.contains("mp3") || codec.contains("ac-3") || codec.contains("ec-3") ||
        mime == "audio/mp4" || mime == "audio/mpeg" || mime == "audio/webm" || mime == "audio/aac" ||
        mime == "audio/ogg"
    return if (knownLossy) false else null
}

internal fun buildEnhancedAudioRows(
    enabled: Boolean,
    metrics: EnhancedAudioMetrics,
    sourceSampleRateHz: Int?,
    copy: TechnicalAudioInfoCopy
): List<Pair<String, String>> = buildList {
    if (!enabled) {
        add(copy.status to copy.off)
        return@buildList
    }

    if (metrics.bypassed) {
        add(copy.status to copy.bypassed)
        metrics.bypassReason?.let { reason ->
            add(copy.bypassReason to reason.label)
        }
    } else {
        add(copy.status to copy.active)
        add(copy.engine to "Derbis Band Replication")
        val processingRate = sourceSampleRateHz?.takeIf { it > 0 } ?: 44_100
        add(copy.processing to "${formatTechnicalSampleRate(processingRate)} · 32-bit float")
        if (metrics.deficitConfidence > 0f) {
            add(copy.confidence to "${(metrics.deficitConfidence * 100).roundToInt()}%")
        }
    }
}

internal fun buildProcessingLabel(
    settings: DerbisAudioSettings,
    audioNormalization: Boolean,
    copy: TechnicalAudioInfoCopy
): String = buildList {
    val equalizerActive = settings.equalizerEnabled
    val replayGainActive = settings.replayGainActive
    val virtualizerActive = equalizerActive && settings.virtualizer > 0
    val preampActive = equalizerActive && settings.preampDb != 0f
    val limiterActive = settings.limiterEnabled &&
        (equalizerActive || virtualizerActive || replayGainActive || audioNormalization)

    if (audioNormalization) add(copy.normalization)
    // Karaoke changes what leaves the DAC, so the technical sheet has to say so.
    if (settings.karaokeMode) add("Karaoke")
    if (settings.monoEnabled) add("Mono")
    if (equalizerActive) add(copy.equalizer)
    if (replayGainActive) add("ReplayGain ${settings.effectiveReplayGainMode.name}")
    if (limiterActive) add(copy.limiter)
    if (virtualizerActive) add("${copy.virtualizer} ${settings.virtualizer}%")
    if (preampActive) {
        add("${copy.preamp} ${String.format(Locale.ROOT, "%+.1f dB", settings.preampDb)}")
    }
}.ifEmpty { listOf(copy.none) }.joinToString(" · ")

internal fun technicalOutputPath(
    settings: DerbisAudioSettings,
    copy: TechnicalAudioInfoCopy,
    nativeSupported: Boolean = NativeAudioIntegration.isAaudioOutputSupported()
): String = when {
    settings.aaudioOutputEnabled && nativeSupported -> "AAudio / Oboe · ${copy.requested}"
    settings.aaudioOutputEnabled -> "AudioTrack · ${copy.fallback}"
    else -> "AudioTrack"
}

private fun technicalRouteLabel(
    route: DerbisAudioOutputRoute?,
    copy: com.yasuda.derbis.ui.i18n.DerbisSystemPlayerCopy
): String = when {
    route == null -> copy.systemManaged
    route.bluetooth -> copy.bluetooth
    route.wired -> copy.wired
    route.external -> copy.external
    route.speaker -> copy.speaker
    else -> copy.systemManaged
}

private fun PlaybackStreamDescriptor.effectiveBitrateKbps(): Int? =
    averageBitrate.takeIf { it > 0 }?.div(1_000)
        ?: bitrate.takeIf { it > 0 }?.div(1_000)

internal fun technicalSourceBitrateKbps(stream: PlaybackStreamDescriptor?): Int? =
    stream
        ?.takeUnless { it.kind == PlaybackStreamKind.MUXED || it.kind == PlaybackStreamKind.VIDEO }
        ?.effectiveBitrateKbps()

internal fun technicalSourceCodec(stream: PlaybackStreamDescriptor?): String? {
    val codec = stream?.codec?.trim()?.takeIf(String::isNotBlank) ?: return null
    if (stream.kind != PlaybackStreamKind.MUXED) return codec
    return codec.split(',')
        .asSequence()
        .map(String::trim)
        .firstOrNull { value ->
            val normalized = value.lowercase(Locale.ROOT)
            AUDIO_CODEC_PREFIXES.any { prefix -> normalized.startsWith(prefix) }
        }
}

private val AUDIO_CODEC_PREFIXES = listOf(
    "mp4a",
    "aac",
    "opus",
    "vorbis",
    "flac",
    "alac",
    "ac-3",
    "ec-3",
    "mp3"
)

internal fun formatTechnicalSampleRate(sampleRateHz: Int): String {
    if (sampleRateHz <= 0) return ""
    return if (sampleRateHz % 1_000 == 0) {
        "${sampleRateHz / 1_000} kHz"
    } else {
        String.format(Locale.ROOT, "%.1f kHz", sampleRateHz / 1_000f)
    }
}

internal fun formatTechnicalChannels(channels: Int): String = when (channels) {
    1 -> "1.0"
    2 -> "2.0"
    6 -> "5.1"
    8 -> "7.1"
    else -> "${channels.coerceAtLeast(0)} ch"
}
