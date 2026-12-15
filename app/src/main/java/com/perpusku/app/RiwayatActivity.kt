package com.perpusku.app

import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.firestore.FirebaseFirestore
import com.perpusku.app.databinding.ActivityRiwayatBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class RiwayatActivity : AppCompatActivity() {
    private lateinit var b: ActivityRiwayatBinding
    private lateinit var adapter: LoanAdapter
    private val isAdmin = SessionManager.isAdmin()
    private var currentList: List<Peminjaman> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityRiwayatBinding.inflate(layoutInflater)
        setContentView(b.root)
        setupBottomNav(2)

        val hanyaAktif = intent.getBooleanExtra("aktif", false)
        val title = if (isAdmin) "Persetujuan Peminjaman" else if (hanyaAktif) "Peminjaman" else "Riwayat Peminjaman"
        setupHeader(title)

        adapter = LoanAdapter(
            emptyList(),
            isAdmin = isAdmin,
            onApprove = { item -> updateStatus(item, true) },
            onReject = { item -> updateStatus(item, false) },
            onClick = { item -> if (isAdmin) showDendaDialog(item) },
            onPayDenda = { item -> showBayarDendaDialog(item) }
        )
        b.rvRiwayat.layoutManager = LinearLayoutManager(this)
        b.rvRiwayat.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    private fun loadData() {
        val hanyaAktif = intent.getBooleanExtra("aktif", false)
        lifecycleScope.launch {
            b.progress.visibility = View.VISIBLE
            try {
                val list = FirebaseHelper.getRiwayat()
                val overrides = SessionManager.getStatusOverrides()
                currentList = list.map {
                    val forced = overrides[it.id_peminjaman]
                    if (forced != null) it.copy(status = forced) else it
                }
                var displayList = currentList
                if (!isAdmin && hanyaAktif) {
                    displayList = displayList.filter { it.status == "Diajukan" || it.status == "Aktif" }
                }
                adapter.submit(displayList)
                b.tvKosong.visibility = if (displayList.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) { 
                toast("Error: ${e.localizedMessage}")
                b.tvKosong.visibility = View.VISIBLE
            }
            b.progress.visibility = View.GONE
        }
    }

    private fun showDendaDialog(item: Peminjaman) {
        val etDenda = EditText(this).apply {
            hint = "Nominal Denda (cth: 5000)"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(item.calculateDenda().toString())
        }
        AlertDialog.Builder(this)
            .setTitle("Atur / Beri Denda Peminjam")
            .setView(etDenda)
            .setPositiveButton("Simpan Denda") { _, _ ->
                val nominal = etDenda.text.toString().toIntOrNull() ?: 0
                SessionManager.saveDendaOverride(item.id_peminjaman, nominal)
                toast("Denda sebesar Rp $nominal berhasil diberikan ke peminjam")
                loadData()

                lifecycleScope.launch {
                    try {
                        val db = FirebaseFirestore.getInstance()
                        val snapshot = db.collection("peminjaman").get().await()
                        for (doc in snapshot.documents) {
                            if (doc.id.hashCode() == item.id_peminjaman || doc.getString("judul") == item.judul) {
                                db.collection("peminjaman").document(doc.id).update("denda", nominal).await()
                            }
                        }
                    } catch (_: Exception) {}
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showBayarDendaDialog(item: Peminjaman) {
        val denda = item.calculateDenda()
        if (denda <= 0) {
            toast("Tidak ada denda yang harus dibayar")
            return
        }

        val metode = arrayOf("QRIS / E-Wallet (DANA, OVO, GoPay)", "Transfer Bank (BCA / Mandiri)", "Tunai di Petugas Perpustakaan")
        AlertDialog.Builder(this)
            .setTitle("Pilih Metode Pembayaran (Denda: Rp $denda)")
            .setItems(metode) { _, which ->
                when (which) {
                    0 -> showQrisDialog(item, denda)
                    1 -> showBankDialog(item, denda)
                    else -> prosesBayar(item, denda, "Tunai di Petugas")
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showQrisDialog(item: Peminjaman, denda: Int) {
        AlertDialog.Builder(this)
            .setTitle("Pembayaran QRIS / E-Wallet")
            .setMessage("Silakan scan QRIS berikut untuk membayar denda sebesar Rp $denda:\n\n[QRIS PERPUSKU OFFICIAL]\nNMID: ID1029384756\n\nSetelah pembayaran berhasil, ketuk Konfirmasi.")
            .setPositiveButton("Konfirmasi Bayar") { _, _ ->
                prosesBayar(item, denda, "QRIS / E-Wallet")
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showBankDialog(item: Peminjaman, denda: Int) {
        AlertDialog.Builder(this)
            .setTitle("Transfer Bank (Virtual Account)")
            .setMessage("Silakan transfer denda sebesar Rp $denda ke rekening:\n\n- BCA: 8830129384 (PerpusKu)\n- Mandiri: 1230009876543\n\nSetelah transfer, ketuk Konfirmasi.")
            .setPositiveButton("Konfirmasi Bayar") { _, _ ->
                prosesBayar(item, denda, "Transfer Bank")
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun prosesBayar(item: Peminjaman, denda: Int, metode: String) {
        SessionManager.saveDendaOverride(item.id_peminjaman, 0)
        toast("Pembayaran via $metode sebesar Rp $denda berhasil dikonfirmasi!")
        loadData()

        lifecycleScope.launch {
            try {
                val db = FirebaseFirestore.getInstance()
                val snapshot = db.collection("peminjaman").get().await()
                for (doc in snapshot.documents) {
                    if (doc.id.hashCode() == item.id_peminjaman || doc.getString("judul") == item.judul) {
                        db.collection("peminjaman").document(doc.id).update("denda", 0).await()
                    }
                }
            } catch (_: Exception) {}
        }
    }

    private fun updateStatus(item: Peminjaman, isApprove: Boolean) {
        val status = if (isApprove) "Aktif" else "Ditolak"

        // Save local override & optimistic update
        SessionManager.saveStatusOverride(item.id_peminjaman, status)
        currentList = currentList.map {
            if (it.id_peminjaman == item.id_peminjaman) it.copy(status = status) else it
        }
        val hanyaAktif = intent.getBooleanExtra("aktif", false)
        val displayList = if (!isAdmin && hanyaAktif) {
            currentList.filter { it.status == "Diajukan" || it.status == "Aktif" }
        } else {
            currentList
        }
        adapter.submit(displayList)
        b.tvKosong.visibility = if (displayList.isEmpty()) View.VISIBLE else View.GONE
        toast(if (isApprove) "Peminjaman disetujui" else "Peminjaman ditolak")

        lifecycleScope.launch {
            try {
                val db = FirebaseFirestore.getInstance()
                val snapshot = db.collection("peminjaman").get().await()
                for (doc in snapshot.documents) {
                    if (doc.id.hashCode() == item.id_peminjaman || doc.getString("judul") == item.judul) {
                        db.collection("peminjaman").document(doc.id).update("status", status).await()
                    }
                }

                if (isApprove) {
                    val bukuSnapshot = db.collection("buku").get().await()
                    for (bukuDoc in bukuSnapshot.documents) {
                        val judulBuku = bukuDoc.getString("judul") ?: ""
                        if (judulBuku.equals(item.judul, true)) {
                            val currentStok = (bukuDoc.getLong("stok") ?: 1).toInt()
                            if (currentStok > 0) {
                                db.collection("buku").document(bukuDoc.id).update("stok", currentStok - 1).await()
                            }
                        }
                    }
                }
            } catch (_: Exception) {}
        }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
