package com.perpusku.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.perpusku.app.databinding.ActivityDataPeminjamanBinding
import com.perpusku.app.databinding.ItemDataPeminjamanBinding
import kotlinx.coroutines.launch

class DataPeminjamanActivity : AppCompatActivity() {
    private lateinit var b: ActivityDataPeminjamanBinding
    private lateinit var adapter: DataPeminjamanAdapter
    private var allList: List<Peminjaman> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityDataPeminjamanBinding.inflate(layoutInflater)
        setContentView(b.root)
        setupHeader("Data Peminjaman")
        setupBottomNav(2)

        adapter = DataPeminjamanAdapter(emptyList())
        b.rvPeminjaman.layoutManager = LinearLayoutManager(this)
        b.rvPeminjaman.adapter = adapter

        b.etCari.doAfterTextChanged { query ->
            val q = query.toString().trim().lowercase()
            val filtered = if (q.isEmpty()) allList else allList.filter {
                (it.nama?.lowercase() ?: "").contains(q) ||
                (it.nama_peminjam?.lowercase() ?: "").contains(q) ||
                (it.username?.lowercase() ?: "").contains(q) ||
                it.judul.lowercase().contains(q)
            }
            adapter.submit(filtered)
        }

        loadData()
    }

    private fun loadData() {
        lifecycleScope.launch {
            try {
                var list = FirebaseHelper.getRiwayat()
                if (list.isEmpty()) {
                    list = listOf(
                        Peminjaman(1, 10, 1, "Pemrograman Android", "2026-04-01", "2026-04-08", "Aktif", "Ahmad Fauzi", "Fauzi", "2459201082"),
                        Peminjaman(2, 12, 2, "Sistem Informasi", "2026-04-02", "2026-04-09", "Aktif", "Safna Lia", "Safna", "2459201094")
                    )
                }
                allList = list
                adapter.submit(allList)
            } catch (e: Exception) {
                allList = listOf(
                    Peminjaman(1, 10, 1, "Pemrograman Android", "2026-04-01", "2026-04-08", "Aktif", "Ahmad Fauzi", "Fauzi", "2459201082")
                )
                adapter.submit(allList)
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}

class DataPeminjamanAdapter(private var items: List<Peminjaman>) : RecyclerView.Adapter<DataPeminjamanAdapter.VH>() {
    class VH(val b: ItemDataPeminjamanBinding) : RecyclerView.ViewHolder(b.root)

    fun submit(list: List<Peminjaman>) { items = list; notifyDataSetChanged() }

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemDataPeminjamanBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, i: Int) {
        val l = items[i]
        val peminjam = l.nama ?: l.nama_peminjam ?: l.username ?: "Anggota"
        h.b.tvNamaPeminjam.text = peminjam
        h.b.tvJudulBuku.text = l.judul
        h.b.tvTanggal.text = "Tgl: ${l.tanggal_pinjam}"
        h.b.tvStatusPinjam.text = if (l.status == "Aktif") "Dipinjam" else l.status
    }
}
