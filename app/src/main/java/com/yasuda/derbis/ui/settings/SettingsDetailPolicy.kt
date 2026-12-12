package com.yasuda.derbis.ui.settings

/** Stable presentation keys only. No preference keys or feature flags change. */
internal val SettingsDetailSectionKeys = listOf(
    "lyrics_sources", "notch", "ambient", "excluded", "automation", "appearance_more",
    "smart_downloads", "download_more", "diagnostics", "backup_more", "device_integration",
)

internal fun settingsInitiallyExpandedSections(fromSearch: Boolean): List<String> =
    if (fromSearch) SettingsDetailSectionKeys else emptyList()
