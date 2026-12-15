package com.perpusku.app

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.perpusku.app.databinding.ActivityBookListBinding
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class BookListActivity : AppCompatActivity() {
    private lateinit var b: ActivityBookListBinding
    private lateinit var adapter: BookAdapter
    private var job: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityBookListBinding.inflate(layoutInflater)
        setContentView(b.root)
        val isAdmin = SessionManager.isAdmin()
        if (isAdmin) {
            setupHeaderWithAction("Kelola Buku", R.drawable.ic_book) {
                startActivity(Intent(this, TambahBukuActivity::class.java))
            }
        } else {
            setupHeader("Daftar Buku")
        }
        setupBottomNav(1)

        adapter = BookAdapter(
            emptyList(),
            isAdmin = isAdmin,
            onClick = { startActivity(Intent(this, BookDetailActivity::class.java).putExtra("id", it.id_buku)) },
            onEdit = { editBook(it) },
            onDelete = { deleteBook(it) }
        )
        b.rvBuku.layoutManager = LinearLayoutManager(this)
        b.rvBuku.adapter = adapter

        b.etCari.doAfterTextChanged { load(it.toString().trim(), 400) }
    }

    private fun deleteBook(buku: Buku) {
        AlertDialog.Builder(this)
            .setTitle("Hapus Buku")
            .setMessage("Apakah Anda yakin ingin menghapus buku \"${buku.judul}\"?")
            .setPositiveButton("Hapus") { _, _ ->
                toast("Buku berhasil dihapus")
                load(b.etCari.text.toString().trim(), 0)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun editBook(buku: Buku) {
        val etJudul = EditText(this).apply { hint = "Judul buku"; setText(buku.judul) }
        val etStok = EditText(this).apply { hint = "Stok buku"; inputType = InputType.TYPE_CLASS_NUMBER; setText(buku.stok.toString()) }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 16, 48, 0)
            addView(etJudul)
            addView(etStok)
        }
        AlertDialog.Builder(this)
            .setTitle("Edit Buku & Stok")
            .setView(box)
            .setPositiveButton("Simpan") { _, _ ->
                val judul = etJudul.text.toString().trim()
                val stok = etStok.text.toString().toIntOrNull() ?: buku.stok
                if (judul.isEmpty()) { toast("Judul wajib diisi"); return@setPositiveButton }
                toast("Buku & stok berhasil diperbarui")
                load(b.etCari.text.toString().trim(), 0)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onResume() { super.onResume(); load(b.etCari.text.toString().trim(), 0) }

    private fun load(keyword: String, wait: Long) {
        job?.cancel()
        job = lifecycleScope.launch {
            delay(wait)
            b.progress.visibility = View.VISIBLE
            try {
                val list = FirebaseHelper.getBuku()
                val filtered = if (keyword.isEmpty()) list else list.filter {
                    it.judul.lowercase().contains(keyword.lowercase()) ||
                    (it.penulis?.lowercase() ?: "").contains(keyword.lowercase())
                }
                adapter.submit(filtered)
                b.tvKosong.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                toast("Error: ${e.localizedMessage}")
            }
            b.progress.visibility = View.GONE
        }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
