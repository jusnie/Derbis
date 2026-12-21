package com.yasuda.derbis.ui.library

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasuda.derbis.domain.Playlist
import com.yasuda.derbis.feature.collab.CollabActivityEvent
import com.yasuda.derbis.feature.collab.CollabActivityType
import com.yasuda.derbis.feature.collab.CollabAvatarIcon
import com.yasuda.derbis.feature.collab.CollabAvatarPalette
import com.yasuda.derbis.feature.collab.CollabMember
import com.yasuda.derbis.feature.collab.CollaborativePlaylistRoom
import com.yasuda.derbis.feature.collab.CollaborativePlaylistStore
import com.yasuda.derbis.feature.collab.MAX_COLLAB_PLAYLIST_MEMBERS
import com.yasuda.derbis.ui.theme.DerbisIsAppleMusic
import com.yasuda.derbis.ui.theme.DerbisIsLiquidGlass
import com.yasuda.derbis.ui.theme.DerbisIsPixel
import com.yasuda.derbis.ui.theme.DerbisIsSpotify
import com.yasuda.derbis.ui.theme.DerbisIsTidal
import com.yasuda.derbis.ui.theme.DerbisIsYouTubeMusic
import com.yasuda.derbis.ui.theme.LocalAnimationsEnabled
import com.yasuda.derbis.ui.theme.PixelPalette
import com.yasuda.derbis.ui.theme.obsidianCardSurface
import kotlinx.coroutines.delay

internal data class CollabSkinTokens(
    val cardBg: Color,
    val sheetBg: Color,
    val border: Color,
    val accent: Color,
    val liveDot: Color,
    val title: Color,
    val muted: Color,
    val cardShape: Shape,
    val pillShape: Shape,
    val avatarShape: Shape,
    val useObsidianSurface: Boolean = false
)

@Composable
internal fun rememberCollabSkinTokens(): CollabSkinTokens {
    val scheme = MaterialTheme.colorScheme
    return when {
        DerbisIsPixel -> CollabSkinTokens(
            cardBg = PixelPalette.panel,
            sheetBg = PixelPalette.background,
            border = PixelPalette.outline,
            accent = PixelPalette.accent,
            liveDot = Color(0xFF14B8A6),
            title = PixelPalette.text,
            muted = PixelPalette.muted,
            cardShape = RectangleShape,
            pillShape = RectangleShape,
            avatarShape = RectangleShape
        )
        DerbisIsLiquidGlass -> CollabSkinTokens(
            cardBg = Color(0xFF0A0C14).copy(alpha = 0.78f),
            sheetBg = Color(0xFF07080E),
            border = Color.White.copy(alpha = 0.14f),
            accent = Color.White,
            liveDot = Color(0xFF34D399),
            title = Color.White,
            muted = Color.White.copy(alpha = 0.64f),
            cardShape = RoundedCornerShape(18.dp),
            pillShape = CircleShape,
            avatarShape = CircleShape,
            useObsidianSurface = true
        )
        DerbisIsSpotify -> CollabSkinTokens(
            cardBg = Color(0xFF181818),
            sheetBg = Color(0xFF121212),
            border = Color.White.copy(alpha = 0.10f),
            accent = Color(0xFF1DB954),
            liveDot = Color(0xFF1DB954),
            title = Color.White,
            muted = Color(0xFFB3B3B3),
            cardShape = RoundedCornerShape(10.dp),
            pillShape = CircleShape,
            avatarShape = CircleShape
        )
        DerbisIsAppleMusic -> CollabSkinTokens(
            cardBg = Color.White.copy(alpha = 0.08f),
            sheetBg = Color(0xFF1C1C1E),
            border = Color.White.copy(alpha = 0.14f),
            accent = Color(0xFFFA243C),
            liveDot = Color(0xFF30D158),
            title = Color.White,
            muted = Color.White.copy(alpha = 0.66f),
            cardShape = RoundedCornerShape(16.dp),
            pillShape = RoundedCornerShape(10.dp),
            avatarShape = CircleShape
        )
        DerbisIsTidal -> CollabSkinTokens(
            cardBg = Color(0xFF101010),
            sheetBg = Color(0xFF050505),
            border = Color.White.copy(alpha = 0.18f),
            accent = Color(0xFF00E5FF),
            liveDot = Color(0xFF00E5FF),
            title = Color.White,
            muted = Color(0xFF9E9E9E),
            cardShape = RoundedCornerShape(8.dp),
            pillShape = RoundedCornerShape(6.dp),
            avatarShape = CircleShape
        )
        DerbisIsYouTubeMusic -> CollabSkinTokens(
            cardBg = Color(0xFF1D1D1D),
            sheetBg = Color(0xFF0F0F0F),
            border = Color.White.copy(alpha = 0.12f),
            accent = Color(0xFFFF0033),
            liveDot = Color(0xFF2BA640),
            title = Color.White,
            muted = Color(0xFFAAAAAA),
            cardShape = RoundedCornerShape(12.dp),
            pillShape = CircleShape,
            avatarShape = CircleShape
        )
        else -> CollabSkinTokens(
            cardBg = scheme.surfaceContainerHigh,
            sheetBg = scheme.surfaceContainerLow,
            border = scheme.outlineVariant.copy(alpha = 0.6f),
            accent = scheme.primary,
            liveDot = Color(0xFF22C55E),
            title = scheme.onSurface,
            muted = scheme.onSurfaceVariant,
            cardShape = RoundedCornerShape(20.dp),
            pillShape = CircleShape,
            avatarShape = CircleShape
        )
    }
}

