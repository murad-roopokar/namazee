package com.namazee.app.automation

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import com.namazee.app.data.Prefs

/** Wraps AudioManager + NotificationManager. Every call is guarded: a revoked permission must never crash the app. */
class SoundController(ctx: Context) {
    private val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun canControl() = nm.isNotificationPolicyAccessGranted

    /** Remember the user's current profile, then apply [during] (silent | vibrate | dnd). */
    fun begin(p: Prefs, during: String): Boolean {
        if (!canControl()) return false
        p.prevRinger = audio.ringerMode
        p.prevFilter = nm.currentInterruptionFilter
        try {
            when (during) {
                "vibrate" -> audio.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                // ALARMS keeps real alarm clocks (e.g. a Fajr alarm) audible while calls/notifications are muted.
                "dnd" -> nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
                else -> audio.ringerMode = AudioManager.RINGER_MODE_SILENT
            }
        } catch (_: SecurityException) { return false }
        p.appliedRinger = audio.ringerMode
        p.appliedFilter = nm.currentInterruptionFilter
        return true
    }

    /** Restore sound. Anything the user changed manually during the session is left alone. */
    fun end(p: Prefs, after: String) {
        val loud = after == "loud"
        val ringerUntouched = audio.ringerMode == p.appliedRinger
        val filterUntouched = nm.currentInterruptionFilter == p.appliedFilter
        try {
            if (filterUntouched && p.appliedFilter != p.prevFilter && canControl()) {
                val target = if (loud || p.prevFilter == NotificationManager.INTERRUPTION_FILTER_UNKNOWN)
                    NotificationManager.INTERRUPTION_FILTER_ALL else p.prevFilter
                nm.setInterruptionFilter(target)
            }
            if (ringerUntouched) {
                audio.ringerMode = if (loud) AudioManager.RINGER_MODE_NORMAL else p.prevRinger
            }
        } catch (_: SecurityException) { /* permission revoked mid-session; nothing more we can do */ }
    }
}
