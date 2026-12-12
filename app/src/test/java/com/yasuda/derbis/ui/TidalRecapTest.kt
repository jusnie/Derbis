package com.yasuda.derbis.ui

import com.yasuda.derbis.domain.ListeningInsightsRanges
import com.yasuda.derbis.domain.ListeningInsightsActivityPoint
import com.yasuda.derbis.ui.insights.TidalRecapModel
import com.yasuda.derbis.ui.insights.TidalRecapCopy
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.ZoneId

class TidalRecapTest {
    private val zone = ZoneId.of("Asia/Manila")
    private fun ms(value: String) = Instant.parse(value).toEpochMilli()
    private fun point(value: String, plays: Int = 2) = ListeningInsightsActivityPoint(ms(value), 120_000L, plays)
    private val now = ms("2026-10-30T12:00:00Z")

    @Test fun missingAndFutureAreDifferentAndNeverInventedZeros() {
        val months = TidalRecapModel.months(2026, emptyList(), now, zone)
        assertEquals(12, months.size)
        assertNull(months[0].plays)
        assertFalse(months[9].future)
        assertTrue(months[10].future)
        assertTrue(months.all { it.plays == null })
    }
    @Test fun localMonthBoundaryNeverUsesWeekBuckets() {
        val months = TidalRecapModel.months(2026, listOf(
            point("2026-01-31T15:59:59Z", 3), point("2026-01-31T16:00:00Z", 5),
            point("2026-02-15T00:00:00Z", 7)), now, zone)
        assertEquals(3L, months[0].plays)
        assertEquals(12L, months[1].plays)
        assertEquals(240_000L, months[1].listenedMs)
    }
    @Test fun filtersOtherYearsAndFutureRecords() {
        val months = TidalRecapModel.months(2026, listOf(
            point("2025-12-31T15:59:59Z", 50), point("2025-12-31T16:00:00Z", 3),
            point("2026-11-01T00:00:00Z", 50)), now, zone)
        assertEquals(3L, months[0].plays)
        assertNull(months[10].plays)
        assertEquals(3L, months.mapNotNull { it.plays }.sum())
    }
    @Test fun pastYearHasNoFutureMonthsAndSumsDoNotOverflowInt() {
        val months = TidalRecapModel.months(2025, listOf(
            point("2025-03-01T00:00:00Z", Int.MAX_VALUE), point("2025-03-02T00:00:00Z", Int.MAX_VALUE)), now, zone)
        assertEquals(4_294_967_294L, months[2].plays)
        assertTrue(months.none { it.future })
    }
    @Test fun selectedYearShareRangeIsCalendarYearNotRollingHalfYear() {
        val range = ListeningInsightsRanges.year(2025, now, zone)
        assertEquals(ms("2024-12-31T16:00:00Z"), range.fromMs)
        assertEquals(ms("2025-12-31T16:00:00Z"), range.toMs)
        val ytd = ListeningInsightsRanges.year(2026, now, zone)
        assertEquals(ms("2025-12-31T16:00:00Z"), ytd.fromMs)
        assertEquals(now + 1L, ytd.toMs)
    }
    @Test fun invalidNegativeCountsDoNotGenerateNegativeBars() {
        val months = TidalRecapModel.months(2026, listOf(point("2026-01-01T00:00:00Z", -10)), now, zone)
        assertEquals(0L, months[0].plays)
    }
    @Test fun newCopyHasNonblankFallbackAndFilipino() {
        assertEquals("Share summary", TidalRecapCopy.forCode("zz").share)
        assertEquals("Ibahagi ang buod", TidalRecapCopy.forCode("fil-PH").share)
    }
    @Test fun productionEntryAndOverlayAreBothTidalGated() {
        val source = read("ui/insights/ListeningInsightsScreen.kt")
        assertTrue(source.contains("if (DerbisIsTidal) tidalRecapVisible = true else wrappedVisible = true"))
        assertTrue(source.contains("if (tidalRecapVisible && DerbisIsTidal)"))
        assertTrue(source.contains("if (DerbisIsTidal) {\n        TidalListeningShareEntries"))
        assertTrue(source.contains("includePartialYears = DerbisIsTidal"))
        assertTrue(source.contains("onOpenRecap = if (DerbisIsTidal) openYearRecap else onOpenRecap"))
        assertTrue(source.contains("if (DerbisIsTidal) item(key = \"tidal-share-entries\")"))
        val vm = read("ui/insights/ListeningInsightsViewModel.kt")
        assertTrue(vm.contains("wrappedIncludesPartialYears == includePartialYears"))
        assertTrue(vm.contains("!forceRefresh"))
    }
    @Test fun retainsYearSpecificShareAndExistingReceiptStyleDefaults() {
        val source = read("ui/insights/ListeningReceiptSheet.kt")
        assertTrue(source.contains("recapYear?.toString()"))
        assertTrue(source.contains("ListeningInsightsRanges.year(it,"))
        assertTrue(source.contains("if (recapYear == null) InsightsPeriodSelector"))
        assertTrue(source.contains("initialStyle: ListeningReceiptStyle = ListeningReceiptStyle.Aurora"))
        assertTrue(source.contains("monochrome = recapYear != null"))
        assertTrue(read("ui/insights/ListeningReceiptCard.kt").contains("if (palette.monochrome)"))
        assertTrue(read("data/ListeningInsightsRepository.kt").contains("yearlyDailyActivity = if (includeWrappedDetail) days else emptyList()"))
    }
    private fun read(relative: String): String = listOf(
        File("src/main/java/com/yasuda/derbis/$relative"), File("app/src/main/java/com/yasuda/derbis/$relative")
    ).first { it.exists() }.readText()
}
