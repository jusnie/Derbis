package com.yasuda.derbis.feature.collab

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.util.UUID

object CollaborativePlaylistStore {
    private const val PREFS_NAME = "derbis_collab_playlists_v1"
    private const val KEY_ROOMS = "rooms_json"
    private const val KEY_EVENTS = "events_json"
    private const val KEY_PROFILE = "profile_json"
    private const val CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    private val random = SecureRandom()
    private val lock = Any()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var initialized = false

    private val _rooms = MutableStateFlow<Map<String, CollaborativePlaylistRoom>>(emptyMap())
    val rooms: StateFlow<Map<String, CollaborativePlaylistRoom>> = _rooms.asStateFlow()

    private val _events = MutableStateFlow<List<CollabActivityEvent>>(emptyList())
    val events: StateFlow<List<CollabActivityEvent>> = _events.asStateFlow()

    private val _latestBanner = MutableStateFlow<CollabActivityEvent?>(null)
    val latestBanner: StateFlow<CollabActivityEvent?> = _latestBanner.asStateFlow()

    private val _profile = MutableStateFlow(CollabUserProfile())
    val profile: StateFlow<CollabUserProfile> = _profile.asStateFlow()

    fun init(context: Context) {
        if (initialized) return
        synchronized(lock) {
            if (initialized) return
            val ctx = context.applicationContext
            appContext = ctx
            CollaborativePlaylistNotifications.createChannel(ctx)
            loadFromDisk(ctx)
            _rooms.value.values.filter { it.enabled }.forEach { room ->
                CollaborativePlaylistSync.connect(room.playlistId, room.inviteCode, isHost = true)
            }
            initialized = true
        }
    }

    fun roomFor(playlistId: String): CollaborativePlaylistRoom? = _rooms.value[playlistId]

    fun updateProfile(name: String, avatarIcon: CollabAvatarIcon, colorHex: Long) {
        val cleanName = name.trim().ifBlank { "You" }.take(24)
        val updated = _profile.value.copy(
            name = cleanName,
            avatarIcon = avatarIcon,
            colorHex = colorHex
        )
        _profile.value = updated
        val updatedRooms = _rooms.value.mapValues { (_, room) ->
            room.copy(
                members = room.members.map { member ->
                    if (member.id == updated.id) {
                        member.copy(name = updated.name, avatarIcon = updated.avatarIcon, colorHex = updated.colorHex)
                    } else {
                        member
                    }
                }
            )
        }
        _rooms.value = updatedRooms
        persist()
    }

    fun setCollaborativeEnabled(playlistId: String, playlistName: String, enabled: Boolean): CollaborativePlaylistRoom {
        val now = System.currentTimeMillis()
        val existing = _rooms.value[playlistId]
        val me = _profile.value
        val hostMember = CollabMember(
            id = me.id,
            name = me.name,
            avatarIcon = me.avatarIcon,
            colorHex = me.colorHex,
            isHost = true,
            isOnline = true,
            joinedAtMs = now,
            lastActiveMs = now
        )
        val updated = if (existing == null) {
            CollaborativePlaylistRoom(
                playlistId = playlistId,
                enabled = enabled,
                inviteCode = generateInviteCode(),
                members = listOf(hostMember),
                notifyOnTrackAdded = true,
                notifyOnPlayback = true,
                createdAtMs = now,
                updatedAtMs = now
            )
        } else {
            val ensuredMembers = if (existing.members.any { it.id == me.id }) {
                existing.members
            } else {
                (listOf(hostMember) + existing.members).take(MAX_COLLAB_PLAYLIST_MEMBERS)
            }
            existing.copy(
                enabled = enabled,
                inviteCode = existing.inviteCode.ifBlank { generateInviteCode() },
                members = ensuredMembers,
                updatedAtMs = now
            )
        }
        _rooms.value = _rooms.value + (playlistId to updated)
        if (updated.enabled) {
            CollaborativePlaylistSync.connect(playlistId, updated.inviteCode, isHost = true)
        } else {
            CollaborativePlaylistSync.disconnect(playlistId)
        }
        persist()
        return updated
    }

