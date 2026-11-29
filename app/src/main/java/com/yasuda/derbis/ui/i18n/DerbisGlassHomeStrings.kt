package com.yasuda.derbis.ui.i18n

/*
 * Strings for the Liquid Glass home surface (music-home mock parity).
 * English is the base; Indonesian is translated; every other locale falls back to
 * English through localizedBundleOrEnglish. Other locales are intentionally not
 * machine-translated here — add them in a full locale pass.
 */
internal val glassHomeKeys = setOf(
    "glassHomeEmpty",
    "glassHomePodcastsEmpty",
    "glassJamListeningCount",
    "glassJamHostingNote",
    "glassJamJoinedNote",
    "glassJamOpenJam",
    "glassJamCopyCode",
    "glassHomeSkinManagedTitle",
    "glassHomeSkinManagedNote"
)

private fun glassHome(
    empty: String,
    podcastsEmpty: String,
    listeningCount: String,
    hostingNote: String,
    joinedNote: String,
    openJam: String,
    copyCode: String,
    skinManagedTitle: String,
    skinManagedNote: String
): Map<String, String> = mapOf(
    "glassHomeEmpty" to empty,
    "glassHomePodcastsEmpty" to podcastsEmpty,
    "glassJamListeningCount" to listeningCount,
    "glassJamHostingNote" to hostingNote,
    "glassJamJoinedNote" to joinedNote,
    "glassJamOpenJam" to openJam,
    "glassJamCopyCode" to copyCode,
    "glassHomeSkinManagedTitle" to skinManagedTitle,
    "glassHomeSkinManagedNote" to skinManagedNote
)

private val glassHomeBundles = mapOf(
    "en" to glassHome(
        "Nothing here yet.\nPlay a few tracks and your home will fill in.",
        "There's nothing from podcasts on your home yet.\nShows you follow will land here.",
        "{count} listening",
        "You're hosting. Friends join with this code.",
        "You're in this jam.",
        "Open jam",
        "Copy code",
        "Liquid Glass home",
        "Liquid Glass lays out its own home. These section toggles apply in other skins. Release radar still applies."
    ),
    "id" to glassHome(
        "Belum ada apa pun di sini.\nPutar beberapa lagu dan beranda kamu akan terisi.",
        "Belum ada yang dari podcast di beranda kamu.\nAcara yang kamu ikuti akan muncul di sini.",
        "{count} mendengarkan",
        "Kamu menjadi host. Teman-teman bergabung dengan kode ini.",
        "Kamu ada di jam ini.",
        "Buka jam",
        "Salin kode",
        "Beranda Liquid Glass",
        "Liquid Glass mengatur tata letak beranda sendiri. Toggle bagian ini berlaku di skin lain. Radar rilis tetap berlaku."
    )
)

internal fun glassHomeLocalizationEntries(code: String): Map<String, String> =
    localizedBundleOrEnglish(glassHomeBundles, code)
