package com.yasuda.derbis.ui

import com.yasuda.derbis.domain.ArtistProfile
import com.yasuda.derbis.domain.DerbisInterfaceSettings
import com.yasuda.derbis.domain.DerbisTab
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.feature.motion.MotionArtwork
import com.yasuda.derbis.viewmodel.DerbisUiState

/** The artist destination depends only on these inputs, not the entire app state.
 * Also keeps isolated rendering away from DerbisUiState's oversized default-arg
 * constructor bridge (237 properties plus long slots and default masks).
 */
internal data class ArtistRenderState(
    val artistProfile: ArtistProfile? = null,
    val artistLoading: Boolean = false,
    val artistError: String? = null,
    val artistRequestName: String = "",
    val artistMotionArtwork: MotionArtwork? = null,
    val animationsEnabled: Boolean = true,
    val motionArtworkEnabled: Boolean = false,
    val selectedTab: DerbisTab = DerbisTab.Home,
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val favorites: List<Track> = emptyList(),
    val followedArtistKeys: Set<String> = emptySet(),
    val interfaceSettings: DerbisInterfaceSettings = DerbisInterfaceSettings(),
    val sleepTimerMinutes: Int = 0
)

internal fun DerbisUiState.artistRenderState() = ArtistRenderState(
    artistProfile = artistProfile,
    artistLoading = artistLoading,
    artistError = artistError,
    artistRequestName = artistRequestName,
    artistMotionArtwork = artistMotionArtwork,
    animationsEnabled = animationsEnabled,
    motionArtworkEnabled = motionArtworkEnabled,
    selectedTab = selectedTab,
    currentTrack = currentTrack,
    isPlaying = isPlaying,
    favorites = favorites,
    followedArtistKeys = followedArtistKeys,
    interfaceSettings = interfaceSettings,
    sleepTimerMinutes = sleepTimerMinutes
)
