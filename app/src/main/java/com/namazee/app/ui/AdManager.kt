package com.namazee.app.ui

import android.content.Intent
import android.net.Uri
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.card.MaterialCardView
import com.namazee.app.R
import com.namazee.app.data.Prefs

/**
 * ADVERTISEMENT SLOT.
 * Both the Home and Calls screens contain an `adContainer` FrameLayout that calls [attach].
 *
 * Option A (built in, no SDK): the admin panel -> Application Settings lets you switch ads on and set a
 *   headline + link. The app shows it as a sponsored card. Good for direct/sponsor deals.
 *
 * Option B (AdMob banner): add `implementation("com.google.android.gms:play-services-ads:23.3.0")`,
 *   put your AdMob App ID in the manifest meta-data, then replace the body of [attach] with:
 *       val ad = AdView(container.context).apply { setAdSize(AdSize.BANNER); adUnitId = "ca-app-pub-XXXX/YYYY" }
 *       container.removeAllViews(); container.addView(ad); ad.loadAd(AdRequest.Builder().build())
 *   Remember to update the privacy policy and Play "Data safety" form when you enable a third-party ad SDK.
 */
object AdManager {
    fun attach(container: FrameLayout) {
        val c = container.context
        val p = Prefs(c)
        container.removeAllViews()
        if (!p.adEnabled || p.adHeadline.isBlank()) { container.visibility = android.view.View.GONE; return }
        container.visibility = android.view.View.VISIBLE
        val dp = c.resources.displayMetrics.density
        val card = MaterialCardView(c).apply {
            radius = 12 * dp; cardElevation = 0f
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        val box = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding((14 * dp).toInt(), (10 * dp).toInt(), (14 * dp).toInt(), (10 * dp).toInt()) }
        box.addView(TextView(c).apply { text = c.getString(R.string.about_ad_note); textSize = 10f; gravity = Gravity.START; alpha = 0.6f })
        box.addView(TextView(c).apply { text = p.adHeadline; textSize = 15f })
        card.addView(box)
        if (p.adUrl.startsWith("https://")) card.setOnClickListener {
            c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(p.adUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        container.addView(card)
    }
}
