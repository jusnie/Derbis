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
        // Visual-audit APKs use release optimization (DEBUG=false); install diagnostics
        // only inside this explicitly opted-in debug host, not in production startup.
        if (timber.log.Timber.forest().isEmpty()) timber.log.Timber.plant(timber.log.Timber.DebugTree())
        File(getExternalFilesDir(null), "motion-audit").mkdirs()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val status = File(getExternalFilesDir(null), "player-audit-status.txt")
        status.writeText("loading")
        val skin = when (intent.getStringExtra("skin")) {
            "spotify" -> DerbisSkin.SpotifyStyle
            "apple" -> DerbisSkin.AppleMusicStyle
            "tidal" -> DerbisSkin.TidalStyle
            "youtube" -> DerbisSkin.YouTubeMusicStyle
            else -> DerbisSkin.LiquidGlass
        }
        if (intent.getStringExtra("fixture") == "youtube-player-reference") {
            androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
                .hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
        val root = ViewModelProvider(this)[DerbisViewModel::class.java]
        val player = PlayerViewModel(root)
        var state by mutableStateOf<DerbisUiState?>(null)
        lifecycleScope.launch {
            try {
                if (skin == DerbisSkin.SpotifyStyle || skin == DerbisSkin.YouTubeMusicStyle || skin == DerbisSkin.TidalStyle || (skin == DerbisSkin.AppleMusicStyle && intent.getBooleanExtra("localFixture", false))) {
                    renderSpotifyFixture(root, player, status, skin)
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
                DerbisThemeController.apply(presetId = "cosmic", skin = skin, systemDark = !(skin == DerbisSkin.AppleMusicStyle && intent.getBooleanExtra("lightTheme", false)))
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

    /** Original deterministic visual fixture, not catalog playback or third-party song lyrics. */
    private fun renderSpotifyFixture(root: DerbisViewModel, player: PlayerViewModel, status: File, skin: DerbisSkin) {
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
        val fullscreen = mode.startsWith("fullscreen")
        val lyricMode = mode.removePrefix("fullscreen-")
        val track = com.yasuda.derbis.domain.Track(
            id = if (mode == "palette") "tidal-palette-audit" else "classic-audit", title = if (lyricMode == "long") "After the Rain — A Very Long Title for Small Screens" else "After the Rain",
            artist = "Derbis Studio", album = "Midnight Windows", durationMs = 210_000,
            streamUrl = "", videoUrl = "", thumbnailUrl = cover.toURI().toString(), largeThumbnailUrl = cover.toURI().toString(),
            source = "Visual audit", moodTags = emptySet(), energy = 40, vocal = 50, replayScore = 0, cacheScore = 0,
            accentStart = if (mode == "palette") 0xFFFF00FF.toInt() else 0xFF506E74.toInt(), accentEnd = 0xFF172936.toInt()
        )
        val text = listOf("The city opens slowly", "A silver line across the street", "We watch the morning find us", "And hear the rain beneath our feet", "The windows catch the daylight", "The last cloud drifts away", "We carry all this quiet", "Into another day")
        val lines = if (lyricMode == "empty" || lyricMode == "loading") emptyList() else text.mapIndexed { i, line ->
            val rich = lyricMode == "rich" || lyricMode == "rich-rtl"
            val original = if (lyricMode == "rich-rtl") "نسمع المطر في الصباح" else line
            val tokens = original.split(" ")
            com.yasuda.derbis.domain.LyricLine(i * 10_000L, (i + 1) * 10_000L - 1L, original,
                translated = if (rich) "Original translation fixture" else "",
                words = if (rich) tokens.mapIndexed { j, word ->
                    com.yasuda.derbis.domain.LyricWord(i * 10_000L + j * 10_000L / tokens.size,
                        i * 10_000L + (j + 1) * 10_000L / tokens.size, word)
                } else emptyList())
        }
        val auditArtist = if (lyricMode == "artist" || mode == "coverage-artist" || mode == "apple-artist" || mode == "youtube-artist") {
            // Separate original portrait illustration: never reuse the album cover as an artist.
            val portrait = File(cacheDir, "classic-audit-artist.png")
            val image = android.graphics.Bitmap.createBitmap(720, 600, android.graphics.Bitmap.Config.ARGB_8888)
            val drawing = android.graphics.Canvas(image)
            val brush = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            drawing.drawColor(0xFF31474B.toInt())
            brush.color = 0xFF90B5B0.toInt()
            drawing.drawCircle(360f, 220f, 105f, brush)
            drawing.drawOval(145f, 340f, 575f, 790f, brush)
            portrait.outputStream().use { image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            image.recycle()
            com.yasuda.derbis.domain.ArtistProfile(
                browseId = "UC_derbis_audit_artist", name = "Derbis Studio", subscribers = "Original artist fixture", monthlyListeners = "",
                thumbnailUrl = portrait.toURI().toString(), bannerUrl = "", topSongs = emptyList(), albums = emptyList(), singles = emptyList(),
                accentStart = track.accentStart, accentEnd = track.accentEnd)
        } else null
        val motionAudit = mode.startsWith("canvas")
        val motionOn = motionAudit && mode != "canvas-disabled"
        if (motionAudit) root.setMotionArtworkEnabled(motionOn)
        val initial = root.state.value
        val motionFile = File(getExternalFilesDir(null), "motion-audit/" + when (mode) {
            "canvas-hls" -> "square.m3u8"
            "canvas-invalid" -> "missing.mp4"
            else -> "portrait.mp4"
        })
        val motion = if (motionAudit && mode != "canvas-missing") com.yasuda.derbis.feature.motion.MotionArtwork(
            identityKey = com.yasuda.derbis.feature.motion.MotionArtworkIdentityKey.create(track),
            provider = "generated-runtime-audit", url = motionFile.toURI().toString(),
            mimeType = if (mode == "canvas-hls") "application/x-mpegURL" else "video/mp4",
            width = 360, height = if (mode == "canvas-hls") 360 else 640,
            confidence = 100, expiresAtMs = Long.MAX_VALUE, lastVerifiedAtMs = System.currentTimeMillis(), configEpoch = 0L,
        ) else null
        val rendered = initial.copy(currentTrack = track, queue = listOf(track), isPlaying = false, isResolving = false,
            positionMs = 22_000, bufferedPositionMs = 90_000, durationMs = track.durationMs, isVideoMode = false,
            animationsEnabled = motionAudit, motionArtworkEnabled = motionOn, motionArtwork = motion, activeLyric = lines.getOrNull(2),
            artistProfile = auditArtist,
            lyrics = lines, lyricsTranslationEnabled = lyricMode.startsWith("rich"), lyricsLoading = lyricMode == "loading", lyricsSynced = lyricMode != "unsynced", lyricsProvider = if (lines.isEmpty()) "" else "Original visual-audit fixture",
            interfaceSettings = initial.interfaceSettings.copy(skin = skin,
                playerVisualMode = if (skin == DerbisSkin.TidalStyle) PlayerVisualMode.TidalMusic else PlayerVisualMode.Artwork,
                motionArtworkEnabled = motionOn, liteMode = mode == "canvas-lite"))
        DerbisThemeController.apply(presetId = "cosmic", skin = skin, systemDark = !(skin == DerbisSkin.AppleMusicStyle && intent.getBooleanExtra("lightTheme", false)))
        // Regression fixture exercises the still-independent Apple Music 13 deck outside the Apple app skin.
        if (mode == "apple-player-13") DerbisThemeController.apply(presetId = "cosmic", skin = DerbisSkin.LiquidGlass, systemDark = true)
        val surface = if (skin == DerbisSkin.YouTubeMusicStyle) "YouTube whole-skin production destinations" else if (skin == DerbisSkin.AppleMusicStyle && mode.startsWith("apple-")) "Apple whole-skin production destinations" else if (mode.startsWith("coverage")) "TIDAL coverage production shared theme and routed descendants" else if (mode.startsWith("recap")) "TidalListeningRecap production scrolling recap, receipt and story" else if (mode.startsWith("settings")) "SettingsOverlay production settings and AudioSettingsPanel" else if (skin == DerbisSkin.TidalStyle && mode in listOf("collection", "explore", "playlist")) "Tidal destinations production controllers" else if (skin == DerbisSkin.TidalStyle && mode in listOf("home", "dock-motion", "dock-static")) "TidalHome production components" else if (skin == DerbisSkin.TidalStyle) "TidalMusicPlayerScene" else if (skin == DerbisSkin.AppleMusicStyle) "AppleMusicPlayerScene / LyricsOverlay" else if (fullscreen) "SpotifyClassicFullscreenLyrics via LyricsOverlay (SimpMusic Classic adaptation)" else "SpotifyClassicPlayerScene"
        val auditScope = if (skin == DerbisSkin.AppleMusicStyle && mode.startsWith("apple-")) "Whole-skin production destinations with original local fixtures; navigation and selected callbacks are stateful probes, not provider/account/persistence/audio E2E." else if (mode.startsWith("coverage")) "Production shared chrome and descendants with original local fixtures; chrome filters/theme switches are stateful, media callbacks are probes, not playback or persistence E2E." else if (mode.startsWith("recap")) "Production recap/receipt/story with original local calendar-year fixtures and stateful navigation callbacks. Not the complete insights router or recorded-history persistence validation." else if (mode in listOf("collection", "explore", "playlist")) "Real production Library/Explore controllers and local navigation with original catalog inputs; settings/account/playlist-network/audio outcomes not validated." else if (mode in listOf("home", "dock-motion", "dock-static")) "Production Home/dock component fixture with stateful callback probes, not the complete app router." else "Direct-host native player visual capture; callbacks inert."
        File(getExternalFilesDir(null), "player-audit-source.txt").writeText("Production $surface. Original generated artwork/lyrics fixture. Fixed paused 22s. State=$mode. $auditScope NOT playback E2E or live-provider validation.")
        if (motionAudit) File(getExternalFilesDir(null), "player-audit-source.txt").appendText(
            "\nMotion fixture: generated local file, NOT a live provider match. mode=$mode fileExists=${motionFile.exists()} " +
            "enabled=$motionOn lite=${rendered.interfaceSettings.liteMode} " +
            "networkAllowed=${com.yasuda.derbis.feature.motion.MotionArtworkNetworkPolicy.canUseMotionArtwork(this)} " +
            "localAllowed=${com.yasuda.derbis.feature.motion.MotionArtworkNetworkPolicy.canAnimateLocally(this)}")
        if (mode.startsWith("settings")) {
            val copy = com.yasuda.derbis.ui.i18n.DerbisStrings.forCode("en")
            File(getExternalFilesDir(null), "settings-audit-labels.txt").writeText(org.json.JSONObject(mapOf(
                "ambient" to copy.ambientSettingsTitle, "clock" to copy.ambientShowClock,
                "quality" to copy.downloadQualityPreset, "dataSaver" to copy.downloadPresetDataSaver,
                "haptic" to copy.hapticFeedback, "close" to copy.close,
                "dns" to copy.networkDns, "proxy" to copy.networkProxy,
                "preset" to copy.preset, "doh" to copy.networkCustomDohUrl, "equalizer" to copy.audioSectionEqualizer,
                "more" to copy.more
            )).toString())
        }
        setContent {
            DerbisTheme(animationsEnabled = motionAudit || mode == "dock-motion") {
                val anchors = rememberPlayerMorphAnchors { 1f }
                if (skin == DerbisSkin.YouTubeMusicStyle && mode.startsWith("youtube-")) {
                    YouTubeWholeSkinAuditContent(root, rendered, mode.removePrefix("youtube-"))
                } else if (skin == DerbisSkin.AppleMusicStyle && mode.startsWith("apple-")) {
                    AppleWholeSkinAuditContent(root, rendered, mode.removePrefix("apple-"))
                } else if (skin == DerbisSkin.AppleMusicStyle && mode == "seek") {
                    val events = androidx.compose.runtime.remember {
                        File(getExternalFilesDir(null), "apple-seek-events.txt").apply { writeText("") }
                    }
                    AppleProgressAuditContent(events)
                } else if (mode == "portraits") {
                    TidalArtistAuditContent()
                } else if (mode == "seek") {
                    val events = androidx.compose.runtime.remember {
                        File(getExternalFilesDir(null), "tidal-seek-events.txt").apply { writeText("") }
                    }
                    TidalProgressAuditContent(events)
                } else if (mode.startsWith("coverage")) {
                    TidalSkinCoverageAuditContent(root, rendered, mode.removePrefix("coverage-"))
                } else if (mode.startsWith("recap")) {
                    com.yasuda.derbis.ui.insights.TidalRecapAuditContent(mode)
                } else if (mode.startsWith("settings")) {
                    SettingsAuditContent(rendered, mode.removePrefix("settings").removePrefix("-").takeIf { it.isNotBlank() })
                } else if (skin == DerbisSkin.TidalStyle && mode in listOf("collection", "explore", "playlist")) {
                    TidalDestinationsAuditContent(root, rendered, if (mode == "explore") com.yasuda.derbis.domain.DerbisTab.Explore else com.yasuda.derbis.domain.DerbisTab.Library, mediaDetail = mode == "playlist")
                } else if (skin == DerbisSkin.TidalStyle && mode in listOf("home", "dock-motion", "dock-static")) {
                    val dockMotion = mode == "dock-motion" && com.yasuda.derbis.ui.theme.rememberSystemAnimationsEnabled()
                    androidx.compose.runtime.CompositionLocalProvider(LocalAnimationsEnabled provides dockMotion) {
                        TidalHomeAuditContent(track, animationsEnabled = dockMotion)
                    }
                } else if (fullscreen) {
                    // Same production overlay the app opens via openLyrics(). Only the host and
                    // paused data are fixtures; no second implementation of the expanded UI.
                    LyricsOverlay(
                        state = rendered.copy(showLyrics = true),
                        onTranslation = {}, onLoadVersions = {}, onSelectVersion = {}, onAutomatic = {},
                        onAdjustTrackOffset = { _, _ -> }, onSetTrackOffset = { _, _ -> },
                        onAdjustLatencyOffset = { _, _, _ -> }, onClearLatencyOffset = {},
                        onSeekToMs = {}, onPrevious = {}, onTogglePlay = {}, onNext = {}, onClose = {}
                    )
                } else {
                    DerbisNowPlaying(viewModel = player, state = rendered, morphAnchors = anchors, morphActive = { false },
                        collapseActions = PlayerCollapseActions({}, {}, {}, {}))
                }
            }
        }
        status.writeText("ready")
    }

}
