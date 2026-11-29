package com.yasuda.derbis.ui.i18n

/*
 * Strings for the Liquid Glass player surface (Now Playing mock parity).
 * English is the base; Indonesian is translated; every other locale falls back to
 * English through localizedBundleOrEnglish. Other locales are intentionally not
 * machine-translated here — add them in a full locale pass.
 */
internal val glassPlayerKeys = setOf(
    "glassPlayingFromAlbum",
    "glassPlaybackSpeed",
    "glassAnimatedArtwork",
    "glassUpdateTrackInfo",
    "glassUpdateTrackInfoUnavailable",
    "glassTranslateLyrics",
    "glassSingAlong"
)

private fun glassPlayer(
    playingFromAlbum: String,
    playbackSpeed: String,
    animatedArtwork: String,
    updateTrackInfo: String,
    updateTrackInfoUnavailable: String,
    translateLyrics: String,
    singAlong: String
): Map<String, String> = mapOf(
    "glassPlayingFromAlbum" to playingFromAlbum,
    "glassPlaybackSpeed" to playbackSpeed,
    "glassAnimatedArtwork" to animatedArtwork,
    "glassUpdateTrackInfo" to updateTrackInfo,
    "glassUpdateTrackInfoUnavailable" to updateTrackInfoUnavailable,
    "glassTranslateLyrics" to translateLyrics,
    "glassSingAlong" to singAlong
)

private val glassPlayerBundles = mapOf(
    "en" to glassPlayer(
        "PLAYING FROM ALBUM",
        "Playback speed",
        "Animated artwork",
        "Update track info",
        "Update track info is not available in this build",
        "Translate lyrics",
        "Sing along"
    ),
    "id" to glassPlayer(
        "MEMUTAR DARI ALBUM",
        "Kecepatan pemutaran",
        "Artwork animasi",
        "Perbarui info lagu",
        "Perbarui info lagu tidak tersedia di build ini",
        "Terjemahkan lirik",
        "Ikut bernyanyi"
    )
)

internal fun glassPlayerLocalizationEntries(code: String): Map<String, String> =
    localizedBundleOrEnglish(glassPlayerBundles, code)
