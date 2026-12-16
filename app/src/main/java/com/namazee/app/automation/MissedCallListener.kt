package com.namazee.app.automation

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.namazee.app.data.Prefs
import com.namazee.app.data.db.AppDb
import com.namazee.app.data.db.MissedCall
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Best-effort missed-call detection from the dialer's own notification (no call-log permission needed).
 * Detection depends on the device's dialer app and is not guaranteed to be complete.
 */
class MissedCallListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val p = Prefs(this)
        if (!p.sessionActive) return
        val n = sbn.notification ?: return
        val channel = n.channelId.orEmpty().lowercase()
        val isMissed = n.category == Notification.CATEGORY_MISSED_CALL || channel.contains("missed")
        if (!isMissed) return
        val extras = n.extras
        val caller = (extras.getCharSequence(Notification.EXTRA_TITLE) ?: extras.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString()?.trim().orEmpty()
        val start = p.sessionStart
        val prayer = p.sessionPrayer
        CoroutineScope(Dispatchers.IO).launch {
            AppDb.get(applicationContext).calls().insert(
                MissedCall(caller = caller, timeMillis = sbn.postTime, prayer = prayer, sessionStart = start)
            )
        }
    }
}