internal fun collabAvatarImageVector(icon: CollabAvatarIcon): ImageVector = when (icon) {
    CollabAvatarIcon.Headphones -> Icons.Rounded.Headphones
    CollabAvatarIcon.Album -> Icons.Rounded.Album
    CollabAvatarIcon.Spark -> Icons.Rounded.AutoAwesome
    CollabAvatarIcon.Star -> Icons.Rounded.Star
    CollabAvatarIcon.Heart -> Icons.Rounded.Favorite
    CollabAvatarIcon.MusicNote -> Icons.Rounded.MusicNote
    CollabAvatarIcon.GraphicEq -> Icons.Rounded.GraphicEq
    CollabAvatarIcon.Bolt -> Icons.Rounded.Bolt
    CollabAvatarIcon.Pets -> Icons.Rounded.Pets
    CollabAvatarIcon.LocalFire -> Icons.Rounded.LocalFireDepartment
    CollabAvatarIcon.Crown -> Icons.Rounded.WorkspacePremium
    CollabAvatarIcon.Mic -> Icons.Rounded.Mic
}

@Composable
internal fun CollabMemberAvatar(
    member: CollabMember,
    tokens: CollabSkinTokens,
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val bg = Color(member.colorHex)
    val animated = LocalAnimationsEnabled.current
    val pulseScale = if (member.isPlayingNow && animated) {
        val transition = rememberInfiniteTransition(label = "collab-live-dot")
        val p by transition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.22f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "collab-live-dot-scale"
        )
        p
    } else {
        1f
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(tokens.avatarShape)
                .background(bg)
                .border(
                    width = if (member.isPlayingNow) 2.dp else 1.5.dp,
                    color = if (member.isPlayingNow) tokens.liveDot else tokens.cardBg,
                    shape = tokens.avatarShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = collabAvatarImageVector(member.avatarIcon),
                contentDescription = member.name,
                tint = Color.White,
                modifier = Modifier.size(size * 0.56f)
            )
        }
        if (member.isPlayingNow) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(9.dp)
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                    }
                    .clip(CircleShape)
                    .background(tokens.liveDot)
                    .border(1.2.dp, tokens.cardBg, CircleShape)
            )
        }
    }
}

