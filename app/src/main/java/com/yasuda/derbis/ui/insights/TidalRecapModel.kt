package com.yasuda.derbis.ui.insights

import com.yasuda.derbis.domain.ListeningInsightsActivityPoint
import java.time.Instant
import java.time.ZoneId

internal data class TidalRecapMonth(val month: Int, val plays: Long?, val listenedMs: Long?, val future: Boolean)

/** Pure calendar aggregation. Missing records are not proof that a month had zero listening. */
internal object TidalRecapModel {
    fun months(year: Int, daily: List<ListeningInsightsActivityPoint>, nowMs: Long, zone: ZoneId): List<TidalRecapMonth> {
        val now = Instant.ofEpochMilli(nowMs).atZone(zone)
        val recorded = daily.filter { it.epochMs in 1..nowMs && (it.listenedMs > 0L || it.plays > 0) }
            .filter { Instant.ofEpochMilli(it.epochMs).atZone(zone).year == year }
            .groupBy { Instant.ofEpochMilli(it.epochMs).atZone(zone).monthValue }
        return (1..12).map { month ->
            val future = year > now.year || (year == now.year && month > now.monthValue)
            val points = recorded[month].takeUnless { future }
            TidalRecapMonth(month,
                points?.sumOf { it.plays.coerceAtLeast(0).toLong() },
                points?.sumOf { it.listenedMs.coerceAtLeast(0L) }, future)
        }
    }
}

/** New copy has explicit English fallback; existing metric/ranking labels use DerbisStrings. */
internal data class TidalRecapCopy(
    val recap: String = "Recap", val receipt: String = "Receipt", val soFar: String = "SO FAR",
    val watch: String = "Watch your year", val share: String = "Share summary",
    val months: String = "Month by month", val retry: String = "Try again",
    val note: String = "Based on listening saved on this device. A dash means no recorded activity, not zero listening.",
    val future: String = "Not yet", val missing: String = "No recorded activity",
    val empty: String = "No listening recorded for this year yet.",
    val summary: String = "Your year, on one card", val record: String = "LOCAL LISTENING / DERBIS",
) {
    companion object {
        fun forCode(code: String): TidalRecapCopy = if (code.substringBefore('-') == "fil") TidalRecapCopy(
            recap = "Recap", receipt = "Resibo", soFar = "SA NGAYON", watch = "Panoorin ang taon mo",
            share = "Ibahagi ang buod", months = "Bawat buwan", retry = "Subukan muli",
            note = "Batay sa pakikinig na naka-save sa device na ito. Ang gitling ay walang naitalang aktibidad, hindi serong pakikinig.",
            future = "Hindi pa", missing = "Walang naitalang aktibidad",
            empty = "Wala pang naitalang pakikinig para sa taong ito.", summary = "Ang taon mo sa isang card",
            record = "LOKAL NA PAKIKINIG / DERBIS",
        ) else TidalRecapCopy()
    }
}
