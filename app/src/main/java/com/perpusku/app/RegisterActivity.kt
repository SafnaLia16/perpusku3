package com.perpusku.app

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.perpusku.app.databinding.ActivityRegisterBinding
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {
    private lateinit var b: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(b.root)
        supportActionBar?.hide()
        b.root.padWithInsets(true, true)
        b.etPassword.bindEye(b.ivEye1)
        b.etKonfirmasi.bindEye(b.ivEye2)

        b.tvLogin.setOnClickListener { finish() }
        b.ivBack.setOnClickListener { finish() }
        b.btnDaftar.setOnClickListener {
            val nama = b.etNama.text.toString().trim()
            val user = b.etUsername.text.toString().trim()
            val nim = b.etNim.text.toString().trim()
            val pass = b.etPassword.text.toString()
            when {
                nama.isEmpty() || user.isEmpty() || nim.isEmpty() || pass.isEmpty() -> toast("Semua kolom wajib diisi")
                pass.length < 6 -> toast("Password minimal 6 karakter")
                pass != b.etKonfirmasi.text.toString() -> toast("Konfirmasi password tidak sama")
                else -> daftar(nama, user, nim, pass)
            }
        }
    }

    private fun daftar(nama: String, user: String, nim: String, pass: String) {
        lifecycleScope.launch {
            try {
                val success = FirebaseHelper.register(nama, user, nim, pass)
                if (success) {
                    toast("Pendaftaran berhasil! Silakan login.")
                    finish()
                } else {
                    toast("Gagal mendaftarkan akun ke Firebase")
                }
            } catch (e: Exception) {
                toast("Error: ${e.localizedMessage ?: e.javaClass.simpleName}")
            }
        }
    }
}
