package com.namazee.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.preference.PreferenceManager

/** All user settings and automation state live on the device (no account, no server-side user data). */
class Prefs(ctx: Context) {
    val sp: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(ctx.applicationContext)

    private fun s(k: String, d: String) = sp.getString(k, d) ?: d

    // ---- user settings (keys match res/xml/preferences.xml) ----
    var setupDone: Boolean get() = sp.getBoolean("setup_done", false); set(v) = sp.edit { putBoolean("setup_done", v) }
    var automation: Boolean get() = sp.getBoolean("automation_enabled", true); set(v) = sp.edit { putBoolean("automation_enabled", v) }
    var mode: String get() = s("schedule_mode", "CENTRAL"); set(v) = sp.edit { putString("schedule_mode", v) }
    val duringMode get() = s("during_mode", "silent")
    val afterMode get() = s("after_mode", "previous")
    val missedReminder get() = sp.getBoolean("missed_reminder", true)
    val language get() = s("language", "en")
    val theme get() = s("theme", "system")
    val timeFormat get() = s("time_format", "12")
    var useJummah: Boolean get() = sp.getBoolean("use_jummah", true); set(v) = sp.edit { putBoolean("use_jummah", v) }

    fun isEnabled(p: Prayer) = sp.getBoolean("enabled_${p.name}", true)
    fun setEnabled(p: Prayer, v: Boolean) = sp.edit { putBoolean("enabled_${p.name}", v) }

    // ---- location ----
    var countryId: Int get() = sp.getInt("country_id", 0); set(v) = sp.edit { putInt("country_id", v) }
    var districtId: Int get() = sp.getInt("district_id", 0); set(v) = sp.edit { putInt("district_id", v) }
    var countryName: String get() = s("country_name", ""); set(v) = sp.edit { putString("country_name", v) }
    var districtName: String get() = s("district_name", ""); set(v) = sp.edit { putString("district_name", v) }
    var lastSync: Long get() = sp.getLong("last_sync", 0); set(v) = sp.edit { putLong("last_sync", v) }

    // ---- server-provided settings (ads / support) ----
    var adEnabled: Boolean get() = sp.getBoolean("ad_enabled", false); set(v) = sp.edit { putBoolean("ad_enabled", v) }
    var adHeadline: String get() = s("ad_headline", ""); set(v) = sp.edit { putString("ad_headline", v) }
    var adUrl: String get() = s("ad_url", ""); set(v) = sp.edit { putString("ad_url", v) }
    var supportEmail: String get() = s("support_email", "support@your-domain.com"); set(v) = sp.edit { putString("support_email", v) }

    // ---- automation session state ----
    var sessionActive: Boolean get() = sp.getBoolean("s_active", false); set(v) = sp.edit { putBoolean("s_active", v) }
    var sessionStart: Long get() = sp.getLong("s_start", 0); set(v) = sp.edit { putLong("s_start", v) }
    var sessionPrayer: String get() = s("s_prayer", ""); set(v) = sp.edit { putString("s_prayer", v) }
    var prevRinger: Int get() = sp.getInt("s_prev_ringer", 2); set(v) = sp.edit { putInt("s_prev_ringer", v) }
    var prevFilter: Int get() = sp.getInt("s_prev_filter", 1); set(v) = sp.edit { putInt("s_prev_filter", v) }
    var appliedRinger: Int get() = sp.getInt("s_applied_ringer", -1); set(v) = sp.edit { putInt("s_applied_ringer", v) }
    var appliedFilter: Int get() = sp.getInt("s_applied_filter", -1); set(v) = sp.edit { putInt("s_applied_filter", v) }
    var testEnd: Long get() = sp.getLong("test_end", 0); set(v) = sp.edit { putLong("test_end", v) }
}
