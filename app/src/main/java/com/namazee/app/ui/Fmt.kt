package com.namazee.app.ui

import android.content.Context
import com.namazee.app.data.Prefs
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Fmt {
    private fun pattern(c: Context) = if (Prefs(c).timeFormat == "24") "HH:mm" else "hh:mm a"

    fun minutes(c: Context, m: Int): String =
        LocalTime.of(m / 60, m % 60).format(DateTimeFormatter.ofPattern(pattern(c), Locale.getDefault()))

    fun millis(c: Context, ms: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(ms).atZone(zone).format(DateTimeFormatter.ofPattern(pattern(c), Locale.getDefault()))

    fun countdown(ms: Long): String {
        val s = (ms.coerceAtLeast(0)) / 1000
        return String.format(Locale.getDefault(), "%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60)
    }
}
