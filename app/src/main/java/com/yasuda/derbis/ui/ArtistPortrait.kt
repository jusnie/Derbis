package com.yasuda.derbis.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.yasuda.derbis.data.AppleArtistArtworkRepository
import com.yasuda.derbis.data.SpotifyArtistArtworkRepository
import com.yasuda.derbis.domain.ArtistProfile
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull

/** Catalog-verified portrait sources already used by Explore; never demo or album artwork.
 * Some YouTube artist headers decode successfully but are entirely black banners.
 * Spotify's resolver rejects flat images; Apple is the existing identity-checked fallback.
 */
@Composable
internal fun rememberNativeArtistPortrait(artist: ArtistProfile): String {
    val context = LocalContext.current
    val spotify = remember(context) { SpotifyArtistArtworkRepository.get(context) }
    val apple = remember(context) { AppleArtistArtworkRepository.get(context) }
    val providerArtwork = artist.thumbnailUrl.ifBlank { artist.bannerUrl }
    var artwork by remember(artist.name, artist.browseId, providerArtwork) {
        mutableStateOf(spotify.cachedArtistPortrait(artist.name).ifBlank { providerArtwork })
    }
    LaunchedEffect(artist.name, artist.browseId, providerArtwork) {
        val portrait = withTimeoutOrNull(20_000) { spotify.resolveArtistPortrait(artist.name) }.orEmpty()
            .ifBlank { withTimeoutOrNull(20_000) { apple.resolveArtistPortrait(artist.name) }.orEmpty() }
        currentCoroutineContext().ensureActive()
        artwork = portrait.ifBlank { providerArtwork }
        android.util.Log.d("ArtistPortrait", "Portrait resolution complete; alternate catalog source=${portrait.isNotBlank()}")
    }
    return artwork
}