    fun joinByInviteCode(playlistId: String, playlistName: String, rawCode: String): CollaborativePlaylistRoom? {
        val code = CollaborativePlaylistSync.normalizeCollabCode(rawCode)
        if (code.length < 6) return null
        val now = System.currentTimeMillis()
        val me = _profile.value
        val existing = _rooms.value[playlistId]
        val selfMember = CollabMember(
            id = me.id,
            name = me.name,
            avatarIcon = me.avatarIcon,
            colorHex = me.colorHex,
            isHost = false,
            isOnline = true,
            joinedAtMs = now,
            lastActiveMs = now
        )
        val mergedMembers = if (existing != null) {
            if (existing.members.any { it.id == me.id }) existing.members
            else (existing.members + selfMember).take(MAX_COLLAB_PLAYLIST_MEMBERS)
        } else {
            listOf(selfMember)
        }
        val updated = (existing ?: CollaborativePlaylistRoom(playlistId = playlistId, createdAtMs = now)).copy(
            enabled = true,
            inviteCode = code,
            members = mergedMembers,
            updatedAtMs = now
        )
        _rooms.value = _rooms.value + (playlistId to updated)
        CollaborativePlaylistSync.disconnect(playlistId)
        CollaborativePlaylistSync.connect(playlistId, code, isHost = false)
        recordEvent(
            room = updated,
            playlistName = playlistName,
            actor = selfMember,
            type = CollabActivityType.MemberJoined,
            postSystemNotification = true,
            broadcast = true
        )
        persist()
        return updated
    }

    fun applyRemoteEvent(
        playlistId: String,
        playlistName: String,
        actorId: String,
        actorName: String,
        actorAvatarIcon: CollabAvatarIcon,
        actorColorHex: Long,
        type: CollabActivityType,
        trackTitle: String,
        trackArtist: String
    ) {
        val room = _rooms.value[playlistId] ?: return
        if (!room.enabled) return
        val now = System.currentTimeMillis()
        val existingMember = room.members.firstOrNull { it.id == actorId }
        val actor = existingMember?.copy(
            name = actorName.ifBlank { existingMember.name },
            avatarIcon = actorAvatarIcon,
            colorHex = actorColorHex,
            isOnline = true,
            nowPlayingTitle = if (type == CollabActivityType.PlaybackStarted) trackTitle else existingMember.nowPlayingTitle,
            nowPlayingArtist = if (type == CollabActivityType.PlaybackStarted) trackArtist else existingMember.nowPlayingArtist,
            lastActiveMs = now
        ) ?: CollabMember(
            id = actorId,
            name = actorName.ifBlank { "Collaborator" },
            avatarIcon = actorAvatarIcon,
            colorHex = actorColorHex,
            isHost = false,
            isOnline = true,
            nowPlayingTitle = if (type == CollabActivityType.PlaybackStarted) trackTitle else "",
            nowPlayingArtist = if (type == CollabActivityType.PlaybackStarted) trackArtist else "",
            joinedAtMs = now,
            lastActiveMs = now
        )
        val updatedMembers = if (existingMember != null) {
            room.members.map { if (it.id == actorId) actor else it }
        } else {
            (room.members + actor).take(MAX_COLLAB_PLAYLIST_MEMBERS)
        }
        val updatedRoom = room.copy(members = updatedMembers, updatedAtMs = now)
        _rooms.value = _rooms.value + (playlistId to updatedRoom)
        val shouldNotify = when (type) {
            CollabActivityType.TrackAdded -> updatedRoom.notifyOnTrackAdded
            CollabActivityType.PlaybackStarted -> updatedRoom.notifyOnPlayback
            CollabActivityType.MemberJoined -> true
            CollabActivityType.MemberRemoved -> false
        }
        recordEvent(
            room = updatedRoom,
            playlistName = playlistName,
            actor = actor,
            type = type,
            trackTitle = trackTitle,
            trackArtist = trackArtist,
            postSystemNotification = shouldNotify,
            broadcast = false
        )
        persist()
    }

    fun regenerateInviteCode(playlistId: String) {
        val existing = _rooms.value[playlistId] ?: return
        val newCode = generateInviteCode()
        val updated = existing.copy(
            inviteCode = newCode,
            updatedAtMs = System.currentTimeMillis()
        )
        _rooms.value = _rooms.value + (playlistId to updated)
        if (updated.enabled) {
            CollaborativePlaylistSync.disconnect(playlistId)
            CollaborativePlaylistSync.connect(playlistId, newCode, isHost = true)
        }
        persist()
    }

