package com.yasuda.derbis.feature.collab

import androidx.compose.runtime.Immutable

const val MAX_COLLAB_PLAYLIST_MEMBERS = 8
const val MAX_COLLAB_ACTIVITY_EVENTS = 40

enum class CollabAvatarIcon(val id: String, val label: String) {
    Headphones("headphones", "Headphones"),
    Album("album", "Vinyl"),
    Spark("spark", "Spark"),
    Star("star", "Star"),
    Heart("heart", "Heart"),
    MusicNote("note", "Note"),
    GraphicEq("wave", "Wave"),
    Bolt("bolt", "Bolt"),
    Pets("pet", "Cat"),
    LocalFire("flame", "Flame"),
    Crown("crown", "Crown"),
    Mic("mic", "Studio");

    companion object {
        fun fromId(id: String?): CollabAvatarIcon =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: Headphones
    }
}

@Immutable
data class CollabMember(
    val id: String,
    val name: String,
    val avatarIcon: CollabAvatarIcon = CollabAvatarIcon.Headphones,
    val colorHex: Long = 0xFF6366F1,
    val isHost: Boolean = false,
    val isOnline: Boolean = true,
    val nowPlayingTitle: String = "",
    val nowPlayingArtist: String = "",
    val joinedAtMs: Long = 0L,
    val lastActiveMs: Long = 0L
) {
    val isPlayingNow: Boolean
        get() = nowPlayingTitle.isNotBlank()
}

enum class CollabActivityType(val id: String) {
    TrackAdded("track_added"),
    PlaybackStarted("playback_started"),
    MemberJoined("member_joined"),
    MemberRemoved("member_removed");

    companion object {
        fun fromId(id: String?): CollabActivityType =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: TrackAdded
    }
}

@Immutable
data class CollabActivityEvent(
    val id: String,
    val playlistId: String,
    val playlistName: String,
    val actorId: String,
    val actorName: String,
    val actorAvatarIcon: CollabAvatarIcon,
    val actorColorHex: Long,
    val type: CollabActivityType,
    val trackTitle: String = "",
    val trackArtist: String = "",
    val timestampMs: Long = System.currentTimeMillis(),
    val read: Boolean = false
) {
    fun summaryText(): String = when (type) {
        CollabActivityType.TrackAdded -> {
            if (trackTitle.isNotBlank()) "$actorName added \"$trackTitle\" to $playlistName"
            else "$actorName added songs to $playlistName"
        }
        CollabActivityType.PlaybackStarted -> {
            if (trackTitle.isNotBlank()) "$actorName is playing \"$trackTitle\" on $playlistName"
            else "$actorName started playing $playlistName"
        }
        CollabActivityType.MemberJoined -> "$actorName joined $playlistName"
        CollabActivityType.MemberRemoved -> "$actorName left $playlistName"
    }
}

@Immutable
data class CollaborativePlaylistRoom(
    val playlistId: String,
    val enabled: Boolean = false,
    val inviteCode: String = "",
    val members: List<CollabMember> = emptyList(),
    val notifyOnTrackAdded: Boolean = true,
    val notifyOnPlayback: Boolean = true,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    val memberCount: Int get() = members.size
    val canAddMember: Boolean get() = members.size < MAX_COLLAB_PLAYLIST_MEMBERS
    val shareLink: String get() = if (inviteCode.isNotBlank()) "derbis://collab/$inviteCode" else ""
    val activeListeners: List<CollabMember> get() = members.filter { it.isPlayingNow }
}

@Immutable
data class CollabUserProfile(
    val id: String = "local-host",
    val name: String = "You",
    val avatarIcon: CollabAvatarIcon = CollabAvatarIcon.Headphones,
    val colorHex: Long = 0xFF7C3AED
)

object CollabAvatarPalette {
    val colors: List<Long> = listOf(
        0xFF7C3AED,
        0xFFEC4899,
        0xFF06B6D4,
        0xFF10B981,
        0xFFF59E0B,
        0xFFEF4444,
        0xFF3B82F6,
        0xFFA855F7
    )

    fun colorForIndex(index: Int): Long = colors[index.mod(colors.size)]
}
