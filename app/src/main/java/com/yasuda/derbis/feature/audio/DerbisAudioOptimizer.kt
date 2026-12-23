package com.yasuda.derbis.feature.audio

import android.media.AudioDeviceInfo
import com.yasuda.derbis.domain.DerbisAudioSettings
import com.yasuda.derbis.domain.ReplayGainMode
import java.util.Locale

/**
 * The kind of thing the music is actually coming out of, as far as the pipeline is concerned.
 *
 * The pipeline's job is different on each of these: a USB DAC wants to be left alone so the bits
 * arrive untouched, a Bluetooth headset has already thrown bits away in its codec, and a phone
 * speaker has no stereo image to place anything in.
 */
internal enum class DerbisOutputClass {
    /** An external USB DAC: the one output that can actually be bit-exact. */
    USB_DAC,

    /** Wired or USB-headset headphones. */
    WIRED_HEADPHONES,

    /** Bluetooth headphones (A2DP / BLE headset / SCO). */
    BLUETOOTH_HEADPHONES,

    /** A Bluetooth speaker, soundbar, car head unit. */
    BLUETOOTH_SPEAKER,

    /** The phone's own speaker. */
    BUILT_IN_SPEAKER,

    /** Nothing routed yet, or a route we cannot classify. */
    UNKNOWN
}

/**
 * What "optimize for this device" produced: the settings to apply, plus a plain-language account
 * of every knob it moved, so the listener can see what happened instead of trusting a black box.
 */
internal data class DerbisAudioOptimization(
    val outputClass: DerbisOutputClass,
    val deviceLabel: String,
    val headline: String,
    /** What the chain is configured to do for this output, whether or not anything changed. */
    val profile: String,
    val changes: List<String>,
    val settings: DerbisAudioSettings
)

/** Name of the output class, for the button and the result line. */
internal fun DerbisOutputClass.label(): String = when (this) {
    DerbisOutputClass.USB_DAC -> "USB DAC"
    DerbisOutputClass.WIRED_HEADPHONES -> "wired headphones"
    DerbisOutputClass.BLUETOOTH_HEADPHONES -> "Bluetooth headphones"
    DerbisOutputClass.BLUETOOTH_SPEAKER -> "Bluetooth speaker"
    DerbisOutputClass.BUILT_IN_SPEAKER -> "phone speaker"
    DerbisOutputClass.UNKNOWN -> "this device"
}

/**
 * Classifies the routed output device. Mirrors the speaker-name heuristics already used by the
 * 360 experience so a "JBL Flip" is treated as a speaker and not as headphones.
 */
internal fun derbisOutputClassOf(route: DerbisAudioOutputRoute?): DerbisOutputClass {
    if (route == null) return DerbisOutputClass.UNKNOWN
    val type = route.type
    if (type == AudioDeviceInfo.TYPE_USB_DEVICE) return DerbisOutputClass.USB_DAC
    if (route.bluetooth) {
        val name = route.displayName.trim().lowercase(Locale.ROOT)
        val looksLikeSpeaker = derbisSpeakerNameMarkers.any { name.contains(it) }
        return if (looksLikeSpeaker) DerbisOutputClass.BLUETOOTH_SPEAKER else DerbisOutputClass.BLUETOOTH_HEADPHONES
    }
    if (route.speaker) return DerbisOutputClass.BUILT_IN_SPEAKER
    if (isDerbis360HeadphoneOutputType(type) || route.wired) return DerbisOutputClass.WIRED_HEADPHONES
    return DerbisOutputClass.UNKNOWN
}

private val derbisSpeakerNameMarkers = listOf(
    "speaker", "soundbar", "television", " tv", "receiver", "homepod", "sonos",
    "boombox", "partybox", "car audio", "android auto", "echo", "nest audio"
)

