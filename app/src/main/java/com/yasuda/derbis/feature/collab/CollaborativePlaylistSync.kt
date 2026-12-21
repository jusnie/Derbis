package com.yasuda.derbis.feature.collab

import com.yasuda.derbis.feature.jam.DerbisJamRelay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import timber.log.Timber

enum class CollabSyncStatus {
    LocalOnly,
    Connecting,
    LiveSynced,
    Reconnecting
}

/**
 * Cross-device realtime sync for Collaborative Playlists layered on top of [DerbisJamRelay].
 * Each collaborative playlist keys its relay room by its shareable invite code so up to 8 members
 * receive live track-added, now-playing, and member-joined notifications across devices with zero
 * account login required.
 */
object CollaborativePlaylistSync {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private val sockets = linkedMapOf<String, WebSocket>()
    private val clients = linkedMapOf<String, OkHttpClient>()

    private val _status = MutableStateFlow<Map<String, CollabSyncStatus>>(emptyMap())
    val status: StateFlow<Map<String, CollabSyncStatus>> = _status.asStateFlow()

    val isRelayConfigured: Boolean
        get() = DerbisJamRelay.isConfigured

    fun connect(playlistId: String, inviteCode: String, isHost: Boolean) {
        val cleanCode = normalizeCollabCode(inviteCode)
        if (playlistId.isBlank() || cleanCode.isBlank()) return
        if (!DerbisJamRelay.isConfigured) {
            updateStatus(playlistId, CollabSyncStatus.LocalOnly)
            return
        }
        synchronized(lock) {
            if (sockets.containsKey(playlistId)) return
            val request = DerbisJamRelay.request() ?: run {
                updateStatus(playlistId, CollabSyncStatus.LocalOnly)
                return
            }
            updateStatus(playlistId, CollabSyncStatus.Connecting)
            val client = DerbisJamRelay.client()
            val roomKey = "collab-$cleanCode"
            val ws = client.newWebSocket(
                request,
                object : WebSocketListener() {
                    override fun onOpen(webSocket: WebSocket, response: Response) {
                        val role = if (isHost) "host" else "guest"
                        webSocket.send(DerbisJamRelay.hello(room = roomKey, role = role))
                        updateStatus(playlistId, CollabSyncStatus.LiveSynced)
                        val profile = CollaborativePlaylistStore.profile.value
                        broadcast(
                            playlistId = playlistId,
                            inviteCode = cleanCode,
                            eventType = CollabActivityType.MemberJoined.id,
                            actorId = profile.id,
                            actorName = profile.name,
                            actorAvatarIcon = profile.avatarIcon.id,
                            actorColorHex = profile.colorHex,
                            playlistName = "",
                            trackTitle = "",
                            trackArtist = ""
                        )
                    }

                    override fun onMessage(webSocket: WebSocket, text: String) {
                        handleIncoming(playlistId, text)
                    }

                    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                        Timber.d(t, "Collab sync socket failed for %s", playlistId)
                        cleanupSocket(playlistId)
                        updateStatus(playlistId, CollabSyncStatus.Reconnecting)
                        scope.launch {
                            delay(5_000L)
                            val room = CollaborativePlaylistStore.roomFor(playlistId)
                            if (room != null && room.enabled) {
                                connect(playlistId, room.inviteCode, isHost = true)
                            }
                        }
                    }

                    override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                        cleanupSocket(playlistId)
                        updateStatus(playlistId, CollabSyncStatus.LocalOnly)
                    }
                }
            )
            clients[playlistId] = client
            sockets[playlistId] = ws
        }
    }

    fun disconnect(playlistId: String) {
        cleanupSocket(playlistId)
        updateStatus(playlistId, CollabSyncStatus.LocalOnly)
    }

    fun broadcastEvent(playlistId: String, inviteCode: String, event: CollabActivityEvent) {
        broadcast(
            playlistId = playlistId,
            inviteCode = inviteCode,
            eventType = event.type.id,
            actorId = event.actorId,
            actorName = event.actorName,
            actorAvatarIcon = event.actorAvatarIcon.id,
            actorColorHex = event.actorColorHex,
            playlistName = event.playlistName,
            trackTitle = event.trackTitle,
            trackArtist = event.trackArtist
        )
    }

    private fun broadcast(
        playlistId: String,
        inviteCode: String,
        eventType: String,
        actorId: String,
        actorName: String,
        actorAvatarIcon: String,
        actorColorHex: Long,
        playlistName: String,
        trackTitle: String,
        trackArtist: String
    ) {
        val ws = synchronized(lock) { sockets[playlistId] } ?: return
        val payload = JSONObject().apply {
            put("collabEvent", true)
            put("eventType", eventType)
            put("actorId", actorId)
            put("actorName", actorName)
            put("actorAvatarIcon", actorAvatarIcon)
            put("actorColorHex", actorColorHex)
            put("playlistName", playlistName)
            put("trackTitle", trackTitle)
            put("trackArtist", trackArtist)
            put("timestampMs", System.currentTimeMillis())
        }.toString()
        val roomKey = "collab-${normalizeCollabCode(inviteCode)}"
        runCatching {
            ws.send(DerbisJamRelay.envelope(type = "broadcast", room = roomKey, payload = payload))
        }
    }

    private fun handleIncoming(playlistId: String, raw: String) {
        val envelope = DerbisJamRelay.parse(raw) ?: return
        val payloadRaw = envelope.optString("payload").takeIf { it.isNotBlank() } ?: raw
        val payload = runCatching { JSONObject(payloadRaw) }.getOrNull() ?: return
        if (!payload.optBoolean("collabEvent", false)) return
        val actorId = payload.optString("actorId")
        if (actorId.isBlank() || actorId == CollaborativePlaylistStore.profile.value.id) return
        CollaborativePlaylistStore.applyRemoteEvent(
            playlistId = playlistId,
            playlistName = payload.optString("playlistName").ifBlank { "Shared Playlist" },
            actorId = actorId,
            actorName = payload.optString("actorName", "Collaborator"),
            actorAvatarIcon = CollabAvatarIcon.fromId(payload.optString("actorAvatarIcon")),
            actorColorHex = payload.optLong("actorColorHex", 0xFF06B6D4),
            type = CollabActivityType.fromId(payload.optString("eventType")),
            trackTitle = payload.optString("trackTitle", ""),
            trackArtist = payload.optString("trackArtist", "")
        )
    }

    private fun cleanupSocket(playlistId: String) {
        synchronized(lock) {
            runCatching { sockets.remove(playlistId)?.close(1000, "closed") }
            runCatching { clients.remove(playlistId)?.dispatcher?.executorService?.shutdown() }
        }
    }

    private fun updateStatus(playlistId: String, status: CollabSyncStatus) {
        _status.value = _status.value + (playlistId to status)
    }

    fun normalizeCollabCode(raw: String): String {
        val trimmed = raw.trim()
        val body = when {
            trimmed.contains("derbis://collab/", ignoreCase = true) ->
                trimmed.substringAfter("derbis://collab/").substringBefore(' ').substringBefore('\n')
            trimmed.contains("/collab/", ignoreCase = true) ->
                trimmed.substringAfter("/collab/").substringBefore(' ').substringBefore('\n')
            else -> trimmed
        }
        return body.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' || it == '-' }.take(16)
    }
}
