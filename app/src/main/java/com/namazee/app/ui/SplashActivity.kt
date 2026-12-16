package com.namazee.app.ui

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.namazee.app.R
import com.namazee.app.data.Prefs

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        Handler(Looper.getMainLooper()).postDelayed({
            val next = if (Prefs(this).setupDone) MainActivity::class.java else SetupActivity::class.java
            startActivity(Intent(this, next))
            finish()
        }, 1200)
    }
}