    fun updateNotificationPrefs(
        playlistId: String,
        notifyOnTrackAdded: Boolean? = null,
        notifyOnPlayback: Boolean? = null
    ) {
        val existing = _rooms.value[playlistId] ?: return
        val updated = existing.copy(
            notifyOnTrackAdded = notifyOnTrackAdded ?: existing.notifyOnTrackAdded,
            notifyOnPlayback = notifyOnPlayback ?: existing.notifyOnPlayback,
            updatedAtMs = System.currentTimeMillis()
        )
        _rooms.value = _rooms.value + (playlistId to updated)
        persist()
    }

    fun addMember(
        playlistId: String,
        playlistName: String,
        memberName: String,
        avatarIcon: CollabAvatarIcon,
        colorHex: Long? = null
    ): CollabMember? {
        val room = _rooms.value[playlistId] ?: setCollaborativeEnabled(playlistId, playlistName, true)
        if (!room.canAddMember) return null
        val cleanName = memberName.trim().take(24)
        if (cleanName.isBlank()) return null
        val now = System.currentTimeMillis()
        val chosenColor = colorHex ?: CollabAvatarPalette.colorForIndex(room.members.size)
        val member = CollabMember(
            id = "member-${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            avatarIcon = avatarIcon,
            colorHex = chosenColor,
            isHost = false,
            isOnline = true,
            joinedAtMs = now,
            lastActiveMs = now
        )
        val updatedRoom = room.copy(
            enabled = true,
            members = (room.members + member).take(MAX_COLLAB_PLAYLIST_MEMBERS),
            updatedAtMs = now
        )
        _rooms.value = _rooms.value + (playlistId to updatedRoom)
        recordEvent(
            room = updatedRoom,
            playlistName = playlistName,
            actor = member,
            type = CollabActivityType.MemberJoined,
            postSystemNotification = true
        )
        persist()
        return member
    }

    fun removeMember(playlistId: String, playlistName: String, memberId: String) {
        val room = _rooms.value[playlistId] ?: return
        val target = room.members.firstOrNull { it.id == memberId } ?: return
        if (target.isHost) return
        val updatedRoom = room.copy(
            members = room.members.filterNot { it.id == memberId },
            updatedAtMs = System.currentTimeMillis()
        )
        _rooms.value = _rooms.value + (playlistId to updatedRoom)
        recordEvent(
            room = updatedRoom,
            playlistName = playlistName,
            actor = target,
            type = CollabActivityType.MemberRemoved,
            postSystemNotification = false
        )
        persist()
    }

    fun notifyTrackAdded(
        playlistId: String,
        playlistName: String,
        trackTitle: String,
        trackArtist: String,
        actorMemberId: String? = null
    ) {
        val room = _rooms.value[playlistId] ?: return
        if (!room.enabled) return
        val actor = actorMemberId?.let { id -> room.members.firstOrNull { it.id == id } }
            ?: room.members.firstOrNull { it.id == _profile.value.id }
            ?: room.members.firstOrNull()
            ?: return
        val now = System.currentTimeMillis()
        val updatedRoom = room.copy(
            members = room.members.map { if (it.id == actor.id) it.copy(lastActiveMs = now) else it },
            updatedAtMs = now
        )
        _rooms.value = _rooms.value + (playlistId to updatedRoom)
        recordEvent(
            room = updatedRoom,
            playlistName = playlistName,
            actor = actor,
            type = CollabActivityType.TrackAdded,
            trackTitle = trackTitle,
            trackArtist = trackArtist,
            postSystemNotification = updatedRoom.notifyOnTrackAdded
        )
        persist()
    }