@Composable
internal fun CollabAvatarStack(
    members: List<CollabMember>,
    tokens: CollabSkinTokens,
    avatarSize: Dp = 26.dp,
    maxVisible: Int = MAX_COLLAB_PLAYLIST_MEMBERS,
    modifier: Modifier = Modifier
) {
    val shown = members.take(maxVisible)
    val overlap = avatarSize * 0.28f
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        shown.forEachIndexed { index, member ->
            CollabMemberAvatar(
                member = member,
                tokens = tokens,
                size = avatarSize,
                modifier = Modifier.offset(x = -(overlap * index))
            )
        }
    }
}

@Composable
internal fun CollaborativePlaylistShelfBadge(
    playlistId: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { CollaborativePlaylistStore.init(context) }
    val rooms by CollaborativePlaylistStore.rooms.collectAsStateWithLifecycle()
    val room = rooms[playlistId] ?: return
    if (!room.enabled) return
    val tokens = rememberCollabSkinTokens()
    val pillBg = if (DerbisIsPixel) PixelPalette.panel else Color.Black.copy(alpha = 0.72f)
    val pillFg = if (DerbisIsPixel) PixelPalette.text else Color.White
    Row(
        modifier = modifier
            .clip(tokens.pillShape)
            .background(pillBg)
            .border(1.dp, tokens.border, tokens.pillShape)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Group,
            contentDescription = "Collaborative",
            tint = if (room.activeListeners.isNotEmpty()) tokens.liveDot else pillFg,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = "${room.memberCount}/$MAX_COLLAB_PLAYLIST_MEMBERS",
            color = pillFg,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun CollaborativePlaylistDetailStrip(
    playlist: Playlist,
    onOpenSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { CollaborativePlaylistStore.init(context) }
    val rooms by CollaborativePlaylistStore.rooms.collectAsStateWithLifecycle()
    val events by CollaborativePlaylistStore.events.collectAsStateWithLifecycle()
    val room = rooms[playlist.id]
    val tokens = rememberCollabSkinTokens()
    val unreadCount = remember(events, playlist.id) {
        events.count { it.playlistId == playlist.id && !it.read }
    }
    val cardModifier = modifier
        .fillMaxWidth()
        .then(
            if (tokens.useObsidianSurface) {
                Modifier.obsidianCardSurface(cornerRadius = 18.dp)
            } else {
                Modifier
                    .clip(tokens.cardShape)
                    .background(tokens.cardBg)
                    .border(
                        width = if (DerbisIsPixel) 2.dp else 1.dp,
                        color = tokens.border,
                        shape = tokens.cardShape
                    )
            }
        )
        .clickable(onClick = onOpenSheet)
        .padding(horizontal = 14.dp, vertical = 12.dp)

    if (room == null || !room.enabled) {
        Row(
            modifier = cardModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(tokens.avatarShape)
                        .background(tokens.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Make Collaborative",
                        color = tokens.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Invite up to $MAX_COLLAB_PLAYLIST_MEMBERS members with live alerts",
                        color = tokens.muted,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = "ENABLE",
                color = tokens.accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
        }
        return
    }

    val activeListener = room.activeListeners.firstOrNull()
    Column(
        modifier = cardModifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Group,
                    contentDescription = null,
                    tint = tokens.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Collaborative · ${room.memberCount}/$MAX_COLLAB_PLAYLIST_MEMBERS",
                    color = tokens.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(tokens.pillShape)
                            .background(tokens.liveDot)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "$unreadCount new",
                            color = Color.Black,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Text(
                text = "MANAGE",
                color = tokens.accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CollabAvatarStack(
                members = room.members,
                tokens = tokens,
                avatarSize = 30.dp,
                maxVisible = MAX_COLLAB_PLAYLIST_MEMBERS
            )
            if (room.canAddMember) {
                Row(
                    modifier = Modifier
                        .clip(tokens.pillShape)
                        .background(tokens.accent.copy(alpha = 0.14f))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Invite",
                        color = tokens.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (activeListener != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(tokens.liveDot)
                )
                Text(
                    text = "${activeListener.name} is playing \"${activeListener.nowPlayingTitle}\"",
                    color = tokens.muted,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CollaborativePlaylistSheet(
    playlist: Playlist,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(playlist.id) {
        CollaborativePlaylistStore.init(context)
        CollaborativePlaylistStore.markPlaylistEventsRead(playlist.id)
    }
    val rooms by CollaborativePlaylistStore.rooms.collectAsStateWithLifecycle()
    val allEvents by CollaborativePlaylistStore.events.collectAsStateWithLifecycle()
    val profile by CollaborativePlaylistStore.profile.collectAsStateWithLifecycle()
    val room = rooms[playlist.id] ?: CollaborativePlaylistRoom(playlistId = playlist.id)
    val playlistEvents = remember(allEvents, playlist.id) {
        allEvents.filter { it.playlistId == playlist.id }.take(12)
    }
    val tokens = rememberCollabSkinTokens()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var newMemberName by remember { mutableStateOf("") }
    var joinInviteCode by remember { mutableStateOf("") }
    var selectedIconIndex by remember { mutableIntStateOf(1) }
    var copiedNotice by remember { mutableStateOf(false) }
    val syncStatusMap by com.yasuda.derbis.feature.collab.CollaborativePlaylistSync.status.collectAsStateWithLifecycle()
    val syncStatus = syncStatusMap[playlist.id] ?: com.yasuda.derbis.feature.collab.CollabSyncStatus.LocalOnly

    LaunchedEffect(copiedNotice) {
        if (copiedNotice) {
            delay(1800)
            copiedNotice = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.sheetBg,
        contentColor = tokens.title
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Collaborative Playlist",
                        color = tokens.title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val syncLabel = when (syncStatus) {
                        com.yasuda.derbis.feature.collab.CollabSyncStatus.LiveSynced -> "Live synced across devices"
                        com.yasuda.derbis.feature.collab.CollabSyncStatus.Connecting -> "Connecting to live relay…"
                        com.yasuda.derbis.feature.collab.CollabSyncStatus.Reconnecting -> "Reconnecting live relay…"
                        com.yasuda.derbis.feature.collab.CollabSyncStatus.LocalOnly -> "Up to $MAX_COLLAB_PLAYLIST_MEMBERS members"
                    }
                    Text(
                        text = "${playlist.name} · $syncLabel",
                        color = if (syncStatus == com.yasuda.derbis.feature.collab.CollabSyncStatus.LiveSynced) tokens.liveDot else tokens.muted,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = room.enabled,
                    onCheckedChange = { enabled ->
                        CollaborativePlaylistStore.setCollaborativeEnabled(playlist.id, playlist.name, enabled)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = tokens.accent
                    )
                )
            }

            if (room.enabled) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(tokens.cardShape)
                        .background(tokens.cardBg)
                        .border(1.dp, tokens.border, tokens.cardShape)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Members (${room.memberCount}/$MAX_COLLAB_PLAYLIST_MEMBERS)",
                            color = tokens.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${MAX_COLLAB_PLAYLIST_MEMBERS - room.memberCount} slots open",
                            color = tokens.muted,
                            fontSize = 11.5.sp
                        )
                    }

                    val rows = (0 until MAX_COLLAB_PLAYLIST_MEMBERS).chunked(4)
                    rows.forEach { slotRow ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            slotRow.forEach { slotIndex ->
                                val member = room.members.getOrNull(slotIndex)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(tokens.cardShape)
                                        .background(Color.White.copy(alpha = 0.04f))
                                        .border(1.dp, tokens.border.copy(alpha = 0.6f), tokens.cardShape)
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (member != null) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box {
                                                CollabMemberAvatar(member = member, tokens = tokens, size = 38.dp)
                                                if (!member.isHost) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .offset(x = 4.dp, y = (-4).dp)
                                                            .size(16.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.Black.copy(alpha = 0.78f))
                                                            .clickable {
                                                                CollaborativePlaylistStore.removeMember(
                                                                    playlist.id,
                                                                    playlist.name,
                                                                    member.id
                                                                )
                                                            },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Close,
                                                            contentDescription = "Remove ${member.name}",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(10.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = member.name,
                                                color = tokens.title,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = when {
                                                    member.isPlayingNow -> "Playing"
                                                    member.isHost -> "Host"
                                                    else -> "Member"
                                                },
                                                color = if (member.isPlayingNow) tokens.liveDot else tokens.muted,
                                                fontSize = 9.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(tokens.avatarShape)
                                                    .border(1.dp, tokens.border, tokens.avatarShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = "Empty slot",
                                                    tint = tokens.muted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Text(
                                                text = "Slot ${slotIndex + 1}",
                                                color = tokens.muted,
                                                fontSize = 10.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(tokens.cardShape)
                        .background(tokens.cardBg)
                        .border(1.dp, tokens.border, tokens.cardShape)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Invite Code & Cross-Device Sync",
                        color = tokens.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = room.inviteCode,
                                color = tokens.accent,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.2.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (copiedNotice) "Invite link copied!" else room.shareLink,
                                color = tokens.muted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Derbis Collab Invite", room.shareLink))
                                    copiedNotice = true
                                }
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy invite", tint = tokens.title)
                            }
                            IconButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Join my collaborative playlist \"${playlist.name}\" on Derbis: ${room.shareLink} (Code: ${room.inviteCode})"
                                        )
                                    }
                                    runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share Playlist Invite")) }
                                }
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share invite", tint = tokens.title)
                            }
                            IconButton(
                                onClick = { CollaborativePlaylistStore.regenerateInviteCode(playlist.id) }
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate code", tint = tokens.muted)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = joinInviteCode,
                            onValueChange = { joinInviteCode = it.take(48) },
                            label = { Text("Join friend's code / link") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val joined = CollaborativePlaylistStore.joinByInviteCode(
                                    playlistId = playlist.id,
                                    playlistName = playlist.name,
                                    rawCode = joinInviteCode
                                )
                                if (joined != null) {
                                    joinInviteCode = ""
                                }
                            },
                            enabled = joinInviteCode.trim().length >= 6,
                            shape = tokens.pillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accent,
                                contentColor = if (DerbisIsLiquidGlass || DerbisIsTidal) Color.Black else Color.White
                            )
                        ) {
                            Text("Sync")
                        }
                    }

                    if (room.canAddMember) {
                        OutlinedTextField(
                            value = newMemberName,
                            onValueChange = { newMemberName = it.take(24) },
                            label = { Text("Add collaborator name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CollabAvatarIcon.entries.forEachIndexed { idx, icon ->
                                val picked = idx == selectedIconIndex
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(tokens.avatarShape)
                                        .background(
                                            if (picked) tokens.accent else Color.White.copy(alpha = 0.08f)
                                        )
                                        .clickable { selectedIconIndex = idx },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = collabAvatarImageVector(icon),
                                        contentDescription = icon.label,
                                        tint = if (picked) Color.Black else tokens.title,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = {
                                val icon = CollabAvatarIcon.entries[selectedIconIndex]
                                val added = CollaborativePlaylistStore.addMember(
                                    playlistId = playlist.id,
                                    playlistName = playlist.name,
                                    memberName = newMemberName,
                                    avatarIcon = icon
                                )
                                if (added != null) {
                                    newMemberName = ""
                                    selectedIconIndex = (selectedIconIndex + 1) % CollabAvatarIcon.entries.size
                                }
                            },
                            enabled = newMemberName.isNotBlank() && room.canAddMember,
                            modifier = Modifier.fillMaxWidth(),
                            shape = tokens.pillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accent,
                                contentColor = if (DerbisIsLiquidGlass || DerbisIsTidal) Color.Black else Color.White
                            )
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Add Collaborator (${room.memberCount}/$MAX_COLLAB_PLAYLIST_MEMBERS)")
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(tokens.cardShape)
                        .background(tokens.cardBg)
                        .border(1.dp, tokens.border, tokens.cardShape)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = tokens.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Collaborator Notifications",
                            color = tokens.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Song added alerts", color = tokens.title, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("Notify everyone when a member adds a song", color = tokens.muted, fontSize = 11.sp)
                        }
                        Switch(
                            checked = room.notifyOnTrackAdded,
                            onCheckedChange = {
                                CollaborativePlaylistStore.updateNotificationPrefs(playlist.id, notifyOnTrackAdded = it)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = tokens.accent)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Now playing alerts", color = tokens.title, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("Notify members when someone plays this playlist", color = tokens.muted, fontSize = 11.sp)
                        }
                        Switch(
                            checked = room.notifyOnPlayback,
                            onCheckedChange = {
                                CollaborativePlaylistStore.updateNotificationPrefs(playlist.id, notifyOnPlayback = it)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = tokens.accent)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(tokens.cardShape)
                        .background(tokens.cardBg)
                        .border(1.dp, tokens.border, tokens.cardShape)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Your User Icon (${profile.name})",
                        color = tokens.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CollabAvatarIcon.entries.forEachIndexed { idx, icon ->
                            val selected = profile.avatarIcon == icon
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(tokens.avatarShape)
                                    .background(
                                        if (selected) Color(profile.colorHex) else Color.White.copy(alpha = 0.08f)
                                    )
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) tokens.title else Color.Transparent,
                                        shape = tokens.avatarShape
                                    )
                                    .clickable {
                                        CollaborativePlaylistStore.updateProfile(
                                            name = profile.name,
                                            avatarIcon = icon,
                                            colorHex = CollabAvatarPalette.colorForIndex(idx)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = collabAvatarImageVector(icon),
                                    contentDescription = icon.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (playlistEvents.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(tokens.cardShape)
                            .background(tokens.cardBg)
                            .border(1.dp, tokens.border, tokens.cardShape)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Recent Activity",
                            color = tokens.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        playlistEvents.forEach { event ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CollabMemberAvatar(
                                    member = CollabMember(
                                        id = event.actorId,
                                        name = event.actorName,
                                        avatarIcon = event.actorAvatarIcon,
                                        colorHex = event.actorColorHex,
                                        nowPlayingTitle = if (event.type == CollabActivityType.PlaybackStarted) event.trackTitle else ""
                                    ),
                                    tokens = tokens,
                                    size = 28.dp
                                )
                                Text(
                                    text = event.summaryText(),
                                    color = tokens.title,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
internal fun CollaborativeActivityBanner(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { CollaborativePlaylistStore.init(context) }
    val banner by CollaborativePlaylistStore.latestBanner.collectAsStateWithLifecycle()
    val tokens = rememberCollabSkinTokens()

    LaunchedEffect(banner?.id) {
        if (banner != null) {
            delay(4200)
            CollaborativePlaylistStore.dismissBanner()
        }
    }

    AnimatedVisibility(
        visible = banner != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        val current = banner ?: return@AnimatedVisibility
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(tokens.cardShape)
                .background(tokens.cardBg)
                .border(1.dp, tokens.accent.copy(alpha = 0.55f), tokens.cardShape)
                .clickable { CollaborativePlaylistStore.dismissBanner() }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CollabMemberAvatar(
                member = CollabMember(
                    id = current.actorId,
                    name = current.actorName,
                    avatarIcon = current.actorAvatarIcon,
                    colorHex = current.actorColorHex,
                    nowPlayingTitle = if (current.type == CollabActivityType.PlaybackStarted) current.trackTitle else ""
                ),
                tokens = tokens,
                size = 30.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (current.type) {
                        CollabActivityType.TrackAdded -> "COLLAB · SONG ADDED"
                        CollabActivityType.PlaybackStarted -> "COLLAB · NOW PLAYING"
                        CollabActivityType.MemberJoined -> "COLLAB · MEMBER JOINED"
                        CollabActivityType.MemberRemoved -> "COLLAB UPDATE"
                    },
                    color = tokens.accent,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = current.summaryText(),
                    color = tokens.title,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Dismiss",
                tint = tokens.muted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
