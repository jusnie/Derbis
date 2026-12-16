package com.yasuda.derbis.ui.player

import org.junit.Assert.*
import org.junit.Test

class YouTubeMusicSeekGeometryTest {
    @Test fun `tap coordinates account for reference track insets`() {
        assertEquals(0f, youTubeSeekFraction(24f, 390f, 24f), 0f)
        assertEquals(0.5f, youTubeSeekFraction(195f, 390f, 24f), 0f)
        assertEquals(1f, youTubeSeekFraction(366f, 390f, 24f), 0f)
        assertEquals(0f, youTubeSeekFraction(-100f, 390f, 24f), 0f)
        assertEquals(1f, youTubeSeekFraction(500f, 390f, 24f), 0f)
    }
    @Test fun `paint and gesture functions are inverse at every percentage`() {
        for (width in listOf(240f, 320f, 390f, 411.43f, 640f)) {
            for (percent in 0..100) {
                val fraction = percent / 100f
                val x = youTubeSeekThumbX(fraction, width, 24f)
                assertEquals(fraction, youTubeSeekFraction(x, width, 24f), 0.000001f)
            }
        }
    }
    @Test fun `track endpoint cannot extend beyond the thumb centre`() {
        for (width in listOf(240f, 390f, 640f)) {
            assertEquals(24f, youTubeSeekThumbX(0f, width, 24f), 0f)
            assertEquals(width / 2f, youTubeSeekThumbX(0.5f, width, 24f), 0f)
            assertEquals(width - 24f, youTubeSeekThumbX(1f, width, 24f), 0f)
        }
    }
    @Test fun `invalid or too narrow geometry is deterministic and finite`() {
        for (bad in listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY)) {
            assertEquals(0f, youTubeSeekFraction(20f, bad, 24f), 0f)
            assertEquals(0f, youTubeSeekThumbX(0.5f, bad, 24f), 0f)
        }
        assertEquals(0f, youTubeSeekFraction(Float.NaN, 390f, 24f), 0f)
        assertEquals(0f, youTubeSeekFraction(5f, 10f, 24f), 0f)
        assertEquals(5f, youTubeSeekThumbX(1f, 10f, 24f), 0f)
        assertEquals(24f, youTubeSeekThumbX(Float.NaN, 390f, 24f), 0f)
    }
    @Test fun `duration clamping and long running streams cannot overflow`() {
        assertEquals(0f, youTubeSeekProgress(10L, 0L), 0f)
        assertEquals(0f, youTubeSeekProgress(-10L, 100L), 0f)
        assertEquals(1f, youTubeSeekProgress(200L, 100L), 0f)
        assertEquals(0.5f, youTubeSeekProgress(50L, 100L), 0f)
        assertEquals(1f, youTubeSeekProgress(Long.MAX_VALUE, Long.MAX_VALUE), 0f)
    }
}
