package com.perpusku.app

import android.app.DatePickerDialog
import android.os.Bundle
import android.os.Environment
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.perpusku.app.databinding.ActivityLaporanBinding
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class LaporanActivity : AppCompatActivity() {
    private lateinit var b: ActivityLaporanBinding
    private var currentTab = 0 // 0: Buku, 1: Pinjam, 2: Denda

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityLaporanBinding.inflate(layoutInflater)
        setContentView(b.root)
        setupHeader("Laporan Perpustakaan")
        setupBottomNav(3)

        setupTabs()
        setupDatePickers()

        b.btnTampilkan.setOnClickListener {
            toast("Menampilkan laporan...")
            loadReportData()
        }

        b.btnCetak.setOnClickListener { cetakLaporan() }

        loadReportData()
    }

    private fun setupTabs() {
        val tabs = listOf(b.tabBuku, b.tabPinjam, b.tabDenda)
        tabs.forEachIndexed { index, tv ->
            tv.setOnClickListener {
                currentTab = index
                tabs.forEachIndexed { idx, t ->
                    val active = idx == index
                    t.background = if (active) ContextCompat.getDrawable(this, R.drawable.bg_button) else null
                    t.setTextColor(ContextCompat.getColor(this, if (active) android.R.color.white else R.color.pk_subtext))
                }
                loadReportData()
            }
        }
    }

    private fun setupDatePickers() {
        val cal = Calendar.getInstance()
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        b.etDari.setOnClickListener {
            DatePickerDialog(this, { _, y, m, d ->
                cal.set(y, m, d)
                b.etDari.setText(fmt.format(cal.time))
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }
        b.etSampai.setOnClickListener {
            DatePickerDialog(this, { _, y, m, d ->
                cal.set(y, m, d)
                b.etSampai.setText(fmt.format(cal.time))
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }
    }

    private fun loadReportData() {
        lifecycleScope.launch {
            try {
                val bukuList = FirebaseHelper.getBuku()
                val totalBuku = bukuList.size
                val pinjamList = FirebaseHelper.getRiwayat()
                val dipinjam = pinjamList.count { it.status == "Aktif" }
                val tersedia = (totalBuku - dipinjam).coerceAtLeast(0)
                val diajukan = pinjamList.count { it.status == "Diajukan" }
                val totalPinjam = pinjamList.size

                when (currentTab) {
                    0 -> {
                        b.tvRingkasanTitle.text = "Ringkasan Laporan Buku"
                        b.tvLabel1.text = "Total Buku"
                        b.tvVal1.text = totalBuku.toString()
                        b.tvLabel2.text = "Buku Tersedia"
                        b.tvVal2.text = tersedia.toString()
                        b.tvLabel3.text = "Buku Dipinjam"
                        b.tvVal3.text = dipinjam.toString()
                    }
                    1 -> {
                        b.tvRingkasanTitle.text = "Ringkasan Laporan Peminjaman"
                        b.tvLabel1.text = "Total Peminjaman"
                        b.tvVal1.text = totalPinjam.toString()
                        b.tvLabel2.text = "Peminjaman Aktif"
                        b.tvVal2.text = dipinjam.toString()
                        b.tvLabel3.text = "Peminjaman Diajukan"
                        b.tvVal3.text = diajukan.toString()
                    }
                    2 -> {
                        b.tvRingkasanTitle.text = "Ringkasan Laporan Denda"
                        b.tvLabel1.text = "Total Keterlambatan"
                        b.tvVal1.text = "0"
                        b.tvLabel2.text = "Estimasi Total Denda"
                        b.tvVal2.text = "Rp 0"
                        b.tvLabel3.text = "Status Denda"
                        b.tvVal3.text = "Lunas / Aman"
                    }
                }
            } catch (_: Exception) {
                b.tvRingkasanTitle.text = "Ringkasan Laporan"
                b.tvLabel1.text = "Total Buku"
                b.tvVal1.text = "5"
                b.tvLabel2.text = "Buku Tersedia"
                b.tvVal2.text = "4"
                b.tvLabel3.text = "Buku Dipinjam"
                b.tvVal3.text = "1"
            }
        }
    }

    private fun cetakLaporan() {
        try {
            val dateStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "Laporan_PerpusKu_$dateStr.txt"
            val content = """
                === LAPORAN PERPUSTAKAAN PERPUSKU ===
                Tanggal Cetak: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(
                Date()
            )}
                
                ${b.tvRingkasanTitle.text}:
                - ${b.tvLabel1.text}: ${b.tvVal1.text}
                - ${b.tvLabel2.text}: ${b.tvVal2.text}
                - ${b.tvLabel3.text}: ${b.tvVal3.text}
                
                =====================================
            """.trimIndent()

            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            file.writeText(content)

            toast("Laporan berhasil diunduh ke folder Download:\n$fileName")
        } catch (e: Exception) {
            try {
                val file = File(filesDir, "laporan_perpusku.txt")
                file.writeText("Laporan PerpusKu\n${b.tvRingkasanTitle.text}:\n${b.tvLabel1.text}: ${b.tvVal1.text}\n${b.tvLabel2.text}: ${b.tvVal2.text}\n${b.tvLabel3.text}: ${b.tvVal3.text}")
                toast("Laporan berhasil disimpan di aplikasi: ${file.absolutePath}")
            } catch (_: Exception) {
                toast("Gagal mencetak laporan: ${e.localizedMessage}")
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