    fun notifyPlaybackStarted(
        playlistId: String,
        playlistName: String,
        trackTitle: String,
        trackArtist: String,
        actorMemberId: String? = null
    ) {
        val room = _rooms.value[playlistId] ?: return
        if (!room.enabled) return
        val actor = actorMemberId?.let { id -> room.members.firstOrNull { it.id == id } }
            ?: room.members.firstOrNull { it.id == _profile.value.id }
            ?: room.members.firstOrNull()
            ?: return
        val now = System.currentTimeMillis()
        val updatedRoom = room.copy(
            members = room.members.map { member ->
                if (member.id == actor.id) {
                    member.copy(
                        isOnline = true,
                        nowPlayingTitle = trackTitle,
                        nowPlayingArtist = trackArtist,
                        lastActiveMs = now
                    )
                } else {
                    member
                }
            },
            updatedAtMs = now
        )
        _rooms.value = _rooms.value + (playlistId to updatedRoom)
        recordEvent(
            room = updatedRoom,
            playlistName = playlistName,
            actor = actor,
            type = CollabActivityType.PlaybackStarted,
            trackTitle = trackTitle,
            trackArtist = trackArtist,
            postSystemNotification = updatedRoom.notifyOnPlayback
        )
        persist()
    }

    fun markPlaylistEventsRead(playlistId: String) {
        var changed = false
        val updated = _events.value.map { event ->
            if (event.playlistId == playlistId && !event.read) {
                changed = true
                event.copy(read = true)
            } else {
                event
            }
        }
        if (changed) {
            _events.value = updated
            persist()
        }
    }

    fun dismissBanner() {
        _latestBanner.value = null
    }

    private fun recordEvent(
        room: CollaborativePlaylistRoom,
        playlistName: String,
        actor: CollabMember,
        type: CollabActivityType,
        trackTitle: String = "",
        trackArtist: String = "",
        postSystemNotification: Boolean,
        broadcast: Boolean = true
    ) {
        val event = CollabActivityEvent(
            id = "evt-${UUID.randomUUID().toString().take(8)}",
            playlistId = room.playlistId,
            playlistName = playlistName,
            actorId = actor.id,
            actorName = actor.name,
            actorAvatarIcon = actor.avatarIcon,
            actorColorHex = actor.colorHex,
            type = type,
            trackTitle = trackTitle,
            trackArtist = trackArtist,
            timestampMs = System.currentTimeMillis(),
            read = false
        )
        _events.value = (listOf(event) + _events.value).take(MAX_COLLAB_ACTIVITY_EVENTS)
        if (broadcast && room.inviteCode.isNotBlank()) {
            CollaborativePlaylistSync.broadcastEvent(room.playlistId, room.inviteCode, event)
        }
        if (postSystemNotification) {
            _latestBanner.value = event
            appContext?.let { ctx -> CollaborativePlaylistNotifications.notifyEvent(ctx, event) }
        }
    }

    private fun generateInviteCode(): String {
        fun chunk(len: Int): String = buildString(len) {
            repeat(len) { append(CODE_CHARS[random.nextInt(CODE_CHARS.length)]) }
        }
        return "DRB-${chunk(4)}-${chunk(4)}"
    }

