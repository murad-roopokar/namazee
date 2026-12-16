package com.namazee.app.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import com.namazee.app.R
import com.namazee.app.automation.Engine
import com.namazee.app.automation.Planner
import com.namazee.app.data.Prayer
import com.namazee.app.data.Prefs
import com.namazee.app.data.db.AppDb
import com.namazee.app.data.db.ScheduleItem
import com.namazee.app.databinding.FragmentScheduleBinding
import com.namazee.app.databinding.ItemPrayerEditBinding
import kotlinx.coroutines.launch

class ScheduleFragment : Fragment() {
    private var _b: FragmentScheduleBinding? = null
    private val b get() = _b!!
    private lateinit var p: Prefs

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentScheduleBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        p = Prefs(requireContext())
        (if (p.mode == "CUSTOM") b.rbCustom else b.rbCentral).isChecked = true
        b.swJummah.isChecked = p.useJummah
        b.rgMode.setOnCheckedChangeListener { _, id ->
            p.mode = if (id == R.id.rbCustom) "CUSTOM" else "CENTRAL"
            Engine.syncAsync(requireContext()); render()
        }
        b.swJummah.setOnCheckedChangeListener { _, on -> p.useJummah = on; Engine.syncAsync(requireContext()); render() }
        render()
    }

    private fun render() = viewLifecycleOwner.lifecycleScope.launch {
        val ctx = requireContext()
        val custom = p.mode == "CUSTOM"
        val items = Planner.items(ctx)
        // Show all six prayers; for central mode use what is valid today.
        val today = java.time.LocalDate.now(items.firstOrNull()?.let { Planner.zoneOf(it) } ?: java.time.ZoneId.systemDefault())
        val eff = Planner.effective(items, today)
        b.llEdit.removeAllViews()
        b.tvHint.setText(
            when { !custom && eff.isEmpty() -> R.string.schedule_none; custom -> R.string.schedule_custom_hint; else -> R.string.schedule_central_hint }
        )
        for (prayer in Prayer.entries) {
            val item = eff[prayer] ?: continue
            val r = ItemPrayerEditBinding.inflate(layoutInflater, b.llEdit, false)
            r.tvName.setText(prayer.label)
            r.sw.isChecked = p.isEnabled(prayer)
            r.sw.setOnCheckedChangeListener { _, on -> p.setEnabled(prayer, on); Engine.syncAsync(ctx) }
            bindTimes(r, item)
            for ((btn, field) in listOf(r.btnStart to 0, r.btnJamaat to 1, r.btnEnd to 2)) {
                btn.isEnabled = custom
                btn.setOnClickListener { pick(item, field, r) }
            }
            b.llEdit.addView(r.root)
        }
    }

    private fun bindTimes(r: ItemPrayerEditBinding, i: ScheduleItem) {
        val c = requireContext()
        r.btnStart.text = Fmt.minutes(c, i.silentStart); r.btnJamaat.text = Fmt.minutes(c, i.jamaat); r.btnEnd.text = Fmt.minutes(c, i.silentEnd)
        val len = i.silentEnd - i.silentStart
        r.tvPeriod.text = if (len > 0) getString(R.string.schedule_period, len, Fmt.minutes(c, i.silentStart), Fmt.minutes(c, i.silentEnd))
                          else getString(R.string.schedule_invalid)
    }

    private fun pick(item: ScheduleItem, field: Int, r: ItemPrayerEditBinding) {
        val ctx = requireContext()
        val cur = when (field) { 0 -> item.silentStart; 1 -> item.jamaat; else -> item.silentEnd }
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(if (p.timeFormat == "24") TimeFormat.CLOCK_24H else TimeFormat.CLOCK_12H)
            .setHour(cur / 60).setMinute(cur % 60).build()
        picker.addOnPositiveButtonClickListener {
            val m = picker.hour * 60 + picker.minute
            val updated = when (field) { 0 -> item.copy(silentStart = m); 1 -> item.copy(jamaat = m); else -> item.copy(silentEnd = m) }
            // Validation: silent start <= Jamaat <= restore, and restore after start.
            if (updated.silentStart > updated.jamaat || updated.jamaat > updated.silentEnd || updated.silentEnd <= updated.silentStart) {
                Toast.makeText(ctx, R.string.schedule_invalid, Toast.LENGTH_LONG).show(); return@addOnPositiveButtonClickListener
            }
            viewLifecycleOwner.lifecycleScope.launch {
                AppDb.get(ctx).schedule().insertAll(listOf(updated))
                Engine.sync(ctx)
                render()
            }
        }
        picker.show(parentFragmentManager, "time")
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
