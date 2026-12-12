package com.yasuda.derbis.ui.settings

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Original rounded Settings glyphs; editable SVG path sources: design/settings-icons. */
internal object SettingsIcons {
    val Playback: ImageVector = settingsIcon("Settings.Playback", paths = arrayOf(
        "M3 10v4 M7.5 6.5v11 M12 3.5v17 M16.5 6.5v11 M21 10v4",
    ))
    val Appearance: ImageVector = settingsIcon("Settings.Appearance", paths = arrayOf(
        "M12 3a9 9 0 1 0 0 18h1a2.5 2.5 0 0 0 1.8-4.2 1.1 1.1 0 0 1 .8-1.8H18a3 3 0 0 0 3-3 9 9 0 0 0-9-9Z",
        "M7.2 10.3h.01 M10.3 6.9h.01 M15 7.1h.01 M17.9 10.7h.01",
    ))
    val Downloads: ImageVector = settingsIcon("Settings.Downloads", paths = arrayOf(
        "M12 3.5v11 M7.5 10 12 14.5 16.5 10",
        "M4 14.5v4A2 2 0 0 0 6 20.5h12a2 2 0 0 0 2-2v-4",
    ))
    val Connections: ImageVector = settingsIcon("Settings.Connections", paths = arrayOf(
        "M9.5 8H7a4 4 0 0 0 0 8h2.5 M14.5 8H17a4 4 0 0 1 0 8h-2.5 M8.5 12h7",
    ))
    val Backup: ImageVector = settingsIcon("Settings.Backup", paths = arrayOf(
        "M12 2.7 20 5.8v4.7c0 5-3.4 8.5-8 10.8-4.6-2.3-8-5.8-8-10.8V5.8Z",
        "M15.6 11a3.6 3.6 0 1 1-7.2 0 3.6 3.6 0 0 1 7.2 0Z M12 8.9v2.2l1.5 1",
    ))
    val AppSupport: ImageVector = settingsIcon("Settings.AppSupport", paths = arrayOf(
        "M7 3.5h10A3.5 3.5 0 0 1 20.5 7v8A3.5 3.5 0 0 1 17 18.5h-5.5L6 21v-2.6A3.5 3.5 0 0 1 3.5 15V7A3.5 3.5 0 0 1 7 3.5Z",
        "M12 10.7v4 M12 7.4h.01",
    ))
    val Search: ImageVector = settingsIcon("Settings.Search", paths = arrayOf(
        "M16.5 10a6.5 6.5 0 1 1-13 0 6.5 6.5 0 0 1 13 0Z M15 15l5.5 5.5",
    ))
    val Close: ImageVector = settingsIcon("Settings.Close", paths = arrayOf(
        "M6.5 6.5l11 11 M17.5 6.5l-11 11",
    ))
    val Chevron: ImageVector = settingsIcon("Settings.Chevron", autoMirror = true, paths = arrayOf(
        "M9 6.5l5.5 5.5L9 17.5",
    ))
}

private fun settingsIcon(name: String, autoMirror: Boolean = false, paths: Array<String>): ImageVector =
    ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f, autoMirror = autoMirror).apply {
        paths.forEach { data ->
            addPath(pathData = PathParser().parsePathString(data).toNodes(),
                fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        }
    }.build()
