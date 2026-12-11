/*
 * Artist area adapted from SimpMusic NowPlayingContentSpotify.kt, revision
 * 5f4321aa05db535af1f6359f87eeceeb0fb82b3d (GPLv3), SimpMusic contributors.
 * Derbis owns artist identity resolution and navigation. See THIRD_PARTY_NOTICES.md.
 */
package com.yasuda.derbis.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.ArtistHit
import com.yasuda.derbis.domain.ArtistProfile
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.domain.artistCredits
import com.yasuda.derbis.domain.artistIdentityMatches
import com.yasuda.derbis.ui.artwork.SeamlessArtworkImage
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.viewmodel.PlayerViewModel

/** Never reuse a previously opened artist's photo for a different playing artist. */
internal fun spotifyClassicArtistProfile(track: Track, profile: ArtistProfile?): ArtistHit? {
    val credit = artistCredits(track.artist, track.artistBrowseIds).firstOrNull() ?: return null
    profile ?: return null
    val matches = if (credit.browseId.isNotBlank()) credit.browseId == profile.browseId
        else artistIdentityMatches(credit.name, profile.name)
    if (!matches) return null
    return ArtistHit(credit.name, profile.subscribers, profile.thumbnailUrl,
        profile.accentStart, profile.accentEnd, profile.browseId)
}

@Composable
internal fun SpotifyClassicArtistCard(track: Track, state: com.yasuda.derbis.viewmodel.DerbisUiState, vm: PlayerViewModel, onArtist: (Int) -> Unit) {
    val credit = remember(track.artist, track.artistBrowseIds) { artistCredits(track.artist, track.artistBrowseIds).firstOrNull() } ?: return
    val profile = remember(track.artist, track.artistBrowseIds, state.artistProfile) { spotifyClassicArtistProfile(track, state.artistProfile) }
    var resolved by remember(track.id, track.artist, track.artistBrowseIds) { mutableStateOf<ArtistHit?>(null) }
    LaunchedEffect(track.id, track.artist, track.artistBrowseIds, profile) {
        resolved = null
        if (profile == null) resolved = vm.playerPrimaryArtistHit(track)
    }
    val artist = profile ?: resolved ?: ArtistHit(credit.name, "", "", track.accentStart, track.accentEnd, credit.browseId)
    val s = LocalDerbisStrings.current
    val scrimHeight = with(LocalDensity.current) { 100.dp.toPx() }
    ElevatedCard(
        onClick = { if (artist.browseId.isNotBlank()) vm.openArtist(artist) else onArtist(0) },
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color(0xFF212121)),
    ) {
        Box(Modifier.fillMaxWidth().height(250.dp)) {
            // Artist image only: never substitute the album cover or invented audience counts.
            key(credit.browseId, credit.name) {
                // Do not crossfade a previous artist's retained photo into a new credit.
                SeamlessArtworkImage(artist.thumbnailUrl, Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().background(Color(0xFF303030)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Person, null, tint = Color.White.copy(alpha = 0.35f), modifier = Modifier.size(88.dp))
                    }
                }
            }
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent), endY = scrimHeight)))
            Text(s.artists, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopStart).padding(15.dp))
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 12.dp)) {
            Text(artist.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            if (artist.subscribers.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(artist.subscribers, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
            }
        }
    }
}
