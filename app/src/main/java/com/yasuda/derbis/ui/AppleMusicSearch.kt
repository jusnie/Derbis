package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yasuda.derbis.R
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.AppleMusicDesign

/** Same search/voice/recognition callbacks; separate utility row leaves room for accessible input. */
@Composable
internal fun AppleMusicSearchHeader(
    query: String, placeholder: String, isSearching: Boolean, recognitionAvailable: Boolean,
    recognitionBusy: Boolean, lyricsActive: Boolean, onToggleLyrics: () -> Unit,
    onQuery: (String) -> Unit, onSearch: (String) -> Unit, onClear: () -> Unit,
    onBack: () -> Unit, onVoice: () -> Unit, onRecognize: () -> Unit
) {
    val strings = LocalDerbisStrings.current
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, strings.back, tint = AppleMusicSkinDesign.accent)
            }
            Row(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(AppleMusicSkinDesign.searchShape)
                    .background(AppleMusicSkinDesign.searchFill).padding(start = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, null, tint = AppleMusicDesign.secondaryLabel, modifier = Modifier.size(22.dp))
                BasicTextField(
                    value = query, onValueChange = onQuery, singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = AppleMusicDesign.label),
                    cursorBrush = SolidColor(AppleMusicSkinDesign.accent),
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 12.dp)
                        .semantics { contentDescription = strings.search },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                    decorationBox = { field ->
                        if (query.isEmpty()) Text(placeholder, color = AppleMusicDesign.secondaryLabel,
                            style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        field()
                    }
                )
                if (isSearching) {
                    CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp), color = AppleMusicSkinDesign.accent, strokeWidth = 2.dp)
                } else if (query.isNotEmpty()) {
                    IconButton(onClick = onClear, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, strings.clear, tint = AppleMusicDesign.secondaryLabel, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).clip(CircleShape)
                    .background(if (lyricsActive) AppleMusicDesign.fill else androidx.compose.ui.graphics.Color.Transparent)
                    .toggleable(lyricsActive, role = Role.Switch, onValueChange = { onToggleLyrics() })
                    .semantics { contentDescription = strings.lyrics }, contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_studio_lyrics), null,
                    tint = if (lyricsActive) AppleMusicSkinDesign.accent else AppleMusicDesign.secondaryLabel, modifier = Modifier.size(22.dp))
            }
            IconButton(onClick = onVoice, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Mic, strings.voice, tint = AppleMusicDesign.secondaryLabel)
            }
            if (recognitionAvailable) IconButton(onClick = onRecognize, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.GraphicEq, if (recognitionBusy) strings.listeningPrompt else strings.recognizeMusic,
                    tint = if (recognitionBusy) AppleMusicSkinDesign.accent else AppleMusicDesign.secondaryLabel)
            }
        }
    }
}
