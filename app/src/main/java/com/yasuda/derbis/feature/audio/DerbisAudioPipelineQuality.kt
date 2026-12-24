package com.yasuda.derbis.feature.audio

import com.yasuda.derbis.domain.AudioOffloadPreference
import com.yasuda.derbis.domain.DerbisAudioSettings
import com.yasuda.derbis.domain.ReplayGainMode

/**
 * How much of the source actually survives the chain to the listener's ears.
 *
 * Every stage in the pipeline is allowed to touch the samples, and each one that does costs a
 * measurable amount of signal purity. This models that honestly rather than showing a fixed
 * "100%" sticker: a flat, bit-exact chain on a lossless source scores 100, and each stage that
 * rewrites the signal subtracts what it actually takes.
 */
internal data class DerbisPipelineQuality(
    /** 0..100 — how much of the source reaches the output untouched. */
    val percent: Int,
    /** Stages currently costing quality, worst first. Empty when the chain is already clean. */
    val losses: List<String>,
    /** Losses the app cannot fix on its own (the source itself, or the output hardware). */
    val unfixable: List<String>,
    /** True when the chain is already at its ceiling and the fix would change nothing. */
    val alreadyMaximal: Boolean
)

/** The settings that put the chain on a bit-exact path, plus what that turned off. */
internal data class DerbisQualityFix(
    val settings: DerbisAudioSettings,
    /** Loudness normalisation is a separate switch from [DerbisAudioSettings]. */
    val audioNormalization: Boolean,
    /** Plain-language account of every stage the fix bypassed. */
    val changes: List<String>,
    val percentAfter: Int
)

/** What the pipeline is currently doing to the signal. */
internal data class DerbisPipelineQualityInput(
    val losslessSource: Boolean,
    val atmosSource: Boolean,
    val sampleRateHz: Int?,
    val outputSampleRateHz: Int?,
    val bluetoothOutput: Boolean,
    val wiredOrUsbOutput: Boolean,
    /** True when the AAudio / offload path skips the framework mixer entirely. */
    val aaudioDirectPath: Boolean,
    /** True when the music is coming out of the phone's own speaker. */
    val builtInSpeakerOutput: Boolean,
    val audioSettings: DerbisAudioSettings,
    val audioNormalization: Boolean
)

/**
 * Scores the chain. Fixed deductions, worst first, so the number moves for a reason the listener
 * can read underneath it.
 */
internal fun derbisPipelineQuality(input: DerbisPipelineQualityInput): DerbisPipelineQuality {
    val settings = input.audioSettings
    var percent = 100
    val losses = mutableListOf<String>()
    val unfixable = mutableListOf<String>()

    // What the source can offer at all — the app cannot improve this, so it is reported
    // separately instead of being folded into what the fix claims to repair.
    when {
        input.losslessSource -> Unit
        input.atmosSource -> {
            percent -= 12
            losses += "Dolby Atmos source is a lossy object mix"
        }
        else -> {
            percent -= 40
            unfixable += "The source stream itself is lossy — no setting can add those bits back"
        }
    }

    if (settings.equalizerEnabled || settings.parametricEqualizerEnabled) {
        percent -= 14
        losses += "Equalizer is reshaping the signal"
    }
    if (settings.virtualizer > 0 || settings.eightDAudioEnabled) {
        percent -= 14
        losses += "Spatial audio is re-mixing the stereo image"
    }
    if (settings.bassBoost > 0) {
        percent -= 6
        losses += "Bass boost is colouring the low end"
    }
    if (settings.enhancedAudioEnabled) {
        percent -= 8
        losses += "Enhanced audio is rewriting the samples"
    }
    if (input.audioNormalization) {
        percent -= 8
        losses += "Loudness normalisation is riding the level"
    }
    if (settings.dolbyAtmosEnabled && !input.atmosSource) {
        percent -= 6
        losses += "Dolby Atmos is mixing a stereo track into objects"
    }
    if (settings.replayGainEnabled || settings.replayGainMode != ReplayGainMode.OFF) {
        percent -= 3
        losses += "Replay gain is scaling every sample"
    }
    if (settings.limiterEnabled) {
        percent -= 2
        losses += "Limiter is reshaping the loudest peaks"
    }

    // The mixer resampling between the track's rate and the device's rate is a real quality loss,
    // and it is the one the app can actually remove by preferring the AAudio / offload path.
    val sourceRate = input.sampleRateHz
    val outputRate = input.outputSampleRateHz
    val resampled = sourceRate != null && outputRate != null && sourceRate > 0 && outputRate > 0 && sourceRate != outputRate
    if (resampled && !input.aaudioDirectPath) {
        percent -= 10
        losses += "The mixer is resampling $sourceRate Hz → $outputRate Hz"
    }

    if (input.bluetoothOutput) {
        percent -= 15
        unfixable += "Bluetooth re-encodes the stream in its own lossy codec — wired or USB avoids this"
    }
    if (input.builtInSpeakerOutput) {
        unfixable += "The built-in speaker is the limit on what you can hear — headphones or USB give a cleaner path"
    }

    percent = percent.coerceIn(0, 100)
    return DerbisPipelineQuality(
        percent = percent,
        losses = losses.toList(),
        unfixable = unfixable.toList(),
        alreadyMaximal = losses.isEmpty()
    )
}

