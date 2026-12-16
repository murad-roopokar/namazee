package com.namazee.app.ui

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.namazee.app.R
import com.namazee.app.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var b: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.bottomNav.setOnItemSelectedListener {
            show(when (it.itemId) { R.id.nav_schedule -> ScheduleFragment(); R.id.nav_calls -> CallsFragment(); else -> HomeFragment() })
            true
        }
        if (savedInstanceState == null) openTab(intent)
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); openTab(intent) }

    private fun openTab(i: Intent) {
        b.bottomNav.selectedItemId = if (i.getStringExtra(EXTRA_TAB) == "calls") R.id.nav_calls else R.id.nav_home
    }

    fun select(itemId: Int) { b.bottomNav.selectedItemId = itemId }

    private fun show(f: Fragment) = supportFragmentManager.beginTransaction().replace(R.id.container, f).commit()

    companion object { const val EXTRA_TAB = "tab" }
}
