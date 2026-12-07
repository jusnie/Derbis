package com.yasuda.derbis.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.yasuda.derbis.data.ArtistRepository
import com.yasuda.derbis.data.YoutubeMusicRepository
import com.yasuda.derbis.domain.AlbumHit
import com.yasuda.derbis.domain.ArtistProfile
import com.yasuda.derbis.ui.theme.DerbisTheme
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Debug-only visual audit host. Renders the production composable with live repositories.
 * Playback/library callbacks are deliberately inert; this is a rendering audit, not E2E playback.
 */
class ArtistAuditActivity : ComponentActivity() {
    companion object {
        @Volatile var catalogReady = false
        @Volatile var tracksReady = false
        @Volatile var failure: String? = null
    }

    private fun publishStatus() {
        val status = failure?.let { "error: $it" }
            ?: if (catalogReady && tracksReady) "ready" else "loading"
        File(filesDir, "artist-audit-status.txt").writeText(status)
    }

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
        catalogReady = false
        tracksReady = false
        failure = null
        publishStatus()
        val music = YoutubeMusicRepository(applicationContext)
        val artists = ArtistRepository(music, applicationContext)
        var state by mutableStateOf(ArtistRenderState(
            artistLoading = true, artistRequestName = "Kanye West",
            animationsEnabled = false, motionArtworkEnabled = false
        ))
        setContent {
            DerbisTheme(animationsEnabled = false) {
                LiquidGlassArtistOverlay(
                    state = state,
                    onPlayFrom = { _, _ -> }, onPlayAll = {}, onTogglePlayback = {},
                    onToggleFavorites = {}, onToggleFollow = {}, onOpenArtist = {},
                    onAddTracksToQueue = {}, onOpenPlayer = {}, onStartRadio = {},
                    onSetSleepTimer = {}, onShareProfile = {}, onDownloadAlbum = {},
                    onLoadReleaseTracks = { release, name ->
                        tracksReady = false
                        publishStatus()
                        val tracks = music.albumDetail(AlbumHit(
                            title = release.title, artist = name, year = release.year,
                            thumbnailUrl = release.thumbnailUrl, query = "${release.title} $name album",
                            browseId = release.browseId
                        ), "en").tracks
                        tracksReady = tracks.isNotEmpty()
                        if (tracks.isEmpty()) failure = "Live release tracks unavailable: ${release.title}"
                        publishStatus()
                        tracks
                    },
                    onClose = { finish() }
                )
            }
        }
        lifecycleScope.launch {
            try {
                // This ID was observed in a successful live ArtistRepository audit,
                // not guessed. Direct browsing avoids intermittent artist-search misses.
                var loaded: ArtistProfile? = null
                for (attempt in 0 until 3) {
                    loaded = artists.profile("UCRY5dYsbIN5TylSbd7gVnZg", "Kanye West")
                    if (!loaded?.albums.isNullOrEmpty()) break
                    delay(2_000)
                }
                val fullProfile = requireNotNull(loaded) { "No live artist profile returned" }
                require(fullProfile.albums.isNotEmpty()) { "Live catalog contains no albums after retries" }
                // Compare the same three releases as the supplied reference, but only
                // when all three are present in the real catalog. Production is unfiltered.
                val referenceAlbums = listOf("Graduation", "Late Registration", "Yeezus").mapNotNull { title ->
                    fullProfile.albums.firstOrNull { it.title.equals(title, ignoreCase = true) }
                }
                val profile = if (referenceAlbums.size == 3) fullProfile.copy(albums = referenceAlbums, compilations = emptyList()) else fullProfile
                state = state.copy(artistLoading = false, artistProfile = profile)
                catalogReady = true
                publishStatus()
                File(getExternalFilesDir(null), "artist-audit-source.txt").writeText(
                    "Live ArtistRepository profile\nArtist: ${profile.name}\nBrowse ID: ${profile.browseId}\n" +
                        "Full catalog albums: ${fullProfile.albums.size}\nAudit albums: ${profile.albums.joinToString { it.title }}\nPortrait: ${profile.thumbnailUrl}\nBanner: ${profile.bannerUrl}\n"
                )
                val bio = artists.biographyFor(profile.name, profile.browseId)
                state = state.copy(artistProfile = profile.copy(biography = bio))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                failure = error.toString()
                state = state.copy(artistLoading = false, artistError = failure)
                publishStatus()
            }
        }
    }
}
