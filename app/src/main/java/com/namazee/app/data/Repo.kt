package com.namazee.app.data

import android.content.Context
import com.namazee.app.data.db.AppDb
import com.namazee.app.data.db.ScheduleItem
import com.namazee.app.data.remote.Api
import com.namazee.app.data.remote.CountryDto
import com.namazee.app.data.remote.DistrictDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException
import java.time.LocalDate
import java.time.ZoneId

class Repo(private val ctx: Context) {
    private val db = AppDb.get(ctx)
    private val prefs = Prefs(ctx)

    suspend fun countries(): Result<List<CountryDto>> = runCatching { Api.service.countries().data.orEmpty() }
    suspend fun districts(countryId: Int): Result<List<DistrictDto>> =
        runCatching { Api.service.districts(countryId).data.orEmpty() }

    /** Download and validate the central schedule. On any problem the existing cache is left untouched. */
    suspend fun syncCentral(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            doSyncCentral()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun doSyncCentral() {
        require(prefs.countryId > 0) { "No location selected" }
        val resp = Api.service.schedules(prefs.countryId, prefs.districtId.takeIf { it > 0 })
        check(resp.status != false) { "Server returned an error" }
        val items = mutableListOf<ScheduleItem>()
        for (s in resp.schedules.orEmpty()) {
            val start = s.startDate?.let { d -> runCatching { LocalDate.parse(d) }.getOrNull() } ?: continue
            val end = s.endDate?.let { d -> runCatching { LocalDate.parse(d) }.getOrNull() } ?: continue
            if (end.isBefore(start)) continue
            val tzRaw = s.timezone.orEmpty()
            val tz = if (tzRaw.isNotEmpty() && runCatching { ZoneId.of(tzRaw) }.isSuccess) tzRaw else ""
            for (p in s.prayers.orEmpty()) {
                val prayer = Prayer.fromApi(p.name) ?: continue
                val j = parseTime(p.jamaatTime) ?: continue
                val a = parseTime(p.silentStart) ?: continue
                val b = parseTime(p.silentEnd) ?: continue
                items += ScheduleItem(
                    "CENTRAL", if (s.level == "district") "district" else "country",
                    start.toString(), end.toString(), prayer.apiName, j, a, b, p.isActive != false, tz
                )
            }
        }
        check(items.isNotEmpty()) { "Server schedule empty or invalid" }
        db.schedule().replaceSource("CENTRAL", items)
        prefs.lastSync = System.currentTimeMillis()
        try { syncSettings() } catch (e: Exception) { /* ads/support settings are optional */ }
    }

    suspend fun syncSettings() {
        val d = Api.service.settings().data ?: return
        prefs.adEnabled = d["ads_enabled"] == "1"
        prefs.adHeadline = d["ad_headline"].orEmpty()
        prefs.adUrl = d["ad_url"].orEmpty()
        d["support_email"]?.takeIf { it.isNotBlank() }?.let { prefs.supportEmail = it }
    }

    /** First run: give the custom schedule the illustrative defaults from the specification. */
    suspend fun ensureCustomDefaults() = withContext(Dispatchers.IO) {
        if (db.schedule().count("CUSTOM") > 0) return@withContext
        fun t(h: Int, m: Int) = h * 60 + m
        val d = listOf(
            Triple(Prayer.FAJR, t(5, 45), t(5, 40) to t(6, 0)),
            Triple(Prayer.DHUHR, t(13, 30), t(13, 25) to t(13, 50)),
            Triple(Prayer.ASR, t(16, 15), t(16, 10) to t(16, 35)),
            Triple(Prayer.MAGHRIB, t(17, 20), t(17, 15) to t(17, 35)),
            Triple(Prayer.ISHA, t(19, 30), t(19, 25) to t(19, 50)),
            Triple(Prayer.JUMMAH, t(13, 15), t(13, 0) to t(14, 0))
        )
        db.schedule().insertAll(d.map { (p, j, r) ->
            ScheduleItem("CUSTOM", "custom", "2000-01-01", "2999-12-31", p.apiName, j, r.first, r.second, true, "")
        })
    }

    companion object {
        /** "HH:mm" or "HH:mm:ss" -> minutes after midnight, or null if invalid. */
        fun parseTime(s: String?): Int? {
            val m = Regex("""^(\d{1,2}):(\d{2})""").find(s?.trim().orEmpty()) ?: return null
            val h = m.groupValues[1].toInt(); val min = m.groupValues[2].toInt()
            return if (h in 0..23 && min in 0..59) h * 60 + min else null
        }
    }
}
