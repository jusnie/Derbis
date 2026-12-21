package com.yasuda.derbis.ui

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Shape
import android.media.AudioDeviceInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.DerbisAudioSettings
import com.yasuda.derbis.domain.PlaybackStreamKind
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.feature.audio.DerbisAudioOutputRoute
import com.yasuda.derbis.feature.audio.DerbisAudioOutputState
import com.yasuda.derbis.feature.audio.openDerbisSystemOutputSwitcher
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.i18n.systemPlayerCopy
import com.yasuda.derbis.ui.theme.DerbisCyan
import com.yasuda.derbis.ui.theme.DerbisMuted
import com.yasuda.derbis.ui.theme.DerbisText
import java.util.Locale
import androidx.compose.ui.graphics.Color
import com.yasuda.derbis.ui.theme.obsidianCardSurface
import com.yasuda.derbis.ui.theme.obsidianGlassOrb

private val OutputHeroShape = RoundedCornerShape(28.dp)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DerbisOutputHub(
    output: DerbisAudioOutputState,
    track: Track?,
    audioSettings: DerbisAudioSettings
) {
    val strings = LocalDerbisStrings.current
    val copy = strings.systemPlayerCopy()
    val context = LocalContext.current
    val route = output.active
    val stream = track?.playbackManifest?.streams
        ?.firstOrNull { descriptor ->
            descriptor.selected && descriptor.kind in setOf(PlaybackStreamKind.AUDIO, PlaybackStreamKind.MUXED)
        }
    val routeSummary = outputRouteLabel(route, copy)
    val streamDetails = buildStreamDetails(
        stream?.codec,
        stream?.bitrate ?: 0,
        stream?.averageBitrate ?: 0,
        stream?.sampleRate ?: 0
    )
    val dspActive = audioSettings.equalizerEnabled ||
        audioSettings.replayGainActive ||
        audioSettings.virtualizer > 0 ||
        audioSettings.preampDb != 0f

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = copy.outputTitle,
            color = DerbisCyan,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.2.sp,
            modifier = Modifier.padding(start = 6.dp, top = 6.dp)
        )
        val outputGlass = com.yasuda.derbis.ui.theme.DerbisIsLiquidGlass
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (outputGlass) {
                        Modifier.obsidianCardSurface(OutputHeroShape, shadowDp = 12.dp)
                    } else {
                        Modifier.background(AudioTonalSurface, OutputHeroShape)
                    }
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier
                            .size(54.dp)
                            .then(if (outputGlass) Modifier.obsidianGlassOrb(6.dp) else Modifier),
                        shape = if (outputGlass) CircleShape else MaterialShapes.Cookie9Sided.toShape(),
                        color = if (outputGlass) Color.Transparent else DerbisCyan.copy(alpha = 0.2f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = outputRouteIcon(route),
                                contentDescription = null,
                                tint = if (outputGlass) Color(0xFFF5F5F7) else DerbisCyan,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = copy.currentOutput,
                            color = DerbisCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = route?.displayName?.ifBlank { routeSummary } ?: routeSummary,
                            color = DerbisText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$routeSummary · ${output.volumePercent}%",
                            color = DerbisMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    OutputMetric(
                        label = copy.streamQuality,
                        value = streamDetails.ifBlank { track?.source?.ifBlank { "Auto" } ?: "Auto" },
                        shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutputMetric(
                        label = "DSP",
                        value = if (dspActive) copy.dspActive else copy.dspOff,
                        shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 18.dp, bottomEnd = 18.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = copy.systemManaged,
                        color = DerbisMuted,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { openDerbisSystemOutputSwitcher(context) },
                        shape = CircleShape,
                        colors = ButtonDefaults.textButtonColors(containerColor = DerbisCyan.copy(alpha = 0.16f)),
                        modifier = Modifier.sizeIn(minHeight = 48.dp)
                    ) {
                        Text(copy.chooseOutput, color = DerbisCyan, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (output.connected.size > 1) {
            Text(
                text = output.connected
                    .filterNot { candidate ->
                        route != null && candidate.sameRouteAs(route)
                    }
                    .take(2)
                    .joinToString(" · ") { it.displayName },
                color = DerbisMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun OutputMetric(label: String, value: String, shape: Shape, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = DerbisAdaptiveChip,
        shape = shape
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(label, color = DerbisMuted, fontSize = 10.sp, fontWeight = FontWeight.Medium)
            Text(
                value,
                color = DerbisText,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun DerbisAudioOutputRoute.sameRouteAs(other: DerbisAudioOutputRoute): Boolean =
    if (stableKey != null && other.stableKey != null) {
        stableKey == other.stableKey
    } else {
        type == other.type && displayName.equals(other.displayName, ignoreCase = true)
    }

private fun outputRouteLabel(
    route: DerbisAudioOutputRoute?,
    copy: com.yasuda.derbis.ui.i18n.DerbisSystemPlayerCopy
): String = when {
    route == null -> copy.speaker
    route.bluetooth -> copy.bluetooth
    route.wired -> copy.wired
    route.external -> copy.external
    route.speaker -> copy.speaker
    else -> copy.systemManaged
}

private fun outputRouteIcon(route: DerbisAudioOutputRoute?): ImageVector = when {
    route == null -> Icons.Rounded.PhoneAndroid
    route.bluetooth || route.wired -> Icons.Rounded.Headphones
    route.external || route.type in setOf(
        AudioDeviceInfo.TYPE_HDMI,
        AudioDeviceInfo.TYPE_HDMI_ARC,
        AudioDeviceInfo.TYPE_HDMI_EARC
    ) -> Icons.Rounded.Usb
    route.speaker -> Icons.Rounded.Speaker
    else -> Icons.Rounded.PhoneAndroid
}

internal fun buildStreamDetails(codec: String?, bitrate: Int, averageBitrate: Int, sampleRate: Int): String {
    val parts = mutableListOf<String>()
    codec?.trim()?.takeIf(String::isNotBlank)?.let { raw ->
        parts += raw.substringBefore('.').uppercase(Locale.ROOT)
    }
    val effectiveBitrate = averageBitrate.coerceAtLeast(bitrate)
    if (effectiveBitrate > 0) parts += "${effectiveBitrate / 1000} kbps"
    if (sampleRate > 0) {
        val khz = sampleRate / 1000f
        parts += if (sampleRate % 1000 == 0) {
            "${sampleRate / 1000} kHz"
        } else {
            String.format(Locale.ROOT, "%.1f kHz", khz)
        }
    }
    return parts.joinToString(" · ")
}
