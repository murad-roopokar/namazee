package com.namazee.app.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import com.namazee.app.NamazeeApp
import com.namazee.app.R
import com.namazee.app.automation.Engine
import com.namazee.app.automation.Perms
import com.namazee.app.data.Prefs
import com.namazee.app.data.Repo
import com.namazee.app.databinding.ActivitySettingsBinding
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val b = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(b.root)
        setSupportActionBar(b.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        title = getString(R.string.settings_title)
        if (savedInstanceState == null)
            supportFragmentManager.beginTransaction().replace(R.id.settingsContainer, SettingsFragment()).commit()
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }

    class SettingsFragment : PreferenceFragmentCompat() {
        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            setPreferencesFromResource(R.xml.preferences, rootKey)
            val ctx = requireContext(); val p = Prefs(ctx)

            fun updateLocationSummary() {
                findPreference<Preference>("pref_location")?.summary =
                    listOf(p.districtName, p.countryName).filter { it.isNotBlank() }.joinToString(", ").ifBlank { getString(R.string.home_location_none) }
            }
            updateLocationSummary()

            findPreference<Preference>("pref_location")?.setOnPreferenceClickListener { startActivity(setupIntent()); true }
            findPreference<Preference>("pref_permissions")?.setOnPreferenceClickListener { startActivity(setupIntent()); true }
            findPreference<Preference>("pref_about")?.setOnPreferenceClickListener { startActivity(Intent(ctx, AboutActivity::class.java)); true }

            findPreference<Preference>("pref_sync")?.setOnPreferenceClickListener {
                Toast.makeText(ctx, R.string.syncing, Toast.LENGTH_SHORT).show()
                lifecycleScope.launch {
                    val ok = Repo(ctx).syncCentral().isSuccess
                    Engine.sync(ctx)
                    Toast.makeText(ctx, if (ok) R.string.sync_ok else R.string.sync_fail, Toast.LENGTH_LONG).show()
                }
                true
            }
            findPreference<Preference>("pref_test")?.setOnPreferenceClickListener {
                if (!Perms.dnd(ctx)) Toast.makeText(ctx, R.string.test_need_dnd, Toast.LENGTH_LONG).show()
                else {
                    p.testEnd = System.currentTimeMillis() + 60_000
                    Engine.syncAsync(ctx)
                    Toast.makeText(ctx, R.string.test_started, Toast.LENGTH_LONG).show()
                }
                true
            }
            findPreference<Preference>("language")?.setOnPreferenceChangeListener { _, v -> NamazeeApp.applyLanguage(v as String); true }
            findPreference<Preference>("theme")?.setOnPreferenceChangeListener { _, v -> NamazeeApp.applyTheme(v as String); true }
            // Anything that changes automation behaviour re-evaluates the engine after the value is stored.
            for (k in listOf("automation_enabled", "schedule_mode", "during_mode", "after_mode"))
                findPreference<Preference>(k)?.setOnPreferenceChangeListener { _, _ ->
                    view?.post { Engine.syncAsync(ctx) }; true
                }
        }

        override fun onResume() {
            super.onResume()
            val p = Prefs(requireContext())
            findPreference<Preference>("pref_location")?.summary =
                listOf(p.districtName, p.countryName).filter { it.isNotBlank() }.joinToString(", ").ifBlank { getString(R.string.home_location_none) }
        }

        private fun setupIntent() = Intent(requireContext(), SetupActivity::class.java).putExtra("edit", true)
    }
}
