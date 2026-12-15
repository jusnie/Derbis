package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.yasuda.derbis.feature.radio.LiveRadioUiState
import com.yasuda.derbis.feature.radio.RadioStation
import com.yasuda.derbis.ui.i18n.AppleMusicReferenceCopy
import com.yasuda.derbis.ui.i18n.DerbisLiveRadioStrings
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.AppleMusicDesign

/** Reference station cards backed by the existing radio catalog, never placeholder schedules. */
@Composable
internal fun AppleMusicReferenceRadio(
    state: LiveRadioUiState, copy: DerbisLiveRadioStrings,
    onPlay: (RadioStation) -> Unit, onFavorite: (RadioStation) -> Unit,
    onDirectory: () -> Unit, onRetry: () -> Unit, onMore: () -> Unit,
    artworkModel: (RadioStation) -> Any? = { it.safeFaviconUrl }
) {
    val strings = LocalDerbisStrings.current
    val account = LocalAppleSkinAccount.current
    var menu by remember { mutableStateOf(false) }
    val stations = (state.favorites + state.stations).distinctBy { it.uuid }
    LazyColumn(Modifier.fillMaxSize().background(AppleMusicDesign.background).derbisSafeTopPadding(),
        contentPadding = PaddingValues(bottom = 200.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Box {
                AppleMusicReferenceHeader(AppleMusicReferenceCopy(strings).radio, onAccount = { menu = true })
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(text = { Text(strings.settings) }, onClick = { menu = false; account() })
                    DropdownMenuItem(text = { Text(strings.search) }, onClick = { menu = false; onDirectory() })
                    DropdownMenuItem(text = { Text(strings.genres) }, onClick = { menu = false; onDirectory() })
                }
            }
        }
        items(stations, key = { it.uuid }) { station ->
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(station.name, color = AppleMusicDesign.label, fontFamily = AppleMusicSkinDesign.font,
                            fontWeight = FontWeight.Bold, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(station.tags.take(3).joinToString(" · ").ifBlank { station.country },
                            color = AppleMusicDesign.secondaryLabel, fontFamily = AppleMusicSkinDesign.font,
                            fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onFavorite(station) }) {
                        Icon(if (station.uuid.lowercase() in state.favoriteIds) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            strings.favorites, tint = AppleMusicSkinDesign.actionAccent)
                    }
                }
                Column(Modifier.padding(10.dp).fillMaxWidth().clip(RoundedCornerShape(15.dp))) {
                    Box(Modifier.fillMaxWidth().aspectRatio(380f / 280f).background(AppleMusicDesign.placeholder)) {
                        AsyncImage(artworkModel(station), null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                    Row(Modifier.fillMaxWidth().heightIn(min = 100.dp).background(Brush.linearGradient(
                        listOf(Color(0xFF535353), Color(0xFF414141)))).padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(copy.live, color = Color.LightGray, fontFamily = AppleMusicSkinDesign.font, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(station.name, color = Color.White, fontFamily = AppleMusicSkinDesign.font, fontSize = 18.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(station.country, color = Color.LightGray, fontFamily = AppleMusicSkinDesign.font, fontSize = 18.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onPlay(station) }) {
                            Icon(Icons.Rounded.PlayCircle, strings.play, tint = Color.White, modifier = Modifier.size(35.dp))
                        }
                    }
                }
            }
        }
        if (state.loading && stations.isEmpty()) item {
            Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppleMusicSkinDesign.actionAccent)
            }
        } else if (stations.isEmpty()) item { AppleMusicNotice(copy.noStations, strings.exploreSamplesRetry, onRetry) }
        if (state.error != null && stations.isNotEmpty()) item { AppleMusicNotice(copy.internetRequired, strings.exploreSamplesRetry, onRetry) }
        if (state.canLoadMore && !state.loading) item {
            TextButton(onClick = onMore, enabled = !state.loadingMore, modifier = Modifier.fillMaxWidth()) { Text(copy.loadMore) }
        }
    }
}
