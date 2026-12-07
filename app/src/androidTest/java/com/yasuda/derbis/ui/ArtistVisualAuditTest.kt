package com.yasuda.derbis.ui

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ArtistVisualAuditTest {
    @Test
    fun captureLiveArtistPage() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val directory = File(instrumentation.targetContext.getExternalFilesDir(null), "artist-audit").apply { mkdirs() }
        fun capture(name: String) {
            val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
            File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
        val intent = Intent(instrumentation.targetContext, ArtistAuditActivity::class.java)
            .putExtra("visualAudit", true)
        ActivityScenario.launch<ArtistAuditActivity>(intent).use {
            val deadline = SystemClock.elapsedRealtime() + 180_000
            while ((!ArtistAuditActivity.catalogReady || !ArtistAuditActivity.tracksReady) &&
                ArtistAuditActivity.failure == null && SystemClock.elapsedRealtime() < deadline) {
                SystemClock.sleep(500)
            }
            // Artwork decodes asynchronously after the real catalog and album tracks arrive.
            SystemClock.sleep(8_000)
            capture("01-artist-top")
            assertTrue("Live catalog failed: ${ArtistAuditActivity.failure}", ArtistAuditActivity.catalogReady)
            assertTrue("Live album tracks unavailable; screenshot is not a populated reference", ArtistAuditActivity.tracksReady)
            val width = instrumentation.targetContext.resources.displayMetrics.widthPixels
            val height = instrumentation.targetContext.resources.displayMetrics.heightPixels
            instrumentation.uiAutomation.executeShellCommand("input swipe ${width / 2} ${height * 3 / 4} ${width / 2} ${height / 4} 500").close()
            SystemClock.sleep(2_000)
            capture("02-artist-tracks")
        }
    }
}