    private fun loadFromDisk(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.getString(KEY_PROFILE, null)?.let { raw ->
            runCatching {
                val obj = JSONObject(raw)
                _profile.value = CollabUserProfile(
                    id = obj.optString("id", "local-host"),
                    name = obj.optString("name", "You"),
                    avatarIcon = CollabAvatarIcon.fromId(obj.optString("avatarIcon")),
                    colorHex = obj.optLong("colorHex", 0xFF7C3AED)
                )
            }
        }
        prefs.getString(KEY_ROOMS, null)?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                val map = LinkedHashMap<String, CollaborativePlaylistRoom>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val membersArr = obj.optJSONArray("members") ?: JSONArray()
                    val members = buildList {
                        for (m in 0 until membersArr.length()) {
                            val mo = membersArr.getJSONObject(m)
                            add(
                                CollabMember(
                                    id = mo.optString("id"),
                                    name = mo.optString("name", "Member"),
                                    avatarIcon = CollabAvatarIcon.fromId(mo.optString("avatarIcon")),
                                    colorHex = mo.optLong("colorHex", CollabAvatarPalette.colorForIndex(m)),
                                    isHost = mo.optBoolean("isHost", false),
                                    isOnline = mo.optBoolean("isOnline", true),
                                    nowPlayingTitle = mo.optString("nowPlayingTitle", ""),
                                    nowPlayingArtist = mo.optString("nowPlayingArtist", ""),
                                    joinedAtMs = mo.optLong("joinedAtMs", 0L),
                                    lastActiveMs = mo.optLong("lastActiveMs", 0L)
                                )
                            )
                        }
                    }.take(MAX_COLLAB_PLAYLIST_MEMBERS)
                    val playlistId = obj.optString("playlistId")
                    if (playlistId.isNotBlank()) {
                        map[playlistId] = CollaborativePlaylistRoom(
                            playlistId = playlistId,
                            enabled = obj.optBoolean("enabled", false),
                            inviteCode = obj.optString("inviteCode", generateInviteCode()),
                            members = members,
                            notifyOnTrackAdded = obj.optBoolean("notifyOnTrackAdded", true),
                            notifyOnPlayback = obj.optBoolean("notifyOnPlayback", true),
                            createdAtMs = obj.optLong("createdAtMs", 0L),
                            updatedAtMs = obj.optLong("updatedAtMs", 0L)
                        )
                    }
                }
                _rooms.value = map
            }
        }
        prefs.getString(KEY_EVENTS, null)?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val eo = arr.getJSONObject(i)
                        add(
                            CollabActivityEvent(
                                id = eo.optString("id"),
                                playlistId = eo.optString("playlistId"),
                                playlistName = eo.optString("playlistName"),
                                actorId = eo.optString("actorId"),
                                actorName = eo.optString("actorName"),
                                actorAvatarIcon = CollabAvatarIcon.fromId(eo.optString("actorAvatarIcon")),
                                actorColorHex = eo.optLong("actorColorHex", 0xFF7C3AED),
                                type = CollabActivityType.fromId(eo.optString("type")),
                                trackTitle = eo.optString("trackTitle", ""),
                                trackArtist = eo.optString("trackArtist", ""),
                                timestampMs = eo.optLong("timestampMs", 0L),
                                read = eo.optBoolean("read", true)
                            )
                        )
                    }
                }.take(MAX_COLLAB_ACTIVITY_EVENTS)
                _events.value = list
            }
        }
    }

    private fun persist() {
        val ctx = appContext ?: return
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val profileObj = JSONObject().apply {
            put("id", _profile.value.id)
            put("name", _profile.value.name)
            put("avatarIcon", _profile.value.avatarIcon.id)
            put("colorHex", _profile.value.colorHex)
        }
        val roomsArr = JSONArray().apply {
            _rooms.value.values.forEach { room ->
                put(
                    JSONObject().apply {
                        put("playlistId", room.playlistId)
                        put("enabled", room.enabled)
                        put("inviteCode", room.inviteCode)
                        put("notifyOnTrackAdded", room.notifyOnTrackAdded)
                        put("notifyOnPlayback", room.notifyOnPlayback)
                        put("createdAtMs", room.createdAtMs)
                        put("updatedAtMs", room.updatedAtMs)
                        put(
                            "members",
                            JSONArray().apply {
                                room.members.forEach { m ->
                                    put(
                                        JSONObject().apply {
                                            put("id", m.id)
                                            put("name", m.name)
                                            put("avatarIcon", m.avatarIcon.id)
                                            put("colorHex", m.colorHex)
                                            put("isHost", m.isHost)
                                            put("isOnline", m.isOnline)
                                            put("nowPlayingTitle", m.nowPlayingTitle)
                                            put("nowPlayingArtist", m.nowPlayingArtist)
                                            put("joinedAtMs", m.joinedAtMs)
                                            put("lastActiveMs", m.lastActiveMs)
                                        }
                                    )
                                }
                            }
                        )
                    }
                )
            }
        }
        val eventsArr = JSONArray().apply {
            _events.value.forEach { e ->
                put(
                    JSONObject().apply {
                        put("id", e.id)
                        put("playlistId", e.playlistId)
                        put("playlistName", e.playlistName)
                        put("actorId", e.actorId)
                        put("actorName", e.actorName)
                        put("actorAvatarIcon", e.actorAvatarIcon.id)
                        put("actorColorHex", e.actorColorHex)
                        put("type", e.type.id)
                        put("trackTitle", e.trackTitle)
                        put("trackArtist", e.trackArtist)
                        put("timestampMs", e.timestampMs)
                        put("read", e.read)
                    }
                )
            }
        }
        prefs.edit()
            .putString(KEY_PROFILE, profileObj.toString())
            .putString(KEY_ROOMS, roomsArr.toString())
            .putString(KEY_EVENTS, eventsArr.toString())
            .apply()
    }
}
