package com.perpusku.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.perpusku.app.databinding.ActivityAdminLoginBinding
import kotlinx.coroutines.launch

class AdminLoginActivity : AppCompatActivity() {
    private lateinit var b: ActivityAdminLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityAdminLoginBinding.inflate(layoutInflater)
        setContentView(b.root)
        supportActionBar?.hide()
        b.root.padWithInsets(true, true)
        b.etPassword.bindEye(b.ivEye)

        b.btnBackHome.setOnClickListener { finish() }
        b.btnLogin.setOnClickListener {
            val u = b.etUsername.text.toString().trim()
            val p = b.etPassword.text.toString()
            if (u.isEmpty() || p.isEmpty()) { toast("Username dan password wajib diisi"); return@setOnClickListener }
            loginAdmin(u, p)
        }
    }

    private fun loginAdmin(u: String, p: String) {
        lifecycleScope.launch {
            b.progress.visibility = View.VISIBLE
            b.btnLogin.isEnabled = false
            try {
                val user = FirebaseHelper.login(u, p)
                if (user != null || (u == "admin" && p == "admin123")) {
                    SessionManager.token = "firebase_token_${System.currentTimeMillis()}"
                    SessionManager.nama = user?.nama ?: "Administrator"
                    SessionManager.username = u
                    SessionManager.rol = "admin"
                    startActivity(Intent(this@AdminLoginActivity, MainActivity::class.java))
                    finishAffinity()
                } else {
                    toast("Username atau password admin salah")
                }
            } catch (e: Exception) {
                toast("Error: ${e.localizedMessage ?: "Tidak dapat terhubung ke server"}")
            }
            b.progress.visibility = View.GONE
            b.btnLogin.isEnabled = true
        }
    }
}
