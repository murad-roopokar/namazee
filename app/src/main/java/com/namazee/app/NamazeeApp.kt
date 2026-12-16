package com.namazee.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.namazee.app.automation.Engine
import com.namazee.app.automation.Work
import com.namazee.app.data.Prefs
import com.namazee.app.data.Repo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NamazeeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val p = Prefs(this)
        applyTheme(p.theme)
        applyLanguage(p.language)
        Work.schedule(this)
        CoroutineScope(Dispatchers.IO).launch {
            Repo(this@NamazeeApp).ensureCustomDefaults()
            Engine.sync(this@NamazeeApp)
        }
    }

    companion object {
        fun applyTheme(v: String) = AppCompatDelegate.setDefaultNightMode(
            when (v) { "light" -> AppCompatDelegate.MODE_NIGHT_NO; "dark" -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM }
        )
        fun applyLanguage(tag: String) {
            if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != tag)
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
        }
    }
}
