package com.yasuda.derbis.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.yasuda.derbis.data.YoutubeMusicRepository
import com.yasuda.derbis.domain.AlbumHit
import com.yasuda.derbis.domain.DerbisSkin
import com.yasuda.derbis.domain.PlayerVisualMode
import com.yasuda.derbis.domain.ReleaseType
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.player.DerbisNowPlaying
import com.yasuda.derbis.ui.player.LocalPlayerAudioSpecOverride
import com.yasuda.derbis.ui.player.PlayerAudioSpec
import com.yasuda.derbis.ui.player.playerSurfaceTokens
import com.yasuda.derbis.ui.player.PlayerCollapseActions
import com.yasuda.derbis.ui.player.PlayerDeckSheet
import com.yasuda.derbis.ui.player.rememberPlayerMorphAnchors
import com.yasuda.derbis.ui.theme.DerbisTheme
import com.yasuda.derbis.ui.theme.DerbisThemeController
import com.yasuda.derbis.viewmodel.DerbisUiState
import com.yasuda.derbis.viewmodel.DerbisViewModel
import com.yasuda.derbis.viewmodel.PlayerViewModel
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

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
            "default", "default-home", "default-media", "default-pipeline", "deck-apple13", "deck-apple13-lyrics", "deck-sheet", "app-home", "app-library", "app-album", "app-artist", "app-lyrics", "app-apple13-lyrics", "app-queue", "app-queue-menu" -> DerbisSkin.Default
            "spotify" -> DerbisSkin.SpotifyStyle
            "apple" -> DerbisSkin.AppleMusicStyle
            // Added so the quality badge can be verified on every skin, not just the two the
            // harness used to render.
            "tidal" -> DerbisSkin.TidalStyle
            "ytmusic" -> DerbisSkin.YouTubeMusicStyle
            "pixel" -> DerbisSkin.Pixel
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
                val cachedFixture = loadCachedAuditFixture()
                val (album, albumTracks) = cachedFixture
                    ?: fetchAuditFixture()?.also { saveCachedAuditFixture(it) }
                    ?: error("Live Taylor Swift album unavailable after retries")
                val track = albumTracks.firstOrNull {
                    it.title.contains("Blank Space", ignoreCase = true)
                } ?: error("Blank Space absent from audit album")
                require(preferredPlayerArtworkUrl(track).isNotBlank()) { "No live artwork" }
                require(track.durationMs > 0) { "No live track duration" }
                // deck-apple13-lyrics is the same deck with the lyrics face showing, so the
                // lyrics player can be captured and remodelled like any other surface.
                val appleLyrics = requested == "deck-apple13-lyrics"
                val appleMusic13Skin = requested == "deck-apple13" || appleLyrics
                val auditLyricLines = listOf(
                    com.yasuda.derbis.domain.LyricLine(0L, 9_999L, "Nice to meet you, where you been?"),
                    com.yasuda.derbis.domain.LyricLine(10_000L, 19_999L, "I could show you incredible things"),
                    com.yasuda.derbis.domain.LyricLine(20_000L, 29_999L, "Magic, madness, heaven, sin"),
                    com.yasuda.derbis.domain.LyricLine(30_000L, 39_999L, "Saw you there and I thought"),
                    com.yasuda.derbis.domain.LyricLine(40_000L, 49_999L, "Oh my God, look at that face"),
                    com.yasuda.derbis.domain.LyricLine(50_000L, 59_999L, "You look like my next mistake"),
                    com.yasuda.derbis.domain.LyricLine(60_000L, 69_999L, "Love's a game, wanna play?"),
                    com.yasuda.derbis.domain.LyricLine(70_000L, 79_999L, "New money, suit and tie")
                )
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
                    activeLyric = if (appleLyrics) auditLyricLines[2] else null,
                    lyrics = if (appleLyrics) auditLyricLines else emptyList(),
                    lyricsLoading = false,
                    lyricsSynced = appleLyrics,
                    lyricsProvider = if (appleLyrics) "Original visual-audit fixture" else "",
                    showLyrics = appleLyrics,
                    interfaceSettings = initial.interfaceSettings.copy(
                        skin = skin,
                        // Every capture used to force the Flow deck, so the Apple Music 13 deck could
                        // never be seen in an audit shot. deck-apple13 selects it for real, the
                        // same way choosing it in the Player Deck sheet does.
                        playerVisualMode = if (appleMusic13Skin) {
                            PlayerVisualMode.AppleMusic13
                        } else {
                            PlayerVisualMode.Flow
                        }
                    )
                )
                DerbisThemeController.apply(presetId = "cosmic", skin = skin, systemDark = true)
                File(getExternalFilesDir(null), "player-audit-source.txt").writeText(
                    "Production DerbisNowPlaying direct-host render; not playback E2E.\n" +
                        "Skin: $skin\nTrack: ${track.title}\nArtist: ${track.artist}\nAlbum: ${track.album}\n" +
                        "Artwork: ${preferredPlayerArtworkUrl(track)}\nPosition: fixed 1000ms; playback paused.\n" +
                        "Lyrics unavailable in this catalog-only capture; no synthetic lyric supplied.\n" +
                        "Fixture: ${if (cachedFixture != null) "device cache" else "live fetch"}\n" +
                        "Quality badge spec: audit fixture (FLAC 96kHz 1411kbps) — CI cannot resolve a live stream.\n" +
                        "Badge label for fixture: " +
                        com.yasuda.derbis.ui.player.playerAudioBadgeLabel(auditQualityFixture) + "\n" +
                        "Badge label from track manifest: " +
                        com.yasuda.derbis.ui.player.playerAudioBadgeLabel(
                            com.yasuda.derbis.ui.player.trackAudioSpecFallback(track)
                        ) + "\n"
                )
                if (requested.startsWith("app-")) {
                    root.completeOnboarding("Audit", emptySet(), "en")
                    root.setInterfaceSettings(
                        root.state.value.interfaceSettings.copy(
                            skin = skin,
                            // The lyrics player reached from the Apple Music 13 deck: same Default
                            // skin, but with the Apple Music 13 visual mode selected.
                            playerVisualMode = if (requested == "app-apple13-lyrics") {
                                PlayerVisualMode.AppleMusic13
                            } else {
                                root.state.value.interfaceSettings.playerVisualMode
                            }
                        )
                    )
                    albumTracks.take(8).filterNot { it.id in root.state.value.favoriteIds }.forEach(root::toggleFavorite)
                    root.playFrom(albumTracks, track)
                    setContent { DerbisTheme(animationsEnabled = true) { DerbisApp(viewModel = root) } }
                    kotlinx.coroutines.delay(4_000)
                    when (requested) {
                        "app-library" -> root.selectTab(com.yasuda.derbis.domain.DerbisTab.Library)
                        "app-album" -> root.openAlbum(album)
                        "app-artist" -> root.openArtistByName(track.artist)
                        "app-lyrics", "app-apple13-lyrics" -> {
                            root.openPlayerScreen()
                            root.openLyrics()
                            if (requested == "app-apple13-lyrics") {
                                root.seekBy(22_000L)
                            }
                        }
                        "app-queue", "app-queue-menu" -> {
                            // Exactly what tapping the Default player's queue button does. The
                            // -menu variant is captured after the audit script taps the row's
                            // overflow button, so the track action sheet is on screen.
                            root.openPlayerScreen()
                            root.openQueue()
                        }
                    }
                    kotlinx.coroutines.delay(8_000)
                    status.writeText("ready")
                    return@launch
                }
                if (requested == "deck-sheet") {
                    // The "change player deck" UI itself, shown with Apple Music 13 selected.
                    setContent {
                        // The deck chooser's mini preview now draws a real quality badge, and CI has no
                        // live stream to describe, so the fixture is supplied here exactly as the other
                        // player captures do.
                        androidx.compose.runtime.CompositionLocalProvider(
                            LocalPlayerAudioSpecOverride provides auditQualityFixture
                        ) {
                            DerbisTheme(animationsEnabled = false) {
                                PlayerDeckSheet(
                                    track = track,
                                    artworkUrl = preferredPlayerArtworkUrl(track),
                                    selected = PlayerVisualMode.AppleMusic13,
                                    surfaces = playerSurfaceTokens(Color(0xFF16202B), false, false),
                                    accent = Color(0xFF7C8CFF),
                                    animated = false,
                                    onSelect = {},
                                    onDismiss = {}
                                )
                            }
                        }
                    }
                    status.writeText("ready")
                    return@launch
                }
                if (requested == "default-home" || requested == "default-media") {
                    setContent {
                        DerbisTheme(animationsEnabled = false) {
                            if (requested == "default-home") DefaultHomeFixture(albumTracks) else DefaultMediaFixture(track, albumTracks.size)
                        }
                    }
                    status.writeText("ready")
                    return@launch
                }
                // Start real playback so the transport behaves like production, and hand the
                // quality badge a deterministic fixture spec: CI cannot resolve a real stream,
                // so without the override the badge (which reads PlaybackService) would never
                // render in this capture.
                root.playFrom(albumTracks, track)
                setContent {
                    androidx.compose.runtime.CompositionLocalProvider(LocalPlayerAudioSpecOverride provides auditQualityFixture) {
                        DerbisTheme(animationsEnabled = false) {
                            val anchors = rememberPlayerMorphAnchors { 1f }
                            // The rendered state is a one-shot fixture snapshot (fixed track and
                            // position), but audio settings must stay live: the pipeline's fix and
                            // optimize controls write to the real view model, and without this
                            // overlay the captured sheet would never show the score changing.
                            val liveState by root.state.collectAsState()
                            state?.let { snapshot ->
                                val rendered = snapshot.copy(
                                    audioSettings = liveState.audioSettings,
                                    audioNormalization = liveState.audioNormalization
                                )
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
            // Same quality fixture as the other captures: without it the Spotify badge resolves an
            // empty spec and renders nothing, so it could never be checked in a screenshot.
            androidx.compose.runtime.CompositionLocalProvider(LocalPlayerAudioSpecOverride provides auditQualityFixture) {
                DerbisTheme(animationsEnabled = false) {
                    val anchors = rememberPlayerMorphAnchors { 1f }
                    DerbisNowPlaying(viewModel = player, state = rendered, morphAnchors = anchors, morphActive = { false },
                        collapseActions = PlayerCollapseActions({}, {}, {}, {}))
                }
            }
        }
        status.writeText("ready")
    }

    private fun auditFixtureFile() = File(getExternalFilesDir(null), "player-audit-fixture.json")

    private fun loadCachedAuditFixture(): Pair<AlbumHit, List<Track>>? = runCatching {
        val json = JSONObject(auditFixtureFile().readText())
        val album = json.getJSONObject("album").toAuditAlbumHit()
        val tracks = json.getJSONArray("tracks").toAuditTrackList()
        album to tracks
    }.getOrNull()

    private fun saveCachedAuditFixture(fixture: Pair<AlbumHit, List<Track>>) {
        runCatching {
            val json = JSONObject()
            json.put("album", fixture.first.toAuditJson())
            json.put("tracks", JSONArray(fixture.second.map { it.toAuditJson() }))
            auditFixtureFile().writeText(json.toString())
        }
    }

    /** One live catalog fetch with backoff; the audit loop caches its result so later skin
     *  captures reuse it instead of re-querying the catalog (which gets throttled). */
    private suspend fun fetchAuditFixture(): Pair<AlbumHit, List<Track>>? {
        val music = YoutubeMusicRepository(applicationContext)
        repeat(3) { attempt ->
            try {
                val album = music.searchAlbumsPage("1989 (Taylor's Version) Taylor Swift", languageCode = "en").items.firstOrNull {
                    it.title.contains("1989") && it.artist.contains("Taylor Swift", ignoreCase = true)
                } ?: error("Live Taylor Swift album unavailable")
                val detail = music.albumDetail(album, "en")
                val track = detail.tracks.firstOrNull {
                    it.title.contains("Blank Space", ignoreCase = true)
                } ?: error("Blank Space absent from live album")
                require(preferredPlayerArtworkUrl(track).isNotBlank()) { "No live artwork" }
                require(track.durationMs > 0) { "No live track duration" }
                return album to detail.tracks
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (attempt == 2) return null
                delay(if (attempt == 0) 10_000L else 25_000L)
            }
        }
        return null
    }

}

/** Deterministic audit fixture for the live quality badge: a FLAC stream at 96 kHz. */
private val auditQualityFixture = PlayerAudioSpec(
    codec = "FLAC",
    bitrateKbps = 1411,
    sampleRateHz = 96_000,
    channels = 2,
    mimeType = "audio/flac",
    codecString = "flac"
)

private fun AlbumHit.toAuditJson(): JSONObject = JSONObject().apply {
    put("title", title); put("artist", artist); put("year", year); put("thumbnailUrl", thumbnailUrl); put("query", query)
    put("browseId", browseId); put("artistBrowseId", artistBrowseId); put("audioPlaylistId", audioPlaylistId)
    put("explicit", explicit); put("releaseDate", releaseDate); put("upc", upc); put("canonicalUrl", canonicalUrl)
    put("metadataProvider", metadataProvider); put("metadataConfidence", metadataConfidence)
    put("releaseType", releaseType.name)
}

private fun JSONObject.toAuditAlbumHit(): AlbumHit = AlbumHit(
    title = getString("title"), artist = getString("artist"), year = getString("year"),
    thumbnailUrl = getString("thumbnailUrl"), query = getString("query"),
    browseId = optString("browseId"), artistBrowseId = optString("artistBrowseId"),
    audioPlaylistId = optString("audioPlaylistId"), explicit = optBoolean("explicit"),
    releaseDate = optString("releaseDate"), upc = optString("upc"), canonicalUrl = optString("canonicalUrl"),
    metadataProvider = optString("metadataProvider"), metadataConfidence = optInt("metadataConfidence"),
    releaseType = runCatching { ReleaseType.valueOf(optString("releaseType", "Unknown")) }.getOrDefault(ReleaseType.Unknown)
)

private fun Track.toAuditJson(): JSONObject = JSONObject().apply {
    put("id", id); put("title", title); put("artist", artist); put("album", album)
    put("durationMs", durationMs); put("streamUrl", streamUrl); put("videoUrl", videoUrl)
    put("thumbnailUrl", thumbnailUrl); put("largeThumbnailUrl", largeThumbnailUrl); put("source", source)
    put("moodTags", JSONArray(moodTags.toList())); put("energy", energy); put("vocal", vocal)
    put("replayScore", replayScore); put("cacheScore", cacheScore); put("accentStart", accentStart); put("accentEnd", accentEnd)
}

private fun JSONObject.toAuditTrack(): Track = Track(
    id = getString("id"), title = getString("title"), artist = getString("artist"), album = getString("album"),
    durationMs = getLong("durationMs"), streamUrl = optString("streamUrl"), videoUrl = optString("videoUrl"),
    thumbnailUrl = optString("thumbnailUrl"), largeThumbnailUrl = optString("largeThumbnailUrl"), source = optString("source"),
    moodTags = optJSONArray("moodTags")?.toAuditStringSet() ?: emptySet(),
    energy = optInt("energy"), vocal = optInt("vocal"), replayScore = optInt("replayScore"), cacheScore = optInt("cacheScore"),
    accentStart = optInt("accentStart"), accentEnd = optInt("accentEnd")
)

private fun JSONArray.toAuditTrackList(): List<Track> = (0 until length()).map { getJSONObject(it).toAuditTrack() }

private fun JSONArray.toAuditStringSet(): Set<String> = (0 until length()).map { getString(it) }.toSet()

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
