package com.namazee.app.automation

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.namazee.app.data.Prayer
import com.namazee.app.data.Prefs
import com.namazee.app.data.db.AppDb
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The single place that decides "should the phone be silent right now?".
 * Every trigger (alarm, boot, time change, switch toggle, worker) simply calls [sync]:
 *   1. compute the sessions around now from the local cache (works offline)
 *   2. start or end the silent state if it differs from what is desired
 *   3. set ONE exact alarm for the next boundary
 * This makes overlapping sessions, midnight crossing, reboot recovery and timezone changes fall out naturally.
 */
object Engine {
    private val lock = Mutex()
    private const val DAY = 24 * 3600_000L
    const val ACTION_SYNC = "com.namazee.app.SYNC"

    fun syncAsync(ctx: Context) {
        val app = ctx.applicationContext
        CoroutineScope(Dispatchers.IO).launch { sync(app) }
    }

    suspend fun sync(ctx: Context) = lock.withLock {
        val c = ctx.applicationContext
        val p = Prefs(c)
        val now = System.currentTimeMillis()
        val ready = p.setupDone && p.automation
        val sessions = if (ready) Planner.sessions(c, now - DAY, now + 3 * DAY) else emptyList()
        val testActive = p.testEnd > now
        val current = sessions.filter { it.startMs <= now && now < it.endMs }
        val shouldBeSilent = current.isNotEmpty() || testActive

        if (shouldBeSilent && !p.sessionActive) {
            val sound = SoundController(c)
            if (sound.begin(p, p.duringMode)) {
                p.sessionActive = true
                p.sessionStart = now
                p.sessionPrayer = current.firstOrNull()?.prayer?.name ?: "TEST"
            } else Notifier.dndWarning(c)
        } else if (!shouldBeSilent && p.sessionActive) {
            endSession(c, p)
        }

        val next = (sessions.flatMap { listOf(it.startMs, it.endMs) } + p.testEnd)
            .filter { it > now }.minOrNull()
        if (ready || p.sessionActive) setAlarm(c, (next ?: (now + 6 * 3600_000L)).coerceAtMost(now + 12 * 3600_000L))
        else cancelAlarm(c)
    }

    private suspend fun endSession(c: Context, p: Prefs) {
        SoundController(c).end(p, p.afterMode)
        val start = p.sessionStart
        val prayer = p.sessionPrayer
        p.sessionActive = false
        p.testEnd = 0
        val count = AppDb.get(c).calls().countForSession(start)
        if (count > 0 && p.missedReminder) Notifier.missedSummary(c, count, prayerLabel(c, prayer))
    }

    fun prayerLabel(c: Context, name: String): String =
        Prayer.entries.firstOrNull { it.name == name }?.let { c.getString(it.label) } ?: c.getString(com.namazee.app.R.string.pref_test)

    private fun pending(c: Context) = PendingIntent.getBroadcast(
        c, 7, Intent(c, AlarmReceiver::class.java).setAction(ACTION_SYNC),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun setAlarm(c: Context, atMs: Long) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val t = atMs + 300 // tiny slack so "now >= start" holds when the alarm fires
        try {
            if (Perms.exactAlarm(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pending(c))
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pending(c))
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pending(c))
        }
    }

    private fun cancelAlarm(c: Context) =
        (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending(c))
}
