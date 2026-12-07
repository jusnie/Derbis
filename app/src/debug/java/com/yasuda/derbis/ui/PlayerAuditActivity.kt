package com.yasuda.derbis.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.yasuda.derbis.data.YoutubeMusicRepository
import com.yasuda.derbis.domain.DerbisSkin
import com.yasuda.derbis.domain.PlayerVisualMode
import com.yasuda.derbis.ui.player.DerbisNowPlaying
import com.yasuda.derbis.ui.player.PlayerCollapseActions
import com.yasuda.derbis.ui.player.rememberPlayerMorphAnchors
import com.yasuda.derbis.ui.theme.DerbisTheme
import com.yasuda.derbis.ui.theme.DerbisThemeController
import com.yasuda.derbis.viewmodel.DerbisUiState
import com.yasuda.derbis.viewmodel.DerbisViewModel
import com.yasuda.derbis.viewmodel.PlayerViewModel
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class PlayerAuditActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!intent.getBooleanExtra("visualAudit", false)) {
            finish()
            return
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val status = File(getExternalFilesDir(null), "player-audit-status.txt")
        status.writeText("loading")
        val skin = if (intent.getStringExtra("skin") == "apple") DerbisSkin.AppleMusicStyle else DerbisSkin.LiquidGlass
        val root = ViewModelProvider(this)[DerbisViewModel::class.java]
        val player = PlayerViewModel(root)
        var state by mutableStateOf<DerbisUiState?>(null)
        lifecycleScope.launch {
            try {
                val music = YoutubeMusicRepository(applicationContext)
                val album = music.searchAlbumsPage("1989 (Taylor's Version) Taylor Swift", languageCode = "en").items.firstOrNull {
                    it.title.contains("1989") && it.artist.contains("Taylor Swift", ignoreCase = true)
                } ?: error("Live Taylor Swift album unavailable")
                val detail = music.albumDetail(album, "en")
                val track = detail.tracks.firstOrNull {
                    it.title.contains("Blank Space", ignoreCase = true)
                } ?: error("Blank Space absent from live album")
                require(preferredPlayerArtworkUrl(track).isNotBlank()) { "No live artwork" }
                require(track.durationMs > 0) { "No live track duration" }
                val initial = root.state.value
                state = initial.copy(
                    currentTrack = track,
                    queue = listOf(track),
                    isPlaying = false,
                    isResolving = false,
                    positionMs = 1_000L,
                    durationMs = track.durationMs,
                    isVideoMode = false,
                    animationsEnabled = false,
                    motionArtworkEnabled = false,
                    activeLyric = null,
                    lyrics = emptyList(),
                    lyricsLoading = false,
                    interfaceSettings = initial.interfaceSettings.copy(skin = skin, playerVisualMode = PlayerVisualMode.Flow)
                )
                DerbisThemeController.apply(presetId = "cosmic", skin = skin, systemDark = true)
                File(getExternalFilesDir(null), "player-audit-source.txt").writeText(
                    "Production DerbisNowPlaying direct-host render; not playback E2E.\n" +
                        "Skin: $skin\nTrack: ${track.title}\nArtist: ${track.artist}\nAlbum: ${track.album}\n" +
                        "Artwork: ${preferredPlayerArtworkUrl(track)}\nPosition: fixed 1000ms; playback paused.\n" +
                        "Lyrics unavailable in this catalog-only capture; no synthetic lyric supplied.\n"
                )
                setContent {
                    DerbisTheme(animationsEnabled = false) {
                        val anchors = rememberPlayerMorphAnchors { 1f }
                        state?.let { rendered ->
                            DerbisNowPlaying(
                                viewModel = player,
                                state = rendered,
                                morphAnchors = anchors,
                                morphActive = { false },
                                collapseActions = PlayerCollapseActions({}, {}, {}, {})
                            )
                        }
                    }
                }
                status.writeText("ready")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                status.writeText("error: ${error.javaClass.simpleName}: ${error.message}")
            }
        }
    }
}
