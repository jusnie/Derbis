package com.yasuda.derbis.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import timber.log.Timber

internal val DiscordBrandColor = Color(0xFF5865F2)
internal val SpotifyBrandColor = Color(0xFF1DB954)
internal val SpotifyBrandBlack = Color(0xFF121212)

private fun parseBrandPath(name: String, rawPath: String): List<PathNode> = runCatching {
    PathParser().parsePathString(rawPath).toNodes()
}.getOrElse { error ->
    Timber.w(error, "Brand logo path parse failed for %s", name)
    emptyList()
}

/**
 * CC0 path data from simple-icons (viewBox 0 0 24 24), matching preview/integration-logos.html.
 */
internal val DiscordBrandVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "DiscordBrand",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = parseBrandPath(
            "DiscordBrand",
            "M 20.317 4.3698 a 19.7913 19.7913 0 0 0 -4.8851 -1.5152 a 0.0741 0.0741 0 0 0 -0.0785 0.0371 c -0.211 0.3753 -0.4447 0.8648 -0.6083 1.2495 c -1.8447 -0.2762 -3.68 -0.2762 -5.4868 0 c -0.1636 -0.3933 -0.4058 -0.8742 -0.6177 -1.2495 a 0.077 0.077 0 0 0 -0.0785 -0.037 a 19.7363 19.7363 0 0 0 -4.8852 1.515 a 0.0699 0.0699 0 0 0 -0.0321 0.0277 C 0.5334 9.0458 -0.319 13.5799 0.0992 18.0578 a 0.0824 0.0824 0 0 0 0.0312 0.0561 c 2.0528 1.5076 4.0413 2.4228 5.9929 3.0294 a 0.0777 0.0777 0 0 0 0.0842 -0.0276 c 0.4616 -0.6304 0.8731 -1.2952 1.226 -1.9942 a 0.076 0.076 0 0 0 -0.0416 -0.1057 c -0.6528 -0.2476 -1.2743 -0.5495 -1.8722 -0.8923 a 0.077 0.077 0 0 1 -0.0076 -0.1277 c 0.1258 -0.0943 0.2517 -0.1923 0.3718 -0.2914 a 0.0743 0.0743 0 0 1 0.0776 -0.0105 c 3.9278 1.7933 8.18 1.7933 12.0614 0 a 0.0739 0.0739 0 0 1 0.0785 0.0095 c 0.1202 0.099 0.246 0.1981 0.3728 0.2924 a 0.077 0.077 0 0 1 -0.0066 0.1276 a 12.2986 12.2986 0 0 1 -1.873 0.8914 a 0.0766 0.0766 0 0 0 -0.0407 0.1067 c 0.3604 0.698 0.7719 1.3628 1.225 1.9932 a 0.076 0.076 0 0 0 0.0842 0.0286 c 1.961 -0.6067 3.9495 -1.5219 6.0023 -3.0294 a 0.077 0.077 0 0 0 0.0313 -0.0552 c 0.5004 -5.177 -0.8382 -9.6739 -3.5485 -13.6604 a 0.061 0.061 0 0 0 -0.0312 -0.0286 z M 8.02 15.3312 c -1.1825 0 -2.1569 -1.0857 -2.1569 -2.419 c 0 -1.3332 0.9555 -2.4189 2.157 -2.4189 c 1.2108 0 2.1757 1.0952 2.1568 2.419 c 0 1.3332 -0.9555 2.4189 -2.1569 2.4189 z m 7.9748 0 c -1.1825 0 -2.1569 -1.0857 -2.1569 -2.419 c 0 -1.3332 0.9554 -2.4189 2.1569 -2.4189 c 1.2108 0 2.1757 1.0952 2.1568 2.419 c 0 1.3332 -0.946 2.4189 -2.1568 2.4189 Z"
        ),
        pathFillType = androidx.compose.ui.graphics.PathFillType.EvenOdd,
        fill = SolidColor(Color.White)
    ).build()
}

/**
 * CC0 path data from simple-icons (viewBox 0 0 24 24), matching preview/integration-logos.html.
 */
internal val SpotifyBrandVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "SpotifyBrand",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = parseBrandPath(
            "SpotifyBrand",
            "M12 0C5.4 0 0 5.4 0 12s5.4 12 12 12 12-5.4 12-12S18.66 0 12 0zm5.521 17.34c-.24.359-.66.48-1.021.24-2.82-1.74-6.36-2.101-10.561-1.141-.418.122-.779-.179-.899-.539-.12-.421.18-.78.54-.9 4.56-1.021 8.52-.6 11.64 1.32.42.18.479.659.301 1.02zm1.44-3.3c-.301.42-.841.6-1.262.3-3.239-1.98-8.159-2.58-11.939-1.38-.479.12-1.02-.12-1.14-.6-.12-.48.12-1.021.6-1.141C9.6 9.9 15 10.561 18.72 12.84c.361.181.54.78.241 1.2zm.12-3.36C15.24 8.4 8.82 8.16 5.16 9.301c-.6.179-1.2-.181-1.38-.721-.18-.601.18-1.2.72-1.381 4.26-1.26 11.28-1.02 15.721 1.621.539.3.719 1.02.419 1.56-.299.421-1.02.599-1.559.3z"
        ),
        fill = SolidColor(Color.White)
    ).build()
}
