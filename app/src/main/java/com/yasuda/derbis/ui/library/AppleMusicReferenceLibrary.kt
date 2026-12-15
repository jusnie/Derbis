package com.yasuda.derbis.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import com.yasuda.derbis.ui.AppleMusicReferenceHeader
import com.yasuda.derbis.ui.LocalAppleSkinAccount
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings

@Composable
internal fun AppleMusicLibraryHeader(
    title: String, entries: List<LibrarySectionEntry>, onCategory: (LibraryCategory) -> Unit,
    onSearch: () -> Unit, onFavorites: () -> Unit, onRecent: () -> Unit, onInsights: () -> Unit
) {
    val strings = LocalDerbisStrings.current
    val account = LocalAppleSkinAccount.current
    var menuExpanded by remember { mutableStateOf(false) }
    Box {
        AppleMusicReferenceHeader(title, onAccount = { menuExpanded = true })
        DropdownMenu(menuExpanded, { menuExpanded = false }) {
            DropdownMenuItem(text = { Text(strings.search) }, onClick = { menuExpanded = false; onSearch() })
            entries.forEach { entry ->
                DropdownMenuItem(text = { Text(entry.category.libraryLabel(strings)) },
                    onClick = { menuExpanded = false; onCategory(entry.category) })
            }
            DropdownMenuItem(text = { Text(strings.favorites) }, onClick = { menuExpanded = false; onFavorites() })
            DropdownMenuItem(text = { Text(strings.recent) }, onClick = { menuExpanded = false; onRecent() })
            DropdownMenuItem(text = { Text(strings.pulseTitle) }, onClick = { menuExpanded = false; onInsights() })
            DropdownMenuItem(text = { Text(strings.settings) }, onClick = { menuExpanded = false; account() })
        }
    }
}
