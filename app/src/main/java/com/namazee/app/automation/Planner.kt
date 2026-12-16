package com.namazee.app.automation

import android.content.Context
import com.namazee.app.data.Prayer
import com.namazee.app.data.Prefs
import com.namazee.app.data.db.AppDb
import com.namazee.app.data.db.ScheduleItem
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.Instant

/** Pure schedule logic: which silent sessions exist, honouring mode, switches, Friday/Jummah, date ranges. */
object Planner {
    data class Session(val prayer: Prayer, val startMs: Long, val endMs: Long)
    data class Row(val prayer: Prayer, val item: ScheduleItem)

    fun zoneOf(item: ScheduleItem): ZoneId =
        item.timezone.takeIf { it.isNotBlank() }?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: ZoneId.systemDefault()

    /** Items valid on [date]. District-level schedules win over country-level ones. */
    fun effective(items: List<ScheduleItem>, date: LocalDate): Map<Prayer, ScheduleItem> {
        val d = date.toString()
        val covering = items.filter { it.active && it.startDate <= d && d <= it.endDate }
        val district = covering.filter { it.level == "district" }
        val use = if (district.isNotEmpty()) district else covering
        val out = mutableMapOf<Prayer, ScheduleItem>()
        for (i in use.sortedBy { it.startDate }) Prayer.fromApi(i.prayer)?.let { out[it] = i }
        return out
    }

    /** Prayers to show/automate on [date] (Friday: Jummah replaces Dhuhr when enabled). Ignores user on/off switches. */
    fun rowsFor(eff: Map<Prayer, ScheduleItem>, date: LocalDate, useJummah: Boolean): List<Row> {
        val friday = date.dayOfWeek == DayOfWeek.FRIDAY
        val out = mutableListOf<Row>()
        for (p in Prayer.entries) {
            when {
                p == Prayer.JUMMAH -> if (friday && useJummah) (eff[Prayer.JUMMAH] ?: eff[Prayer.DHUHR])?.let { out += Row(p, it) }
                p == Prayer.DHUHR -> if (!(friday && useJummah)) eff[p]?.let { out += Row(p, it) }
                else -> eff[p]?.let { out += Row(p, it) }
            }
        }
        return out
    }

    private fun baseZone(items: List<ScheduleItem>): ZoneId = items.firstOrNull()?.let { zoneOf(it) } ?: ZoneId.systemDefault()

    suspend fun items(ctx: Context): List<ScheduleItem> = AppDb.get(ctx).schedule().bySource(Prefs(ctx).mode)

    /** Today's rows (for display). Empty list = no valid schedule for today. */
    suspend fun todayRows(ctx: Context): List<Row> {
        val p = Prefs(ctx); val items = items(ctx)
        val today = LocalDate.now(baseZone(items))
        return rowsFor(effective(items, today), today, p.useJummah)
    }

    /** Silent sessions intersecting [fromMs, toMs], only for prayers switched on. Handles midnight-crossing. */
    suspend fun sessions(ctx: Context, fromMs: Long, toMs: Long): List<Session> {
        val p = Prefs(ctx); val items = items(ctx)
        if (items.isEmpty()) return emptyList()
        val zone = baseZone(items)
        var d = Instant.ofEpochMilli(fromMs).atZone(zone).toLocalDate().minusDays(1)
        val last = Instant.ofEpochMilli(toMs).atZone(zone).toLocalDate().plusDays(1)
        val out = mutableListOf<Session>()
        while (!d.isAfter(last)) {
            for (row in rowsFor(effective(items, d), d, p.useJummah)) {
                if (!p.isEnabled(row.prayer)) continue
                val z = zoneOf(row.item)
                val base = d.atStartOfDay(z)
                val s = base.plusMinutes(row.item.silentStart.toLong()).toInstant().toEpochMilli()
                var e = base.plusMinutes(row.item.silentEnd.toLong()).toInstant().toEpochMilli()
                if (e <= s) e += 24 * 3600_000L
                if (e > fromMs && s < toMs) out += Session(row.prayer, s, e)
            }
            d = d.plusDays(1)
        }
        return out.sortedBy { it.startMs }
    }
}
