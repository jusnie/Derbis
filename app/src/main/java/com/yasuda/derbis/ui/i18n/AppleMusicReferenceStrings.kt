package com.yasuda.derbis.ui.i18n

internal class AppleMusicReferenceCopy(strings: DerbisStrings) {
    private val english = strings.code.substringBefore('-') == "en"
    val categoryNames = if (english) listOf("Pop", "Rock", "Jazz", "Hip Hop", "Country", "Blues", "Electronic", "Classical", "Reggae", "Folk") else emptyList()
    val browse = if (english) "Browse" else strings.explore
    val radio = if (english) "Radio" else DerbisLiveRadioCatalog.forCode(strings.code).title
    val topSongs = if (english) "Top Songs" else strings.popularTracks
    val topPicks = if (english) "Top Picks For You" else strings.selectedForYou
    val recentlyPlayed = if (english) "Recently Played" else strings.recent
    val recentlyAdded = if (english) "Recently Added" else strings.savedTracks
    val categories = if (english) "Browse Categories" else strings.genres
    val recommend = if (english) "We Recommend" else strings.youMightAlsoLike
}
