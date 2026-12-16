package com.namazee.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.namazee.app.R
import com.namazee.app.automation.Perms
import com.namazee.app.automation.Planner
import com.namazee.app.data.Prayer
import com.namazee.app.data.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PrayerRowUi(val prayer: Prayer, val jamaat: String, val times: String, val enabled: Boolean)
data class HomeUi(
    val location: String,
    val automation: Boolean,
    val rows: List<PrayerRowUi>,
    val labelRes: Int,
    val nextPrayer: String,
    val targetMs: Long,          // 0 = nothing to count down to
    val times: String,
    val warningRes: Int?
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val _ui = MutableLiveData<HomeUi>()
    val ui: LiveData<HomeUi> = _ui

    fun refresh() = viewModelScope.launch {
        val ctx = getApplication<Application>()
        val ui = withContext(Dispatchers.IO) {
            val p = Prefs(ctx)
            val rows = Planner.todayRows(ctx)
            val now = System.currentTimeMillis()
            val sessions = Planner.sessions(ctx, now, now + 3 * 24 * 3600_000L)
            val current = sessions.firstOrNull { it.startMs <= now && now < it.endMs }
            val next = sessions.firstOrNull { it.startMs > now }

            var label = R.string.home_next_jamaat; var name = ctx.getString(R.string.home_none); var target = 0L; var times = ""
            if (!p.automation) { name = ctx.getString(R.string.home_off) }
            else if (current != null) {
                label = R.string.home_ends_in; name = ctx.getString(current.prayer.label); target = current.endMs
                times = ctx.getString(R.string.home_times, Fmt.millis(ctx, current.startMs), Fmt.millis(ctx, current.endMs))
            } else if (next != null) {
                label = R.string.home_starts_in; name = ctx.getString(next.prayer.label); target = next.startMs
                times = ctx.getString(R.string.home_times, Fmt.millis(ctx, next.startMs), Fmt.millis(ctx, next.endMs))
            }
            val warning = when {
                !Perms.dnd(ctx) -> R.string.warn_dnd
                !Perms.exactAlarm(ctx) -> R.string.warn_alarm
                rows.isEmpty() -> R.string.warn_schedule
                !Perms.notifications(ctx) -> R.string.warn_notif
                else -> null
            }
            val loc = if (p.mode == "CUSTOM" || p.countryName.isBlank()) ctx.getString(R.string.home_location_none)
                      else listOf(p.districtName, p.countryName).filter { it.isNotBlank() }.joinToString(", ")
            HomeUi(loc, p.automation,
                rows.map { PrayerRowUi(it.prayer, Fmt.minutes(ctx, it.item.jamaat),
                    ctx.getString(R.string.home_times, Fmt.minutes(ctx, it.item.silentStart), Fmt.minutes(ctx, it.item.silentEnd)),
                    p.isEnabled(it.prayer)) },
                label, name, target, times, warning)
        }
        _ui.value = ui
    }
}
