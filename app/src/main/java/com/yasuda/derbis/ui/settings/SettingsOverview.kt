package com.yasuda.derbis.ui.settings

/** Presentation-only parents. Existing category/search IDs and preference keys stay stable. */
internal enum class SettingsOverview(val route: String, val categoryIds: List<String>) {
    Playback("overview_playback", listOf("player", "audio", "lyrics")),
    Appearance("overview_appearance", listOf("skins", "design", "home")),
    Downloads("overview_downloads", listOf("downloads")),
    Connections("overview_connections", listOf("youtube_music", "integrations", "jam")),
    Backup("overview_backup", listOf("backup")),
    App("overview_app", listOf("system", "network", "app"));

    // Don't insert an extra navigation step for sections with just one destination.
    val destination: String get() = categoryIds.singleOrNull() ?: route

    companion object {
        fun forRoute(route: String?): SettingsOverview? = entries.firstOrNull { it.route == route }
    }
}