/**
 * Tunes the audio pipeline for [route] starting from [current].
 *
 * The rules follow what the output can actually deliver rather than a generic "make it louder"
 * preset:
 *
 * - **USB DAC** — bit-exact is the whole point of the device, so every DSP stage that rewrites the
 *   samples is bypassed (enhanced audio, spatial, Atmos) and AAudio is preferred to skip the
 *   mixer's resampling.
 * - **Wired headphones** — can genuinely render binaural spatial, so 360 stays available; the
 *   Atmos mix is off by default because a track's Atmos master is lossy and the same release is
 *   usually held as FLAC (see [DerbisAudioSettings.dolbyAtmosEnabled]).
 * - **Bluetooth headphones** — the A2DP/BLE codec has already discarded information, so spatial
 *   is off (it would re-process an already-lossy stream) while enhanced audio and replay gain are
 *   kept to rebuild what the codec took and even out level between tracks. AAudio is off: it
 *   fights the Bluetooth routing path.
 * - **Speakers** — no stereo image to place spatial audio in, so it is off; replay gain plus the
 *   clipping guard keeps small drivers from distorting.
 * - **Unknown** — a safe baseline rather than a guess: limiter, replay gain and enhanced audio on.
 *
 * Only the knobs named in [DerbisAudioOptimization.changes] are touched; everything else the
 * listener already set is preserved.
 */
