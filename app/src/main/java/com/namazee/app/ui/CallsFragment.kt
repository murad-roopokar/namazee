package com.namazee.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.asLiveData
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.namazee.app.R
import com.namazee.app.automation.Engine
import com.namazee.app.automation.Perms
import com.namazee.app.data.db.AppDb
import com.namazee.app.data.db.MissedCall
import com.namazee.app.databinding.FragmentCallsBinding
import com.namazee.app.databinding.ItemCallBinding
import kotlinx.coroutines.launch

class CallsFragment : Fragment() {
    private var _b: FragmentCallsBinding? = null
    private val b get() = _b!!

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentCallsBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val ctx = requireContext(); val db = AppDb.get(ctx)
        val adapter = CallAdapter()
        b.rv.layoutManager = LinearLayoutManager(ctx); b.rv.adapter = adapter
        db.calls().all().asLiveData().observe(viewLifecycleOwner) {
            adapter.submitList(it)
            b.tvEmpty.visibility = if (it.isEmpty()) View.VISIBLE else View.GONE
            b.btnClear.isEnabled = it.isNotEmpty()
        }
        b.btnClear.setOnClickListener { viewLifecycleOwner.lifecycleScope.launch { db.calls().clear() } }
        b.btnEnable.setOnClickListener { startActivity(Perms.listenerIntent()) }
        AdManager.attach(b.adContainer)
    }

    override fun onResume() {
        super.onResume()
        b.cardListener.visibility = if (Perms.listener(requireContext())) View.GONE else View.VISIBLE
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }

    private class CallAdapter : ListAdapter<MissedCall, CallAdapter.VH>(object : DiffUtil.ItemCallback<MissedCall>() {
        override fun areItemsTheSame(a: MissedCall, b: MissedCall) = a.id == b.id
        override fun areContentsTheSame(a: MissedCall, b: MissedCall) = a == b
    }) {
        class VH(val b: ItemCallBinding) : RecyclerView.ViewHolder(b.root)
        override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(ItemCallBinding.inflate(LayoutInflater.from(p.context), p, false))
        override fun onBindViewHolder(h: VH, pos: Int) {
            val c = getItem(pos); val ctx = h.itemView.context
            h.b.tvCaller.text = c.caller.ifBlank { ctx.getString(R.string.calls_unknown) }
            val `when` = DateUtils.formatDateTime(ctx, c.timeMillis, DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH)
            h.b.tvMeta.text = ctx.getString(R.string.calls_meta, `when`, Engine.prayerLabel(ctx, c.prayer))
            h.b.btnDial.setOnClickListener {
                val looksLikeNumber = Regex("""^[+\d][\d\s\-()]{3,}$""").matches(c.caller)
                // ACTION_DIAL only opens the dialer; it needs no phone permission.
                ctx.startActivity(Intent(Intent.ACTION_DIAL, if (looksLikeNumber) Uri.parse("tel:" + Uri.encode(c.caller)) else null))
            }
        }
    }
}
