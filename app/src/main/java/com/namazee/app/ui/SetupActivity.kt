package com.namazee.app.ui

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.namazee.app.R
import com.namazee.app.automation.Engine
import com.namazee.app.automation.Perms
import com.namazee.app.data.Prefs
import com.namazee.app.data.Repo
import com.namazee.app.data.remote.CountryDto
import com.namazee.app.data.remote.DistrictDto
import com.namazee.app.databinding.ActivitySetupBinding
import com.namazee.app.databinding.RowPermissionBinding
import kotlinx.coroutines.launch

class SetupActivity : AppCompatActivity() {
    private lateinit var b: ActivitySetupBinding
    private lateinit var prefs: Prefs
    private lateinit var repo: Repo
    private var countries: List<CountryDto> = emptyList()
    private var districts: List<DistrictDto> = emptyList()
    private var country: CountryDto? = null
    private var district: DistrictDto? = null
    private val editMode get() = intent.getBooleanExtra("edit", false)

    private val notifLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { refreshPerms() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivitySetupBinding.inflate(layoutInflater)
        setContentView(b.root)
        prefs = Prefs(this); repo = Repo(this)

        if (prefs.mode == "CUSTOM") b.rbCustom.isChecked = true
        b.rgMode.setOnCheckedChangeListener { _, _ -> updateLocationEnabled() }

        b.acCountry.setOnItemClickListener { _, _, pos, _ -> country = countries[pos]; district = null; b.acDistrict.setText(""); loadDistricts() }
        b.acDistrict.setOnItemClickListener { _, _, pos, _ -> district = districts[pos] }

        setupRow(b.permDnd, R.string.perm_dnd, R.string.perm_dnd_desc) { startActivity(Perms.dndIntent()) }
        setupRow(b.permAlarm, R.string.perm_alarm, R.string.perm_alarm_desc) { startActivity(Perms.alarmIntent(this)) }
        setupRow(b.permNotif, R.string.perm_notif, R.string.perm_notif_desc) {
            if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            else startActivity(Perms.appNotifIntent(this))
        }
        setupRow(b.permListener, R.string.perm_listener, R.string.perm_listener_desc) { startActivity(Perms.listenerIntent()) }

        b.btnActivate.setOnClickListener { activate() }
        loadCountries()
    }

    override fun onResume() { super.onResume(); refreshPerms() }

    private fun setupRow(r: RowPermissionBinding, name: Int, desc: Int, onGrant: () -> Unit) {
        r.tvName.setText(name); r.tvDesc.setText(desc); r.btnGrant.setOnClickListener { onGrant() }
    }

    private fun refreshPerms() {
        fun st(r: RowPermissionBinding, ok: Boolean) {
            r.tvStatus.setText(if (ok) R.string.status_granted else R.string.status_missing)
            r.tvStatus.setTextColor(getColor(if (ok) R.color.nz_green else R.color.nz_warn_text))
            r.btnGrant.visibility = if (ok) View.GONE else View.VISIBLE
        }
        st(b.permDnd, Perms.dnd(this)); st(b.permAlarm, Perms.exactAlarm(this))
        st(b.permNotif, Perms.notifications(this)); st(b.permListener, Perms.listener(this))
    }

    private fun updateLocationEnabled() {
        val central = b.rbCentral.isChecked
        b.acCountry.isEnabled = central; b.acDistrict.isEnabled = central
    }

    private fun loadCountries() {
        updateLocationEnabled()
        lifecycleScope.launch {
            repo.countries().onSuccess { list ->
                countries = list
                b.acCountry.setAdapter(ArrayAdapter(this@SetupActivity, android.R.layout.simple_list_item_1, list.map { it.name }))
                b.tvLocStatus.visibility = View.GONE
                country = list.firstOrNull { it.id == prefs.countryId }?.also { b.acCountry.setText(it.name, false); loadDistricts() }
            }.onFailure { b.tvLocStatus.setText(R.string.setup_load_failed) }
        }
    }

    private fun loadDistricts() {
        val c = country ?: return
        lifecycleScope.launch {
            repo.districts(c.id).onSuccess { list ->
                districts = list
                b.acDistrict.setAdapter(ArrayAdapter(this@SetupActivity, android.R.layout.simple_list_item_1, list.map { it.name }))
                district = list.firstOrNull { it.id == prefs.districtId && c.id == prefs.countryId }?.also { b.acDistrict.setText(it.name, false) }
            }
        }
    }

    private fun showError(res: Int) { b.tvError.setText(res); b.tvError.visibility = View.VISIBLE }

    private fun activate() {
        b.tvError.visibility = View.GONE
        val central = b.rbCentral.isChecked
        if (central && country == null) return showError(R.string.setup_need_location)
        if (!Perms.dnd(this)) return showError(R.string.setup_need_dnd)
        b.btnActivate.isEnabled = false
        lifecycleScope.launch {
            if (central) {
                prefs.countryId = country!!.id; prefs.countryName = country!!.name
                prefs.districtId = district?.id ?: 0; prefs.districtName = district?.name.orEmpty()
                if (repo.syncCentral().isFailure) {
                    b.btnActivate.isEnabled = true; return@launch showError(R.string.setup_sync_failed)
                }
            }
            prefs.mode = if (central) "CENTRAL" else "CUSTOM"
            prefs.automation = true
            prefs.setupDone = true
            Engine.sync(this@SetupActivity)
            if (!editMode) startActivity(Intent(this@SetupActivity, MainActivity::class.java))
            finish()
        }
    }
}