/**
 * The settings that get the chain as close to bit-exact as the source and output allow.
 *
 * This is deliberately different from [optimizedAudioSettings]: that one tunes the chain for how a
 * given device *sounds*, this one removes every stage that alters the samples so the recording
 * arrives as mastered. The two are offered as separate buttons because they want opposite things
 * from stages like enhanced audio and replay gain.
 */
internal fun maxQualityAudioSettings(
    current: DerbisAudioSettings,
    audioNormalization: Boolean,
    input: DerbisPipelineQualityInput
): DerbisQualityFix {
    val changes = mutableListOf<String>()
    var next = current

    if (current.equalizerEnabled || current.parametricEqualizerEnabled) {
        next = next.copy(equalizerEnabled = false, parametricEqualizerEnabled = false)
        changes += "Equalizer bypassed — the signal is no longer re-shaped"
    }
    if (current.virtualizer > 0 || current.eightDAudioEnabled) {
        next = next.copy(virtualizer = 0, eightDAudioEnabled = false)
        changes += "Spatial audio bypassed — the stereo image is left as mastered"
    }
    if (current.bassBoost > 0) {
        next = next.copy(bassBoost = 0)
        changes += "Bass boost off — no low-end colouring"
    }
    if (current.preampDb != 0f) {
        next = next.copy(preampDb = 0f)
        changes += "Preamp back to 0 dB — no gain applied before the DAC"
    }
    if (current.enhancedAudioEnabled) {
        next = next.copy(enhancedAudioEnabled = false)
        changes += "Enhanced audio bypassed — samples pass through unmodified"
    }
    if (current.dolbyAtmosEnabled) {
        next = next.copy(dolbyAtmosEnabled = false)
        changes += "Dolby Atmos off — plays the lossless stereo master instead of the lossy object mix"
    }
    if (audioNormalization) {
        changes += "Loudness normalisation off — level is no longer ridden track to track"
    }
    if (current.replayGainEnabled || current.replayGainMode != ReplayGainMode.OFF) {
        next = next.copy(replayGainEnabled = false, replayGainMode = ReplayGainMode.OFF, replayGainPreampDb = 0f)
        changes += "Replay gain off — every sample keeps its mastered level"
    }
    if (current.limiterEnabled) {
        next = next.copy(limiterEnabled = false)
        changes += "Limiter off — peaks are not reshaped"
    }

    // Prefer the paths that skip the framework mixer, which is what removes the resampling loss.
    if (!next.aaudioOutputEnabled) {
        next = next.copy(aaudioOutputEnabled = true)
        changes += "AAudio preferred — skips the framework mixer's resampling"
    }
    if (next.audioOffloadPreference != AudioOffloadPreference.AUTOMATIC) {
        next = next.copy(audioOffloadPreference = AudioOffloadPreference.AUTOMATIC)
        changes += "Audio offload automatic — hands the untouched stream straight to the device"
    }
    if (input.bluetoothOutput && !input.wiredOrUsbOutput) {
        changes += "Note: on Bluetooth the codec still re-encodes — plug in wired or USB to reach a clean 100%"
    }

    if (changes.isEmpty()) changes += "Nothing to bypass — the chain was already bit-exact"

    val after = derbisPipelineQuality(
        input.copy(
            audioSettings = next,
            audioNormalization = false,
            // The direct-path flag is derived from the settings, so it has to be recomputed for
            // the hypothetical result; leaving it stale made the fix report 90% while the chain
            // it just described was actually clean.
            aaudioDirectPath = next.aaudioOutputEnabled &&
                next.audioOffloadPreference == AudioOffloadPreference.AUTOMATIC
        )
    )
    return DerbisQualityFix(
        settings = next,
        audioNormalization = false,
        changes = changes.toList(),
        percentAfter = after.percent
    )
}
