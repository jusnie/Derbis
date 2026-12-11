/*
 * Classic-only presentation adapted from SimpMusic LyricsView.kt (LyricsLineItem,
 * RichSyncLyricsLineItem, AnimatedWord) and LyricText.kt, GPLv3, revision
 * 5f4321aa05db535af1f6359f87eeceeb0fb82b3d. See THIRD_PARTY_NOTICES.md.
 * Derbis supplies its existing offset-corrected playback clock, timing and actions.
 * Apple Music glow, blur, scale and character-rise branches are deliberately absent.
 */
package com.yasuda.derbis.ui.player

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.data.KanjiFurigana
import com.yasuda.derbis.domain.LyricLine
import com.yasuda.derbis.ui.lyrics.FuriganaRubyLine
import java.text.Bidi

private val DimOriginal = Color.LightGray.copy(alpha = 0.35f)
private val DimPendingWord = Color.LightGray.copy(alpha = 0.6f)

/** Shared by the card and expanded sheet, just as upstream Lyrics does at both call sites. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SpotifyClassicLyricsLine(
    line: LyricLine,
    focus: SpotifyClassicLineFocus,
    synced: Boolean,
    position: () -> Long,
    animationsEnabled: Boolean,
    showTranslation: Boolean,
    showRomanization: Boolean = false,
    showFurigana: Boolean = false,
    modifier: Modifier = Modifier,
) {
    // Explicit styles avoid inheriting Material 3's default lineHeight/letterSpacing.
    // Upstream typo().headlineLarge/Medium set only font, weight and size.
    val family = MaterialTheme.typography.bodyLarge.fontFamily
    val originalStyle = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold)
    val subtitleStyle = TextStyle(fontFamily = family, fontSize = 13.sp, fontWeight = FontWeight.Normal)
    val ruby = showFurigana && KanjiFurigana.containsKanji(line.text)
    val rich = synced && line.words.isNotEmpty() && !ruby
    val currentPosition by rememberUpdatedState(position)
    val direction = classicLyricDirection(line.text)

    @Composable fun Subtitles() {
        if (showRomanization && line.romanized.isNotBlank()) ClassicLyricText(
            line.romanized, line.text, subtitleStyle,
            if (focus.current) Color.White.copy(alpha = 0.7f) else Color.LightGray.copy(alpha = 0.3f))
        if (showTranslation && line.translated.isNotBlank()) ClassicLyricText(
            line.translated, line.text, subtitleStyle,
            if (focus.current) Color.Yellow else Color(0xFF97971A).copy(alpha = 0.3f))
    }

    CompositionLocalProvider(LocalTextStyle provides TextStyle.Default) {
    if (rich) {
        Column(modifier) {
            Spacer(Modifier.height(12.dp))
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.Center) {
                    line.words.forEachIndexed { index, word ->
                        // Upstream ends a word at the next start, then the line end, with an
                        // estimated last duration for open-ended lines. Never invent a 150ms floor.
                        val end = spotifyClassicWordEnd(line, index)
                        val progress by remember(line, index, focus.current) {
                            derivedStateOf { if (focus.current) spotifyClassicWordProgress(currentPosition(), word.startMs, end) else 0f }
                        }
                        ClassicLyricsWord(word.text, originalStyle.copy(fontSize = 23.sp), focus.current, progress)
                    }
                }
            }
            Subtitles()
            Spacer(Modifier.height(12.dp))
        }
    } else Crossfade(focus.large, animationSpec = if (animationsEnabled) tween(300) else snap(), label = "classic-line-size") { large ->
        Column(modifier) {
            Spacer(Modifier.height(12.dp))
            val style = originalStyle.copy(fontSize = if (large) 23.sp else 20.sp)
            val color = if (focus.current) Color.White else DimOriginal
            if (ruby) {
                // Explicit opt-in accessibility extension; the original Classic text path above
                // has no imposed leading. Preserve Derbis's existing Japanese ruby capability.
                FuriganaRubyLine(lineText = line.text, baseColor = color, rubyColor = color,
                    fontSize = style.fontSize, lineHeight = style.fontSize * 1.35f, fontWeight = FontWeight.Bold)
            } else ClassicLyricText(line.text, line.text, style, color)
            Subtitles()
            Spacer(Modifier.height(12.dp))
        }
    }
    }
}

@Composable
private fun classicLyricDirection(text: String): LayoutDirection = remember(text) {
    if (Bidi(text, Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT).baseIsLeftToRight()) LayoutDirection.Ltr else LayoutDirection.Rtl
}

@Composable
private fun ClassicLyricText(text: String, alignmentText: String, style: TextStyle, color: Color) {
    val edge = classicLyricDirection(alignmentText)
    val reading = classicLyricDirection(text)
    CompositionLocalProvider(LocalLayoutDirection provides reading) {
        Text(text, modifier = Modifier.fillMaxWidth(), style = style.copy(textDirection = TextDirection.ContentOrLtr),
            textAlign = if (edge == LayoutDirection.Rtl) TextAlign.Right else TextAlign.Left, color = color)
    }
}

/** Classic has a per-character colour wipe, not Derbis karaoke's overlay/gradient renderer. */
@Composable
private fun ClassicLyricsWord(word: String, style: TextStyle, current: Boolean, progress: Float) {
    val direction = classicLyricDirection(word)
    val wordStyle = style.copy(textDirection = if (direction == LayoutDirection.Rtl) TextDirection.Rtl else TextDirection.Ltr)
    if (!current) {
        Text(word, style = wordStyle, color = DimOriginal)
        return
    }
    // Keep shaped scripts/combining sequences intact. Classic's Latin path uses character
    // colour interpolation; RTL uses clipped whole-word white ink over the pending colour.
    val shaped = direction == LayoutDirection.Rtl || word.any { it.code > 0x024F || Character.getType(it) == Character.NON_SPACING_MARK.toInt() }
    Box(Modifier.clearAndSetSemantics { text = AnnotatedString(word) }) {
        if (shaped) {
            Text(word, style = wordStyle, color = DimPendingWord)
            Text(word, style = wordStyle, color = Color.White, modifier = Modifier.drawWithContent {
                if (progress >= 1f) drawContent()
                else if (progress > 0f) clipRect(
                    left = if (direction == LayoutDirection.Rtl) size.width * (1f - progress) else 0f,
                    right = if (direction == LayoutDirection.Rtl) size.width else size.width * progress,
                ) { this@drawWithContent.drawContent() }
            })
        } else CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row {
                word.forEachIndexed { index, ch ->
                    val fraction = spotifyClassicCharacterProgress(progress, index, word.length)
                    Text(ch.toString(), style = wordStyle, color = lerp(DimPendingWord, Color.White, fraction))
                }
            }
        }
    }
}
