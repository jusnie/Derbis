package com.yasuda.derbis.ui

import androidx.compose.runtime.*
import com.yasuda.derbis.viewmodel.DerbisUiState

@Composable
internal fun SettingsAudioAuditContent(initial: DerbisUiState, onClose: () -> Unit) {
    var state by remember { mutableStateOf(initial) }
    AudioSettingsPanel(
        selected = state.audioQuality,
        currentTrack = null,
        audioSettings = state.audioSettings,
        onSelect = { state = state.copy(audioQuality = it) },
        highQualityAudioMode = state.highQualityAudioMode,
        onHighQualityAudioMode = { state = state.copy(highQualityAudioMode = it) },
        onEqualizerEnabled = { state = state.copy(audioSettings = state.audioSettings.copy(equalizerEnabled = it)) },
        onPreset = {  },
        onBandLevel = { _, _ ->  },
        onBassBoost = {  },
        onVirtualizer = {  },
        onDerbis360Enabled = {  },
        onDerbis360Experience = {  },
        onPreamp = {  },
        onLimiter = {  },
        onCrossfade = {  },
        onDjSoft = {  },
        onReplayGain = {  },
        onTempo = {  },
        onPitch = {  },
        onGapless = {  },
        onPreloadNextTrack = {  },
        aaudioOutputAvailable = false,
        onAaudioOutput = {  },
        onPlaybackBuffer = {  },
        onResetEqualizer = {  },
        onApplyAutoEq = {  },
        onSaveAutoEqPreset = { _, _ -> false },
        parametricActions = ParametricProfileActions({}, {}, {}, { false }, { _, _ -> null }, { _, _ -> false }, {}, {}),
        onApplyParametricAutoEq = {  },
        onSaveParametricProfile = { _, _ -> false },
        autoEqCatalog = com.yasuda.derbis.viewmodel.AutoEqCatalogUiState(),
        onOpenAutoEqCatalog = {  },
        onAutoEqCatalogQuery = {  },
        onSelectAutoEqCatalogEntry = {  },
        onDismissAutoEqCatalogProfile = {  },
        onCloseAutoEqCatalog = {  },
        onReplayGainMode = {  },
        onReplayGainPreamp = {  },
        onReplayGainPreventClipping = {  },
        onClose = onClose,
    )
}
