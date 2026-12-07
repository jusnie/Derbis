package com.yasuda.derbis.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.yasuda.derbis.data.ArtistRepository
import com.yasuda.derbis.data.YoutubeMusicRepository
import com.yasuda.derbis.domain.AlbumHit
import com.yasuda.derbis.ui.theme.DerbisTheme
import com.yasuda.derbis.viewmodel.DerbisUiState
import java.io.File
import kotlinx.coroutines.CancellationException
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
        enableEdgeToEdge()
        catalogReady = false
        tracksReady = false
        failure = null
        publishStatus()
        val music = YoutubeMusicRepository(applicationContext)
        val artists = ArtistRepository(music, applicationContext)
        var state by mutableStateOf(DerbisUiState(
            artistLoading = true, showArtist = true, artistRequestName = "Kanye West",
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
                val profile = requireNotNull(artists.profileFor("Kanye West")) { "No live artist profile returned" }
                require(profile.albums.isNotEmpty()) { "Live catalog contains no albums" }
                state = state.copy(artistLoading = false, artistProfile = profile)
                catalogReady = true
                publishStatus()
                File(getExternalFilesDir(null), "artist-audit-source.txt").writeText(
                    "Live ArtistRepository profile\nArtist: ${profile.name}\nBrowse ID: ${profile.browseId}\n" +
                        "Albums: ${profile.albums.size}\nPortrait: ${profile.thumbnailUrl}\nBanner: ${profile.bannerUrl}\n"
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
