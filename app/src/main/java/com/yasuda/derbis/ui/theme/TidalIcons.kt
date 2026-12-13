package com.yasuda.derbis.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.yasuda.derbis.R

/** Reference-led mobile glyph family. Only dedicated TIDAL surfaces use these assets. */
internal object TidalIcons {
    val Shuffle: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_shuffle)
    val Previous: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_previous)
    val Play: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_play)
    val Pause: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_pause)
    val Next: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_next)
    val Repeat: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_repeat)
    val RepeatOne: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_repeat_one)
    val Back: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_back)
    val Down: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_down)
    val Search: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_search)
    val Close: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_close)
    val More: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_more)
    val MoreVertical: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_more_vertical)
    val Queue: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_queue)
    val Lyrics: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_lyrics)
    val Output: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_output)
    val Add: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_add)
    val Check: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_check)
    val Share: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_share)
    val Download: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_download)
    val Reorder: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_reorder)
    val Person: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_person)
    val ShareAndroid: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_tidal_share_android)
}
