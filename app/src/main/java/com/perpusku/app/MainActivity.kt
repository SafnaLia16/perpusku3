package com.perpusku.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.perpusku.app.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var b: ActivityMainBinding
    private lateinit var adapter: BookAdapter
    private var pendingCount = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        supportActionBar?.hide()

        val isAdmin = SessionManager.isAdmin()
        b.cardAdminBanner.visibility = if (isAdmin) View.VISIBLE else View.GONE
        b.gridStatAdmin.visibility = if (isAdmin) View.VISIBLE else View.GONE
        b.gridMenuAdmin.visibility = if (isAdmin) View.VISIBLE else View.GONE
        b.tvMenuUtamaLabel.visibility = if (isAdmin) View.VISIBLE else View.GONE
        b.gridUserMenu.visibility = if (!isAdmin) View.VISIBLE else View.GONE

        if (isAdmin) {
            b.tvHalo.text = "Selamat Datang, Admin"
            b.tvSub.text = "Kelola perpustakaan dengan mudah"
            b.cardAdminBanner.setOnClickListener { startActivity(Intent(this, RiwayatActivity::class.java)) }
        } else {
            b.tvHalo.text = "Halo, ${SessionManager.nama}!"
            b.tvSub.text = "Selamat datang di PerpusKu"
        }

        setupBottomNav(0)

        adapter = BookAdapter(emptyList(), isAdmin = false) { buku ->
            startActivity(Intent(this, BookDetailActivity::class.java).putExtra("id", buku.id_buku))
        }
        b.rvBuku.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        b.rvBuku.adapter = adapter

        b.tvLihatSemua.setOnClickListener { startActivity(Intent(this, BookListActivity::class.java)) }
        b.cardBuku.setOnClickListener { startActivity(Intent(this, BookListActivity::class.java)) }
        b.etCari.setOnClickListener { startActivity(Intent(this, BookListActivity::class.java)) }
        b.etCari.isFocusable = false
        b.etCari.isClickable = true
        b.cardKelolaBuku?.setOnClickListener { startActivity(Intent(this, BookListActivity::class.java)) }
        b.cardKelolaAnggota?.setOnClickListener { startActivity(Intent(this, KelolaAnggotaActivity::class.java)) }
        b.cardPeminjamanAdmin?.setOnClickListener { startActivity(Intent(this, RiwayatActivity::class.java)) }
        b.cardPengembalian?.setOnClickListener { startActivity(Intent(this, DataPeminjamanActivity::class.java)) }
        b.cardLaporan?.setOnClickListener { startActivity(Intent(this, LaporanActivity::class.java)) }
        b.cardPengaturan?.setOnClickListener { startActivity(Intent(this, ProfilActivity::class.java)) }
        b.cardPinjam.setOnClickListener {
            val intent = Intent(this, RiwayatActivity::class.java)
            if (!isAdmin) intent.putExtra("aktif", true)
            startActivity(intent)
        }
        b.cardRiwayat.setOnClickListener { startActivity(Intent(this, RiwayatActivity::class.java)) }
        b.cardProfil.setOnClickListener { startActivity(Intent(this, ProfilActivity::class.java)) }
    }

    override fun onResume() {
        super.onResume()
        if (!SessionManager.isLoggedIn()) return
        b.ivAvatar.showAvatar(15)
        lifecycleScope.launch { if (Avatar.refresh(this@MainActivity)) b.ivAvatar.showAvatar(15) }

        val isAdmin = SessionManager.isAdmin()

        // Load buku terbaru dari Firebase
        lifecycleScope.launch {
            try {
                val list = FirebaseHelper.getBuku()
                adapter.submit(list)
                b.tvKosongBuku.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                toast("Error: ${e.localizedMessage}")
            }
        }

        if (isAdmin) {
            lifecycleScope.launch {
                try {
                    val list = FirebaseHelper.getBuku()
                    b.tvStatBuku.text = list.size.toString()
                    b.tvStatAnggota.text = "2"
                } catch (_: Exception) {}
            }
        }

        lifecycleScope.launch {
            try {
                val list = FirebaseHelper.getRiwayat()
                if (isAdmin) {
                    pendingCount = list.count { it.status == "Diajukan" }
                    val activeCount = list.count { it.status == "Aktif" }
                    val finishedCount = list.count { it.status == "Selesai" }
                    b.tvStatPinjam.text = activeCount.toString()
                    b.tvStatKembali.text = finishedCount.toString()
                    b.vBadge.visibility = if (pendingCount > 0) View.VISIBLE else View.GONE
                    b.tvAdminInfo.text = if (pendingCount > 0)
                        "$pendingCount peminjaman buku menunggu persetujuan Anda"
                    else
                        "Semua peminjaman telah disetujui"
                }
            } catch (_: Exception) {}
        }
    }
}
