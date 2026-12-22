package com.yasuda.derbis.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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
        val requested = intent.getStringExtra("skin").orEmpty()
        val skin = when (requested) {
            "default", "default-home", "default-media", "app-home", "app-library", "app-album", "app-artist", "app-lyrics" -> DerbisSkin.Default
            "spotify" -> DerbisSkin.SpotifyStyle
            "apple" -> DerbisSkin.AppleMusicStyle
            else -> DerbisSkin.LiquidGlass
        }
        val root = ViewModelProvider(this)[DerbisViewModel::class.java]
        val player = PlayerViewModel(root)
        var state by mutableStateOf<DerbisUiState?>(null)
        lifecycleScope.launch {
            try {
                if (skin == DerbisSkin.SpotifyStyle) {
                    renderSpotifyFixture(root, player, status)
                    return@launch
                }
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
                if (requested.startsWith("app-")) {
                    root.completeOnboarding("Audit", emptySet(), "en")
                    root.setInterfaceSettings(root.state.value.interfaceSettings.copy(skin = skin))
                    detail.tracks.take(8).filterNot { it.id in root.state.value.favoriteIds }.forEach(root::toggleFavorite)
                    root.playFrom(detail.tracks, track)
                    setContent { DerbisTheme(animationsEnabled = true) { DerbisApp(viewModel = root) } }
                    kotlinx.coroutines.delay(4_000)
                    when (requested) {
                        "app-library" -> root.selectTab(com.yasuda.derbis.domain.DerbisTab.Library)
                        "app-album" -> root.openAlbum(album)
                        "app-artist" -> root.openArtistByName(track.artist)
                        "app-lyrics" -> {
                            root.openPlayerScreen()
                            root.openLyrics()
                        }
                    }
                    kotlinx.coroutines.delay(8_000)
                    status.writeText("ready")
                    return@launch
                }
                if (requested == "default-home" || requested == "default-media") {
                    setContent {
                        DerbisTheme(animationsEnabled = false) {
                            if (requested == "default-home") DefaultHomeFixture(detail.tracks) else DefaultMediaFixture(track, detail.tracks.size)
                        }
                    }
                    status.writeText("ready")
                    return@launch
                }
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

    /** Original deterministic visual fixture, not catalog playback or third-party song lyrics. */
    private fun renderSpotifyFixture(root: DerbisViewModel, player: PlayerViewModel, status: File) {
        val cover = File(cacheDir, "classic-audit-art.png")
        val bitmap = android.graphics.Bitmap.createBitmap(720, 720, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.shader = android.graphics.LinearGradient(0f, 0f, 720f, 720f,
            intArrayOf(0xFF506E74.toInt(), 0xFF172936.toInt()), null, android.graphics.Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, 720f, 720f, paint)
        paint.shader = null
        paint.color = 0xFFE7BE86.toInt()
        canvas.drawCircle(370f, 315f, 180f, paint)
        paint.color = 0xFF273F4B.toInt()
        canvas.drawRect(0f, 380f, 720f, 720f, paint)
        paint.color = 0xFFFCF0DE.toInt()
        paint.textSize = 54f
        paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        canvas.drawText("AFTER THE RAIN", 48f, 620f, paint)
        cover.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        val mode = intent.getStringExtra("fixture") ?: "synced"
        val track = com.yasuda.derbis.domain.Track(
            id = "classic-audit", title = if (mode == "long") "After the Rain — A Very Long Title for Small Screens" else "After the Rain",
            artist = "Derbis Studio", album = "Midnight Windows", durationMs = 210_000,
            streamUrl = "", videoUrl = "", thumbnailUrl = cover.toURI().toString(), largeThumbnailUrl = cover.toURI().toString(),
            source = "Visual audit", moodTags = emptySet(), energy = 40, vocal = 50, replayScore = 0, cacheScore = 0,
            accentStart = 0xFF506E74.toInt(), accentEnd = 0xFF172936.toInt()
        )
        val text = listOf("The city opens slowly", "A silver line across the street", "We watch the morning find us", "And hear the rain beneath our feet", "The windows catch the daylight", "The last cloud drifts away", "We carry all this quiet", "Into another day")
        val lines = if (mode == "empty" || mode == "loading") emptyList() else text.mapIndexed { i, line ->
            com.yasuda.derbis.domain.LyricLine(i * 10_000L, (i + 1) * 10_000L - 1L, line)
        }
        val initial = root.state.value
        val rendered = initial.copy(currentTrack = track, queue = listOf(track), isPlaying = false, isResolving = false,
            positionMs = 22_000, bufferedPositionMs = 90_000, durationMs = track.durationMs, isVideoMode = false,
            animationsEnabled = false, motionArtworkEnabled = false, activeLyric = lines.getOrNull(2),
            lyrics = lines, lyricsLoading = mode == "loading", lyricsSynced = mode != "unsynced", lyricsProvider = if (lines.isEmpty()) "" else "Original visual-audit fixture",
            interfaceSettings = initial.interfaceSettings.copy(skin = DerbisSkin.SpotifyStyle, playerVisualMode = PlayerVisualMode.Artwork))
        DerbisThemeController.apply(presetId = "cosmic", skin = DerbisSkin.SpotifyStyle, systemDark = true)
        File(getExternalFilesDir(null), "player-audit-source.txt").writeText("Production SpotifyClassicPlayerScene. Original generated artwork/lyrics fixture. Fixed paused 22s. State=$mode. Native visual capture, NOT playback E2E or live-provider validation.")
        setContent {
            DerbisTheme(animationsEnabled = false) {
                val anchors = rememberPlayerMorphAnchors { 1f }
                DerbisNowPlaying(viewModel = player, state = rendered, morphAnchors = anchors, morphActive = { false },
                    collapseActions = PlayerCollapseActions({}, {}, {}, {}))
            }
        }
        status.writeText("ready")
    }

}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@androidx.compose.runtime.Composable
private fun DefaultHomeFixture(tracks: List<com.yasuda.derbis.domain.Track>) {
    DefaultSkinHomeContent(
        data = AppleMusicHomeData(
            selectedChartId = "", currentId = tracks.firstOrNull()?.id, soundtrack = null,
            personalTracks = tracks, showPersonal = true, quickPicks = null, albums = emptyList(), showAlbums = true,
            collections = emptyList(), artists = emptyList(), showArtists = true, forgottenFavorites = emptyList()
        ),
        history = DefaultSkinHomeHistory(
            recent = tracks, mostPlayed = tracks.sortedByDescending { it.title.contains("Blank Space", ignoreCase = true) },
            favorites = tracks, followed = emptyList(), newReleases = tracks
        ),
        actions = AppleMusicHomeActions({}, { _, _ -> }, {}, {}, {}, {}, {}, {}, {}, {}),
        homeListState = androidx.compose.foundation.lazy.rememberLazyListState(),
        homeBottomInset = 0.dp,
        homeRefreshing = false,
        homePullState = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState(),
        onPullRefresh = {}
    )
}

@androidx.compose.runtime.Composable
private fun DefaultMediaFixture(track: com.yasuda.derbis.domain.Track, count: Int) {
    val colors = com.yasuda.derbis.ui.media.immersiveMediaColors(Color(track.accentStart), Color(track.accentEnd), lightTheme = false)
    val artwork = preferredPlayerArtworkUrl(track)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        com.yasuda.derbis.ui.artwork.ArtworkBackdropWash(artwork, colors.fieldTop, colors.base, Modifier.fillMaxSize())
        com.yasuda.derbis.ui.media.ImmersiveMediaHero(
            title = track.title, subtitle = track.artist, metadata = "2023 · $count", overline = "Album", colors = colors,
            wide = false, viewportWidth = maxWidth, viewportHeight = maxHeight, topBarHeight = 88.dp, onSubtitleClick = {},
            actions = {
                com.yasuda.derbis.ui.media.ImmersiveMediaActionRow(
                    primary = com.yasuda.derbis.ui.media.ImmersiveMediaPrimaryAction(true, "Play", "Play", onClick = {}),
                    shuffleLabel = "Shuffle", downloadLabel = "Download", colors = colors,
                    shuffleEnabled = true, downloadEnabled = true, onShuffle = {}, onDownload = {},
                    queueActions = com.yasuda.derbis.ui.media.MediaQueueActions({}, {}, {})
                )
            },
            artwork = { coil3.compose.AsyncImage(artwork, null, Modifier.fillMaxSize()) }
        )
    }
}
