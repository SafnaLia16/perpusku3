package com.perpusku.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.perpusku.app.databinding.ActivityLoginBinding
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var b: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)
        supportActionBar?.hide()
        b.root.padWithInsets(true, true)
        b.etPassword.bindEye(b.ivEye)
        b.tvLupa.setOnClickListener { toast("Hubungi admin perpustakaan untuk reset password") }

        b.btnDaftar.setOnClickListener { startActivity(Intent(this, RegisterActivity::class.java)) }
        b.btnLogin.setOnClickListener {
            val u = b.etUsername.text.toString().trim()
            val p = b.etPassword.text.toString()
            if (u.isEmpty() || p.isEmpty()) { toast("Username dan password wajib diisi"); return@setOnClickListener }
            login(u, p)
        }
    }

    private fun login(u: String, p: String) {
        lifecycleScope.launch {
            b.progress.visibility = View.VISIBLE
            b.btnLogin.isEnabled = false
            try {
                val user = FirebaseHelper.login(u, p)
                val isAdmin = u.lowercase().contains("admin") || (u == "admin" && p == "admin123")
                SessionManager.token = "firebase_token_${System.currentTimeMillis()}"
                SessionManager.nama = if (isAdmin) "Administrator" else (user?.nama ?: u)
                SessionManager.username = u
                SessionManager.rol = if (isAdmin) "admin" else "user"

                toast(if (isAdmin) "Login sebagai Admin berhasil" else "Login berhasil")
                startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                finish()
            } catch (e: Exception) {
                toast("Error: ${e.localizedMessage}")
            }
            b.progress.visibility = View.GONE
            b.btnLogin.isEnabled = true
        }
    }
}
