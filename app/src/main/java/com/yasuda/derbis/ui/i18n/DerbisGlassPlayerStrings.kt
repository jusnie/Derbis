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
    "glassTranslateLyrics",
    "glassSingAlong",
    "glassSingAlongNote"
)

private fun glassPlayer(
    playingFromAlbum: String,
    playbackSpeed: String,
    animatedArtwork: String,
    translateLyrics: String,
    singAlong: String,
    singAlongNote: String
): Map<String, String> = mapOf(
    "glassPlayingFromAlbum" to playingFromAlbum,
    "glassPlaybackSpeed" to playbackSpeed,
    "glassAnimatedArtwork" to animatedArtwork,
    "glassTranslateLyrics" to translateLyrics,
    "glassSingAlong" to singAlong,
    "glassSingAlongNote" to singAlongNote
)

private val glassPlayerBundles = mapOf(
    "en" to glassPlayer(
        "PLAYING FROM ALBUM",
        "Playback speed",
        "Animated artwork",
        "Translate lyrics",
        "Sing along",
        "Vocal suppression works on stereo mixes with a centered vocal. Mono tracks and reverb-heavy vocals may not drop."
    ),
    "id" to glassPlayer(
        "MEMUTAR DARI ALBUM",
        "Kecepatan pemutaran",
        "Artwork animasi",
        "Terjemahkan lirik",
        "Ikut bernyanyi",
        "Penekanan vokal bekerja pada mix stereo dengan vokal di tengah. Lagu mono dan vokal ber-reverb tebal mungkin tidak berkurang."
    )
)

internal fun glassPlayerLocalizationEntries(code: String): Map<String, String> =
    localizedBundleOrEnglish(glassPlayerBundles, code)
