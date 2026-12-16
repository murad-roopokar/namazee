package com.namazee.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.namazee.app.BuildConfig
import com.namazee.app.R
import com.namazee.app.data.Prefs
import com.namazee.app.databinding.ActivityAboutBinding

class AboutActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val b = ActivityAboutBinding.inflate(layoutInflater)
        setContentView(b.root)
        setSupportActionBar(b.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        title = getString(R.string.about_title)
        val version = packageManager.getPackageInfo(packageName, 0).versionName
        b.tvVersion.text = getString(R.string.about_version, version)
        b.btnBattery.setOnClickListener { open("https://dontkillmyapp.com/") }
        b.btnPrivacy.setOnClickListener { open(BuildConfig.PRIVACY_URL) }
        b.btnSupport.setOnClickListener {
            startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + Prefs(this).supportEmail))
                .putExtra(Intent.EXTRA_SUBJECT, "Namazee $version"))
        }
    }

    private fun open(url: String) = startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
