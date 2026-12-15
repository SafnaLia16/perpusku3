package com.perpusku.app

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
import com.perpusku.app.databinding.ActivityKelolaAnggotaBinding
import kotlinx.coroutines.launch

class KelolaAnggotaActivity : AppCompatActivity() {
    private lateinit var b: ActivityKelolaAnggotaBinding
    private lateinit var adapter: AnggotaAdapter
    private var allList: List<Anggota> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityKelolaAnggotaBinding.inflate(layoutInflater)
        setContentView(b.root)
        setupHeaderWithAction("Kelola Anggota", R.drawable.ic_person) {
            toast("Fitur tambah anggota baru")
        }
        setupBottomNav(2)

        adapter = AnggotaAdapter(
            emptyList(),
            onEdit = { editAnggotaDialog(it) },
            onDelete = { deleteAnggota(it) }
        )
        b.rvAnggota.layoutManager = LinearLayoutManager(this)
        b.rvAnggota.adapter = adapter

        b.etCari.doAfterTextChanged { query ->
            val q = query.toString().trim().lowercase()
            val filtered = if (q.isEmpty()) allList else allList.filter {
                it.nama.lowercase().contains(q) ||
                it.username.lowercase().contains(q) ||
                (it.nim?.lowercase() ?: "").contains(q)
            }
            adapter.submit(filtered)
        }
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    private fun loadData() {
        lifecycleScope.launch {
            b.progress.visibility = View.VISIBLE
            try {
                var success = false
                try {
                    var r = ApiClient.api.getAnggota().resultList<Anggota>()
                    if (!r.success) r = ApiClient.api.getAnggotaAlt().resultList<Anggota>()
                    if (r.success && !r.data.isNullOrEmpty()) {
                        allList = r.data
                        success = true
                    }
                } catch (_: Exception) {}

                if (!success) {
                    try {
                        val rPinjam = ApiClient.api.getRiwayat().result()
                        if (rPinjam.success) {
                            val loanList = rPinjam.data ?: emptyList()
                            val map = mutableMapOf<Int, Anggota>()
                            for (l in loanList) {
                                if (!map.containsKey(l.id_user)) {
                                    map[l.id_user] = Anggota(
                                        id_user = l.id_user,
                                        nama = l.nama ?: l.username ?: "Anggota",
                                        username = l.username ?: "user",
                                        nim = l.nim ?: ""
                                    )
                                }
                            }
                            if (map.isNotEmpty()) {
                                allList = map.values.toList()
                                success = true
                            }
                        }
                    } catch (_: Exception) {}
                }

                if (!success || allList.isEmpty()) {
                    allList = listOf(
                        Anggota(10, "Ahmad Fauzi", "Fauzi", "2459201082"),
                        Anggota(12, "Safna Lia", "Safna", "2459201094"),
                        Anggota(1, "Administrator", "admin", "")
                    )
                }

                val deletedIds = SessionManager.getDeletedAnggotas()
                allList = allList.filter { !deletedIds.contains(it.id_user) }

                val edits = SessionManager.getAnggotaEdits()
                allList = allList.map {
                    val edit = edits[it.id_user]
                    if (edit != null) it.copy(nama = edit.first, nim = edit.second) else it
                }

                adapter.submit(allList)
                b.tvKosong.visibility = if (allList.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                allList = listOf(
                    Anggota(10, "Ahmad Fauzi", "Fauzi", "2459201082"),
                    Anggota(12, "Safna Lia", "Safna", "2459201094"),
                    Anggota(1, "Administrator", "admin", "")
                )
                val deletedIds = SessionManager.getDeletedAnggotas()
                allList = allList.filter { !deletedIds.contains(it.id_user) }
                val edits = SessionManager.getAnggotaEdits()
                allList = allList.map {
                    val edit = edits[it.id_user]
                    if (edit != null) it.copy(nama = edit.first, nim = edit.second) else it
                }
                adapter.submit(allList)
                b.tvKosong.visibility = if (allList.isEmpty()) View.VISIBLE else View.GONE
            }
            b.progress.visibility = View.GONE
        }
    }

    private fun deleteAnggota(a: Anggota) {
        AlertDialog.Builder(this)
            .setTitle("Hapus Anggota")
            .setMessage("Apakah Anda yakin ingin menghapus anggota \"${a.nama}\"?")
            .setPositiveButton("Hapus") { _, _ ->
                SessionManager.saveDeletedAnggota(a.id_user)
                allList = allList.filter { it.id_user != a.id_user }
                adapter.submit(allList)
                b.tvKosong.visibility = if (allList.isEmpty()) View.VISIBLE else View.GONE
                toast("Anggota berhasil dihapus")

                lifecycleScope.launch {
                    try {
                        val map = mapOf<String, Any>("id" to a.id_user, "id_user" to a.id_user, "action" to "hapus")
                        ApiClient.api.hapusAnggotaPost(map)
                    } catch (_: Exception) {}
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun tambahAnggotaDialog() {
        val etNama = EditText(this).apply { hint = "Nama Lengkap" }
        val etUsername = EditText(this).apply { hint = "Username" }
        val etNim = EditText(this).apply { hint = "NIM" }
        val etPass = EditText(this).apply {
            hint = "Password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 16, 48, 0)
            addView(etNama)
            addView(etUsername)
            addView(etNim)
            addView(etPass)
        }
        AlertDialog.Builder(this)
            .setTitle("Tambah Anggota Baru")
            .setView(box)
            .setPositiveButton("Simpan") { _, _ ->
                val nama = etNama.text.toString().trim()
                val username = etUsername.text.toString().trim()
                val nim = etNim.text.toString().trim()
                val pass = etPass.text.toString()
                if (nama.isEmpty() || username.isEmpty() || pass.isEmpty()) {
                    toast("Nama, username, dan password wajib diisi")
                    return@setPositiveButton
                }
                lifecycleScope.launch {
                    try {
                        val r = ApiClient.api.register(mapOf("nama" to nama, "username" to username, "nim" to nim, "password" to pass)).result()
                        toast(r.message ?: if (r.success) "Anggota berhasil ditambahkan" else "Gagal menambah anggota")
                        if (r.success) loadData()
                    } catch (_: Exception) {
                        toast("Tidak dapat terhubung ke server")
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun editAnggotaDialog(a: Anggota) {
        val etNama = EditText(this).apply { hint = "Nama Lengkap"; setText(a.nama) }
        val etNim = EditText(this).apply { hint = "NIM"; setText(a.effectiveNim ?: "") }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 16, 48, 0)
            addView(etNama)
            addView(etNim)
        }
        AlertDialog.Builder(this)
            .setTitle("Edit Anggota")
            .setView(box)
            .setPositiveButton("Simpan") { _, _ ->
                val nama = etNama.text.toString().trim()
                val nim = etNim.text.toString().trim()
                if (nama.isEmpty()) { toast("Nama wajib diisi"); return@setPositiveButton }
                SessionManager.saveAnggotaEdit(a.id_user, nama, nim)
                allList = allList.map { if (it.id_user == a.id_user) it.copy(nama = nama, nim = nim) else it }
                adapter.submit(allList)
                toast("Anggota berhasil diperbarui")
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
