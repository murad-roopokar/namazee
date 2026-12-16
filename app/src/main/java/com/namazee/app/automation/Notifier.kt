package com.namazee.app.automation

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.namazee.app.R
import com.namazee.app.ui.MainActivity

object Notifier {
    private const val CH_SUMMARY = "summary"
    private const val CH_WARN = "warning"

    private fun ensureChannels(c: Context) {
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CH_SUMMARY, c.getString(R.string.notif_channel_summary), NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(NotificationChannel(CH_WARN, c.getString(R.string.notif_channel_warning), NotificationManager.IMPORTANCE_DEFAULT))
    }

    private fun post(c: Context, id: Int, channel: String, text: String, openCalls: Boolean) {
        if (Build_SDK_33() && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        ensureChannels(c)
        val open = Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (openCalls) open.putExtra(MainActivity.EXTRA_TAB, "calls")
        val pi = PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(c, channel)
            .setSmallIcon(R.drawable.ic_call)
            .setContentTitle(c.getString(R.string.app_name))
            .setContentText(text).setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi).setAutoCancel(true).build()
        try { NotificationManagerCompat.from(c).notify(id, n) } catch (_: SecurityException) {}
    }

    private fun Build_SDK_33() = android.os.Build.VERSION.SDK_INT >= 33

    fun missedSummary(c: Context, count: Int, prayerLabel: String) =
        post(c, 1001, CH_SUMMARY, c.resources.getQuantityString(R.plurals.missed_summary, count, count, prayerLabel), true)

    fun dndWarning(c: Context) = post(c, 1002, CH_WARN, c.getString(R.string.notif_warning_dnd), false)
}
