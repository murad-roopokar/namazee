package com.namazee.app.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.namazee.app.R
import com.namazee.app.automation.Engine
import com.namazee.app.automation.Perms
import com.namazee.app.data.Prefs
import com.namazee.app.databinding.FragmentHomeBinding
import com.namazee.app.databinding.ItemPrayerHomeBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {
    private var _b: FragmentHomeBinding? = null
    private val b get() = _b!!
    private val vm: HomeViewModel by viewModels()
    private var target = 0L

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentHomeBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val ctx = requireContext(); val p = Prefs(ctx)
        b.btnSettings.setOnClickListener { startActivity(Intent(ctx, SettingsActivity::class.java)) }
        b.btnEdit.setOnClickListener { (activity as MainActivity).select(R.id.nav_schedule) }
        AdManager.attach(b.adContainer)

        vm.ui.observe(viewLifecycleOwner) { ui ->
            target = ui.targetMs
            b.tvLocation.text = ui.location
            b.swMaster.setOnCheckedChangeListener(null); b.swMaster.isChecked = ui.automation
            b.swMaster.setOnCheckedChangeListener { _, on -> p.automation = on; Engine.syncAsync(ctx); vm.refresh() }
            b.tvNextLabel.setText(ui.labelRes); b.tvNextPrayer.text = ui.nextPrayer; b.tvNextTimes.text = ui.times
            if (ui.targetMs == 0L) b.tvCountdown.text = "--:--:--"
            b.tvWarning.visibility = if (ui.warningRes == null) View.GONE else View.VISIBLE
            ui.warningRes?.let { r ->
                b.tvWarning.setText(r)
                b.tvWarning.setOnClickListener {
                    when (r) {
                        R.string.warn_dnd -> startActivity(Perms.dndIntent())
                        R.string.warn_alarm -> startActivity(Perms.alarmIntent(ctx))
                        R.string.warn_notif -> startActivity(Perms.appNotifIntent(ctx))
                        else -> (activity as MainActivity).select(R.id.nav_schedule)
                    }
                }
            }
            b.llPrayers.removeAllViews()
            for (row in ui.rows) {
                val r = ItemPrayerHomeBinding.inflate(layoutInflater, b.llPrayers, false)
                r.tvName.setText(row.prayer.label); r.tvJamaat.text = row.jamaat; r.tvTimes.text = row.times
                r.sw.isChecked = row.enabled
                r.sw.setOnCheckedChangeListener { _, on -> p.setEnabled(row.prayer, on); Engine.syncAsync(ctx); vm.refresh() }
                b.llPrayers.addView(r.root)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.refresh()
                var tick = 0
                while (true) {
                    val left = target - System.currentTimeMillis()
                    if (target > 0) {
                        if (left <= 0) { delay(800); vm.refresh() } else b.tvCountdown.text = Fmt.countdown(left)
                    }
                    delay(1000)
                    if (++tick % 30 == 0) vm.refresh()
                }
            }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