internal fun optimizedAudioSettings(
    route: DerbisAudioOutputRoute?,
    current: DerbisAudioSettings
): DerbisAudioOptimization {
    val outputClass = derbisOutputClassOf(route)
    val deviceLabel = route?.displayName?.takeIf { it.isNotBlank() } ?: outputClass.label()
    val changes = mutableListOf<String>()

    var next = current

    fun update(summary: String, transform: (DerbisAudioSettings) -> DerbisAudioSettings) {
        next = transform(next)
        changes += summary
    }

    when (outputClass) {
        DerbisOutputClass.USB_DAC -> {
            if (current.enhancedAudioEnabled) {
                update("Enhanced audio off — the DAC should receive untouched samples") {
                    it.copy(enhancedAudioEnabled = false)
                }
            }
            if (current.eightDAudioEnabled) {
                update("Spatial 360 off — it would re-mix the bit-exact stream") {
                    it.copy(eightDAudioEnabled = false)
                }
            }
            if (current.dolbyAtmosEnabled) {
                update("Dolby Atmos off — E-AC-3 is lossy, the stereo master is bit-exact") {
                    it.copy(dolbyAtmosEnabled = false)
                }
            }
            if (!current.aaudioOutputEnabled) {
                update("AAudio on — bypasses the framework mixer's resampling") {
                    it.copy(aaudioOutputEnabled = true)
                }
            }
            if (!current.limiterEnabled) {
                update("Limiter on — protects the DAC from inter-sample peaks") { it.copy(limiterEnabled = true) }
            }
        }

        DerbisOutputClass.WIRED_HEADPHONES -> {
            if (current.dolbyAtmosEnabled) {
                update("Dolby Atmos off — wired headphones get the bit-exact stereo master") {
                    it.copy(dolbyAtmosEnabled = false)
                }
            }
            if (!current.enhancedAudioEnabled) {
                update("Enhanced audio on — rebuilds detail lost in lossy sources") {
                    it.copy(enhancedAudioEnabled = true)
                }
            }
            if (!current.eightDAudioEnabled) {
                update("Spatial 360 on — headphones can render the binaural image") {
                    it.copy(eightDAudioEnabled = true)
                }
            }
            if (!current.replayGainEnabled || current.replayGainMode == ReplayGainMode.OFF) {
                update("Replay gain on (track) — evens out level between songs") {
                    it.copy(replayGainEnabled = true, replayGainMode = ReplayGainMode.TRACK)
                }
            }
            if (!current.limiterEnabled) {
                update("Limiter on — catches peaks on sensitive drivers") { it.copy(limiterEnabled = true) }
            }
        }

        DerbisOutputClass.BLUETOOTH_HEADPHONES -> {
            if (current.eightDAudioEnabled) {
                update("Spatial 360 off — it would re-process an already lossy Bluetooth stream") {
                    it.copy(eightDAudioEnabled = false)
                }
            }
            if (current.aaudioOutputEnabled) {
                update("AAudio off — it conflicts with the Bluetooth routing path") {
                    it.copy(aaudioOutputEnabled = false)
                }
            }
            if (current.dolbyAtmosEnabled) {
                update("Dolby Atmos off — the Bluetooth codec cannot carry it intact") {
                    it.copy(dolbyAtmosEnabled = false)
                }
            }
            if (!current.enhancedAudioEnabled) {
                update("Enhanced audio on — rebuilds detail the Bluetooth codec discarded") {
                    it.copy(enhancedAudioEnabled = true)
                }
            }
            if (!current.replayGainEnabled || current.replayGainMode == ReplayGainMode.OFF) {
                update("Replay gain on (track) — smooths level jumps between tracks") {
                    it.copy(replayGainEnabled = true, replayGainMode = ReplayGainMode.TRACK)
                }
            }
            if (!current.limiterEnabled) {
                update("Limiter on — prevents clipping after re-encoding") { it.copy(limiterEnabled = true) }
            }
        }

        DerbisOutputClass.BLUETOOTH_SPEAKER, DerbisOutputClass.BUILT_IN_SPEAKER -> {
            if (current.eightDAudioEnabled) {
                update("Spatial 360 off — a speaker has no stereo image to place it in") {
                    it.copy(eightDAudioEnabled = false)
                }
            }
            if (current.aaudioOutputEnabled) {
                update("AAudio off — the speaker path mixes through the framework") {
                    it.copy(aaudioOutputEnabled = false)
                }
            }
            if (!current.enhancedAudioEnabled) {
                update("Enhanced audio on — recovers detail small drivers lose") {
                    it.copy(enhancedAudioEnabled = true)
                }
            }
            if (!current.replayGainEnabled || current.replayGainMode == ReplayGainMode.OFF) {
                update("Replay gain on (track) — keeps quiet tracks audible") {
                    it.copy(replayGainEnabled = true, replayGainMode = ReplayGainMode.TRACK)
                }
            }
            if (!current.replayGainPreventClipping) {
                update("Clipping guard on — protects small drivers") { it.copy(replayGainPreventClipping = true) }
            }
            if (!current.limiterEnabled) {
                update("Limiter on — stops distortion at high volume") { it.copy(limiterEnabled = true) }
            }
        }

        DerbisOutputClass.UNKNOWN -> {
            if (!current.enhancedAudioEnabled) {
                update("Enhanced audio on") { it.copy(enhancedAudioEnabled = true) }
            }
            if (!current.replayGainEnabled || current.replayGainMode == ReplayGainMode.OFF) {
                update("Replay gain on (track)") {
                    it.copy(replayGainEnabled = true, replayGainMode = ReplayGainMode.TRACK)
                }
            }
            if (!current.limiterEnabled) {
                update("Limiter on") { it.copy(limiterEnabled = true) }
            }
        }
    }

    if (changes.isEmpty()) {
        changes += "Already optimal — nothing needed changing"
    }

    val profile = when (outputClass) {
        DerbisOutputClass.USB_DAC ->
            "Bit-exact priority: every DSP stage bypassed, AAudio preferred"
        DerbisOutputClass.WIRED_HEADPHONES ->
            "Bit-exact stereo with binaural spatial available"
        DerbisOutputClass.BLUETOOTH_HEADPHONES ->
            "Rebuilt detail, levelled tracks, spatial off for the codec"
        DerbisOutputClass.BLUETOOTH_SPEAKER, DerbisOutputClass.BUILT_IN_SPEAKER ->
            "Levelled tracks, clipping guard, no spatial on a single enclosure"
        DerbisOutputClass.UNKNOWN ->
            "Safe baseline: limiter and replay gain on"
    }

    return DerbisAudioOptimization(
        outputClass = outputClass,
        deviceLabel = deviceLabel,
        headline = "Optimized for ${outputClass.label()}",
        profile = profile,
        changes = changes.toList(),
        settings = next
    )
}
