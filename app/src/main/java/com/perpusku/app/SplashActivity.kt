package com.perpusku.app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        supportActionBar?.hide()
        findViewById<android.view.View>(R.id.root).padWithInsets(true, true)
        Handler(Looper.getMainLooper()).postDelayed({
            val next = if (SessionManager.isLoggedIn()) MainActivity::class.java else LoginActivity::class.java
            startActivity(Intent(this, next))
            finish()
        }, 1800)
    }
}
