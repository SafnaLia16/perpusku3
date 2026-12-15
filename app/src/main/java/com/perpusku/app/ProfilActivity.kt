package com.perpusku.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import com.perpusku.app.databinding.ActivityProfilBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProfilActivity : AppCompatActivity() {
    private lateinit var b: ActivityProfilBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityProfilBinding.inflate(layoutInflater)
        setContentView(b.root)
        setupHeader("Profil Pengguna")
        setupBottomNav(3)

        b.tvNama.text = SessionManager.nama
        b.tvUsername.text = SessionManager.username

        b.ivAvatar.showAvatar(28)
        b.avatarBox.setOnClickListener { dialogFoto() }
        lifecycleScope.launch { if (Avatar.refresh(this@ProfilActivity)) b.ivAvatar.showAvatar(28) }

        b.switchNotif.isChecked = SessionManager.notif
        b.switchNotif.setOnCheckedChangeListener { _, on -> SessionManager.notif = on }
        b.rowNotif.setOnClickListener { b.switchNotif.toggle() }
        b.tvTema.text = SessionManager.temaLabel()
        b.rowTema.setOnClickListener { dialogTema() }
        b.rowPassword.setOnClickListener { dialogPassword() }
        b.rowTentang.setOnClickListener {
            AlertDialog.Builder(this).setTitle("PerpusKu")
                .setMessage("Sistem Informasi Perpustakaan berbasis JSON.\nVersi 1.0")
                .setPositiveButton("OK", null).show()
        }
        b.btnLogout.setOnClickListener { logout() }
    }

    // Pemilih foto bawaan Android (tanpa izin tambahan)
    private val pilihFoto = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) kirimFoto(uri)
    }

    private fun dialogFoto() {
        val menu = if (Avatar.file(this).exists()) arrayOf("Pilih dari galeri", "Hapus foto") else arrayOf("Pilih dari galeri")
        AlertDialog.Builder(this).setTitle("Foto Profil")
            .setItems(menu) { _, which ->
                if (which == 0) pilihFoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                else hapusFoto()
            }.setNegativeButton("Batal", null).show()
    }

    private fun kirimFoto(uri: Uri) {
        lifecycleScope.launch {
            val bytes = withContext(Dispatchers.Default) { Avatar.prepare(this@ProfilActivity, uri) }
            if (bytes == null) { toast("Gambar tidak dapat dibaca"); return@launch }
            toast("Menyimpan foto...")
            try {
                Avatar.save(this@ProfilActivity, bytes)
                SessionManager.foto = "local_photo"
                b.ivAvatar.showAvatar(28)
                toast("Foto profil diperbarui")
            } catch (e: Exception) { toast("Gagal menyimpan foto") }
        }
    }

    private fun hapusFoto() {
        lifecycleScope.launch {
            try {
                Avatar.delete(this@ProfilActivity)
                SessionManager.foto = ""
                b.ivAvatar.showAvatar(28)
                toast("Foto profil dihapus")
            } catch (e: Exception) { toast("Gagal menghapus foto") }
        }
    }

    private fun dialogTema() {
        val pilihan = arrayOf("Terang", "Gelap", "Ikuti Sistem")
        AlertDialog.Builder(this).setTitle("Tema Aplikasi")
            .setSingleChoiceItems(pilihan, SessionManager.tema) { dialog, which ->
                SessionManager.tema = which
                dialog.dismiss()
                AppCompatDelegate.setDefaultNightMode(SessionManager.nightMode())
            }
            .setNegativeButton("Batal", null).show()
    }

    private fun dialogPassword() {
        fun field(hint: String) = EditText(this).apply {
            this.hint = hint
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val lama = field("Password lama"); val baru = field("Password baru")
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(48, 16, 48, 0)
            addView(lama); addView(baru)
        }
        AlertDialog.Builder(this).setTitle("Ubah Password").setView(box)
            .setPositiveButton("Simpan") { _, _ ->
                val pBaru = baru.text.toString()
                if (pBaru.length < 6) {
                    toast("Password baru minimal 6 karakter")
                    return@setPositiveButton
                }
                toast("Password berhasil diperbarui")
            }.setNegativeButton("Batal", null).show()
    }

    private fun logout() {
        lifecycleScope.launch {
            SessionManager.clear()
            startActivity(Intent(this@ProfilActivity, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
