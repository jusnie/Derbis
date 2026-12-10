@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package com.yasuda.derbis.player

import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.yasuda.derbis.MainActivity
import com.yasuda.derbis.data.DerbisPreferences
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.player.queue.PersistentQueueEngine
import java.io.File
import java.io.RandomAccessFile
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Real MainActivity + PlaybackService + AudioTrack. No mocked player and no commercial media. */
@RunWith(AndroidJUnit4::class)
class BackgroundPlaybackAuditTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val output by lazy { File(context.getExternalFilesDir(null), "background-playback-audit").apply { mkdirs() } }
    private val phases = JSONArray()
    private val events = ConcurrentLinkedQueue<JSONObject>()
    private val underruns = AtomicInteger()
    private val errors = AtomicInteger()
    private val rebuffers = AtomicInteger()
    private var observing = false

    private fun <T> main(block: () -> T): T {
        var value: T? = null
        instrumentation.runOnMainSync { value = block() }
        @Suppress("UNCHECKED_CAST")
        return value as T
    }

    private fun shell(command: String): String = ParcelFileDescriptor.AutoCloseInputStream(
        instrumentation.uiAutomation.executeShellCommand(command)
    ).bufferedReader().use { it.readText() }

    private fun foreground() = main {
        context.startActivity(Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
    }

    private fun screenshot(name: String) {
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        File(output, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    private fun writeReport(status: String) {
        File(output, "results.json").writeText(JSONObject()
            .put("status", status).put("device", Build.FINGERPRINT)
            .put("sdk", Build.VERSION.SDK_INT).put("phases", phases)
            .put("events", JSONArray(events.toList())).put("underrunsTotal", underruns.get())
            .put("playerErrorsTotal", errors.get())
            .put("scope", "Generated PCM tone; native local + loopback HTTP; not Bluetooth, real Internet or physical OEM battery policy")
            .toString(2))
    }

    private fun observe(controller: MediaController, name: String, durationMs: Long, action: () -> Unit = {}) {
        val phase = JSONObject().put("name", name).put("startWallMs", System.currentTimeMillis())
        phases.put(phase)
        writeReport("running")
        val startingPosition = main { controller.currentPosition }
        val startUnderruns = underruns.get()
        val startErrors = errors.get()
        val startRebuffers = rebuffers.get()
        val samples = JSONArray()
        var lastPosition = startingPosition
        var lastProgressAt = SystemClock.elapsedRealtime()
        var longestStationaryMs = 0L
        var notPlayingSamples = 0
        val deadline = lastProgressAt + durationMs
        try {
            main { observing = true }
            action()
            do {
                val sample = main {
                    JSONObject().put("wallMs", System.currentTimeMillis())
                        .put("positionMs", controller.currentPosition).put("bufferedMs", controller.bufferedPosition)
                        .put("state", controller.playbackState).put("playing", controller.isPlaying)
                        .put("playWhenReady", controller.playWhenReady).put("suppression", controller.playbackSuppressionReason)
                        .put("errorCode", controller.playerError?.errorCode ?: 0)
                }
                samples.put(sample)
                val now = SystemClock.elapsedRealtime()
                val position = sample.getLong("positionMs")
                if (position > lastPosition + 40L) {
                    lastPosition = position
                    lastProgressAt = now
                } else longestStationaryMs = maxOf(longestStationaryMs, now - lastProgressAt)
                if (!sample.getBoolean("playing")) notPlayingSamples++
                SystemClock.sleep(100L)
            } while (SystemClock.elapsedRealtime() < deadline)
        } finally {
            main { observing = false }
            phase.put("endWallMs", System.currentTimeMillis()).put("samples", samples)
                .put("advanceMs", main { controller.currentPosition } - startingPosition)
                .put("longestStationaryMs", longestStationaryMs).put("notPlayingSamples", notPlayingSamples)
                .put("audioUnderruns", underruns.get() - startUnderruns)
                .put("playerErrors", errors.get() - startErrors).put("rebuffers", rebuffers.get() - startRebuffers)
            writeReport("running")
        }
        assertEquals("$name: unexpected pause/suppression", 0, notPlayingSamples)
        assertEquals("$name: player error", 0, errors.get() - startErrors)
        assertEquals("$name: rebuffer while switching apps", 0, rebuffers.get() - startRebuffers)
        assertTrue("$name: playhead stopped for ${longestStationaryMs}ms", longestStationaryMs < 750L)
        assertTrue("$name: insufficient playback progress", phase.getLong("advanceMs") >= durationMs - 750L)
    }

    @Test
    fun localAndHttpPlaybackWhileSwitchingAppsAndLockingScreen() {
        val prefs = DerbisPreferences(context)
        // This is a fresh CI emulator, never an attached user's phone or library.
        prefs.setOnboarded(setOf("pop"))
        val tone = File(context.cacheDir, "background-audit-tone.wav")
        createTone(tone)
        var controller: MediaController? = null
        var status = "failed"
        writeReport("launching")
        try {
            ActivityScenario.launch(MainActivity::class.java).use {
                SystemClock.sleep(3_000L)
                val connected = main {
                    MediaController.Builder(context, SessionToken(context, ComponentName(context, PlaybackService::class.java)))
                        .buildAsync()
                }.get(20, TimeUnit.SECONDS)
                controller = connected
                writeReport("connected")
                main {
                    connected.addListener(object : Player.Listener {
                        override fun onPlayerError(error: PlaybackException) {
                            errors.incrementAndGet()
                            events.add(JSONObject().put("type", "error").put("wallMs", System.currentTimeMillis())
                                .put("code", error.errorCode).put("message", error.message).put("stack", error.stackTraceToString()))
                        }
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            if (observing && playbackState == Player.STATE_BUFFERING) rebuffers.incrementAndGet()
                            events.add(JSONObject().put("type", "state").put("wallMs", System.currentTimeMillis()).put("state", playbackState))
                        }
                    })
                    requireNotNull(PlaybackService.activePlayer).addAnalyticsListener(object : AnalyticsListener {
                        override fun onAudioUnderrun(eventTime: AnalyticsListener.EventTime, bufferSize: Int, bufferSizeMs: Long, elapsedSinceLastFeedMs: Long) {
                            underruns.incrementAndGet()
                            events.add(JSONObject().put("type", "underrun").put("wallMs", System.currentTimeMillis())
                                .put("bufferMs", bufferSizeMs).put("elapsedSinceFeedMs", elapsedSinceLastFeedMs))
                        }
                    })
                }
                ToneServer(tone).use { server ->
                    listOf("local" to tone.toURI().toString(), "http" to server.url).forEach { (name, uri) ->
                        foreground()
                        val track = Track(
                            id = "background-audit-$name", title = "Background audio test tone", artist = "Derbis audit",
                            album = "Generated fixture", durationMs = 180_000L, streamUrl = uri, videoUrl = "",
                            thumbnailUrl = "", largeThumbnailUrl = "", source = if (name == "local") "Offline" else "Audit HTTP",
                            moodTags = emptySet(), energy = 50, vocal = 0, replayScore = 0, cacheScore = 0, accentStart = 0, accentEnd = 0
                        )
                        main {
                            PersistentQueueEngine.get(context).replace(listOf(track), 0, keepPlaybackModes = false, radioEnabled = false)
                            connected.setMediaItem(DerbisMediaItemFactory.build(track).buildUpon().setMimeType(MimeTypes.AUDIO_WAV).build())
                            connected.prepare()
                            connected.play()
                        }
                        val deadline = SystemClock.elapsedRealtime() + 30_000L
                        while (!main { connected.isPlaying } && SystemClock.elapsedRealtime() < deadline) SystemClock.sleep(100L)
                        assertTrue("$name fixture did not start: ${main { connected.playerError }}", main { connected.isPlaying })
                        SystemClock.sleep(2_000L)
                        observe(connected, "$name/foreground", 6_000L)
                        screenshot("$name-foreground")
                        observe(connected, "$name/settings-app", 20_000L) { shell("am start -W -a android.settings.SETTINGS") }
                        assertTrue("Settings app did not take foreground", shell("dumpsys activity activities").lineSequence()
                            .any { (it.contains("mResumedActivity") || it.contains("topResumedActivity")) && it.contains("com.android.settings") })
                        screenshot("$name-settings")
                        observe(connected, "$name/home", 8_000L) { shell("input keyevent KEYCODE_HOME") }
                        observe(connected, "$name/screen-off", 12_000L) { shell("input keyevent KEYCODE_SLEEP") }
                        shell("input keyevent KEYCODE_WAKEUP")
                        shell("wm dismiss-keyguard")
                        observe(connected, "$name/return-to-derbis", 6_000L) { foreground() }
                        main { connected.pause() }
                    }
                    assertTrue("HTTP fixture did not traverse the network stack", server.bytesSent > 0L)
                }
                checkTransientAudioFocus(connected)
            }
            status = "passed"
        } catch (failure: Throwable) {
            events.add(JSONObject().put("type", "audit-failure").put("stack", failure.stackTraceToString()))
            throw failure
        } finally {
            shell("input keyevent KEYCODE_WAKEUP")
            controller?.let { connected -> main { connected.pause(); connected.clearMediaItems(); connected.release() } }
            tone.delete()
            writeReport(status)
        }
    }

    private fun checkTransientAudioFocus(controller: MediaController) {
        foreground()
        main { controller.play() }
        val readyBy = SystemClock.elapsedRealtime() + 10_000L
        while (!main { controller.isPlaying } && SystemClock.elapsedRealtime() < readyBy) SystemClock.sleep(100L)
        assertTrue("Playback must be running before audio-focus probe", main { controller.isPlaying })
        val manager = context.getSystemService(AudioManager::class.java)
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setOnAudioFocusChangeListener { }.build()
        val phase = JSONObject().put("name", "intentional-transient-audio-focus").put("startWallMs", System.currentTimeMillis())
        phases.put(phase)
        try {
            val result = main { manager.requestAudioFocus(request) }
            phase.put("requestResult", result)
            assertEquals(AudioManager.AUDIOFOCUS_REQUEST_GRANTED, result)
            SystemClock.sleep(1_500L)
            phase.put("suppressedWhileOtherAudioOwnsFocus", !main { controller.isPlaying })
            assertTrue("Other audio should temporarily interrupt playback", !main { controller.isPlaying })
        } finally {
            main { manager.abandonAudioFocusRequest(request) }
            val deadline = SystemClock.elapsedRealtime() + 8_000L
            while (!main { controller.isPlaying } && SystemClock.elapsedRealtime() < deadline) SystemClock.sleep(100L)
            phase.put("resumedAfterFocusReturned", main { controller.isPlaying }).put("endWallMs", System.currentTimeMillis())
        }
        assertTrue("Playback did not resume after temporary audio focus returned", main { controller.isPlaying })
    }

    private fun createTone(file: File) {
        val rate = 48_000
        val frames = rate * 180
        val header = java.nio.ByteBuffer.allocate(44).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            .put("RIFF".toByteArray()).putInt(36 + frames * 2).put("WAVEfmt ".toByteArray())
            .putInt(16).putShort(1).putShort(1).putInt(rate).putInt(rate * 2).putShort(2).putShort(16)
            .put("data".toByteArray()).putInt(frames * 2).array()
        file.outputStream().buffered().use { out ->
            out.write(header)
            val oneSecond = java.nio.ByteBuffer.allocate(rate * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            repeat(rate) { index -> oneSecond.putShort((sin(2.0 * PI * 440.0 * index / rate) * 6_000).toInt().toShort()) }
            repeat(180) { out.write(oneSecond.array()) }
        }
    }

    /** Loopback HTTP with byte ranges, no YouTube credentials or third-party service involved. */
    private class ToneServer(private val file: File) : AutoCloseable {
        private val server = ServerSocket(0, 8, InetAddress.getByName("127.0.0.1"))
        private val workers = Executors.newCachedThreadPool()
        @Volatile var bytesSent = 0L
            private set
        val url = "http://127.0.0.1:${server.localPort}/tone.wav"
        private val acceptor = thread(isDaemon = true, name = "audio-audit-http") {
            while (!server.isClosed) {
                val socket = runCatching { server.accept() }.getOrNull() ?: break
                workers.execute {
                    runCatching {
                        socket.use {
                            val reader = it.getInputStream().bufferedReader()
                            reader.readLine() ?: return@use
                            var start = 0L
                            var end = file.length() - 1L
                            var ranged = false
                            while (true) {
                                val line = reader.readLine() ?: break
                                if (line.isEmpty()) break
                                if (line.startsWith("Range:", true)) {
                                    val range = line.substringAfter('=').trim().split('-')
                                    start = range[0].toLongOrNull() ?: 0L
                                    end = range.getOrNull(1)?.toLongOrNull()?.coerceAtMost(end) ?: end
                                    ranged = true
                                }
                            }
                            val out = it.getOutputStream().buffered()
                            val count = (end - start + 1L).coerceAtLeast(0L)
                            val headers = buildString {
                                append(if (ranged) "HTTP/1.1 206 Partial Content\r\n" else "HTTP/1.1 200 OK\r\n")
                                append("Content-Type: audio/wav\r\nAccept-Ranges: bytes\r\nContent-Length: $count\r\nConnection: close\r\n")
                                if (ranged) append("Content-Range: bytes $start-$end/${file.length()}\r\n")
                                append("\r\n")
                            }
                            out.write(headers.toByteArray())
                            RandomAccessFile(file, "r").use { input ->
                                input.seek(start)
                                val buffer = ByteArray(16_384)
                                var remaining = count
                                while (remaining > 0L) {
                                    val read = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                                    if (read <= 0) break
                                    out.write(buffer, 0, read)
                                    out.flush()
                                    remaining -= read
                                    bytesSent += read
                                    Thread.sleep(40L) // ~4x fixture bitrate: streamed, not a zero-latency file read.
                                }
                            }
                        }
                    }
                }
            }
        }
        override fun close() {
            server.close()
            workers.shutdownNow()
            acceptor.join(2_000L)
        }
    }
}
