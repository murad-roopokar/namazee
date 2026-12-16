package com.namazee.app.data

import androidx.annotation.StringRes
import com.namazee.app.R

enum class Prayer(val apiName: String, @StringRes val label: Int) {
    FAJR("Fajr", R.string.prayer_fajr),
    DHUHR("Dhuhr", R.string.prayer_dhuhr),
    ASR("Asr", R.string.prayer_asr),
    MAGHRIB("Maghrib", R.string.prayer_maghrib),
    ISHA("Isha", R.string.prayer_isha),
    JUMMAH("Jummah", R.string.prayer_jummah);

    companion object {
        fun fromApi(name: String?): Prayer? = entries.firstOrNull { it.apiName.equals(name, ignoreCase = true) }
    }
}
