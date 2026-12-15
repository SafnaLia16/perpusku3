package com.perpusku.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.perpusku.app.databinding.ActivityBookDetailBinding
import kotlinx.coroutines.launch

class BookDetailActivity : AppCompatActivity() {
    private lateinit var b: ActivityBookDetailBinding
    private var idBuku = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityBookDetailBinding.inflate(layoutInflater)
        setContentView(b.root)
        setupHeader("Detail Buku")
        b.bottomBar.padWithInsets(false, true)
        idBuku = intent.getIntExtra("id", 0)

        b.btnPinjam.setOnClickListener { pinjam() }
        lifecycleScope.launch {
            try {
                val list = FirebaseHelper.getBuku()
                val d = list.find { it.id_buku == idBuku } ?: list.firstOrNull()
                if (d != null) {
                    b.ivCover.setCover(d.id_buku)
                    b.tvJudul.text = d.judul
                    b.tvPenulis.text = "Penulis: ${d.penulis}"
                    b.tvPenerbit.text = d.penerbit
                    b.tvKategori.text = d.kategori
                    b.tvStok.text = "Stok: ${d.stok}"
                    b.tvDeskripsi.text = d.deskripsi ?: "-"
                    b.btnPinjam.isEnabled = d.stok > 0
                    if (d.stok < 1) b.btnPinjam.text = "Stok Habis"
                } else {
                    toast("Buku tidak ditemukan")
                }
            } catch (e: Exception) {
                toast("Error: ${e.localizedMessage}")
            }
        }
    }

    private fun pinjam() {
        lifecycleScope.launch {
            try {
                val success = FirebaseHelper.ajukanPeminjaman(
                    idUser = SessionManager.username.hashCode(),
                    idBuku = idBuku,
                    judul = b.tvJudul.text.toString(),
                    nama = SessionManager.nama,
                    username = SessionManager.username,
                    nim = "-"
                )
                if (success) {
                    toast("Peminjaman berhasil diajukan")
                    startActivity(Intent(this@BookDetailActivity, RiwayatActivity::class.java))
                    finish()
                } else {
                    toast("Gagal mengajukan peminjaman")
                }
            } catch (e: Exception) {
                toast("Error: ${e.localizedMessage}")
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
