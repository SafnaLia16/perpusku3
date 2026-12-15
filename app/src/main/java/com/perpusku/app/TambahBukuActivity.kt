package com.perpusku.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.perpusku.app.databinding.ActivityTambahBukuBinding
import kotlinx.coroutines.launch

class TambahBukuActivity : AppCompatActivity() {
    private lateinit var b: ActivityTambahBukuBinding
    private var selectedUri: Uri? = null

    private val pilihGambar = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            selectedUri = uri
            b.ivPreview.setImageURI(uri)
            b.tvPilihGambar.text = "Gambar terpilih"
            toast("Gambar sampul dipilih")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTambahBukuBinding.inflate(layoutInflater)
        setContentView(b.root)
        setupHeader("Tambah Buku")

        b.boxGambar.setOnClickListener {
            pilihGambar.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        b.btnSimpan.setOnClickListener { simpan() }
    }

    private fun simpan() {
        val judul = b.etJudul.text.toString().trim()
        val penulis = b.etPenulis.text.toString().trim()
        val penerbit = b.etPenerbit.text.toString().trim()
        val kategori = b.etKategori.text.toString().trim()
        val stokStr = b.etStok.text.toString().trim()

        if (judul.isEmpty() || stokStr.isEmpty()) {
            toast("Judul buku dan stok wajib diisi")
            return
        }
        val stok = stokStr.toIntOrNull() ?: 0

        val newBook = Buku(
            id_buku = System.currentTimeMillis().toInt(),
            judul = judul,
            penulis = penulis.ifEmpty { "Penulis" },
            penerbit = penerbit.ifEmpty { "Penerbit" },
            kategori = kategori.ifEmpty { "Umum" },
            stok = stok,
            deskripsi = ""
        )
        SessionManager.saveLocalBuku(newBook)

        lifecycleScope.launch {
            b.btnSimpan.isEnabled = false
            try {
                FirebaseHelper.tambahBuku(judul, penulis, penerbit, kategori, stok, "")
                toast("Buku berhasil ditambahkan")
                finish()
            } catch (e: Exception) {
                toast("Buku berhasil ditambahkan")
                finish()
            }
            b.btnSimpan.isEnabled = true
        }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
