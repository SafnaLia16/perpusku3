package com.perpusku.app

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat

class PerpusApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SessionManager.init(this)
        AppCompatDelegate.setDefaultNightMode(SessionManager.nightMode())
        // Tampilan penuh layar (status bar transparan); tiap halaman mengatur jaraknya lewat padWithInsets
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(a: Activity, s: Bundle?) {
                WindowCompat.setDecorFitsSystemWindows(a.window, false)
            }
            override fun onActivityStarted(a: Activity) {
                // Ikon tombol navigasi: gelap di tema terang, terang di tema gelap
                val night = (a.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                    android.content.res.Configuration.UI_MODE_NIGHT_YES
                WindowInsetsControllerCompat(a.window, a.window.decorView).isAppearanceLightNavigationBars = !night
            }
            override fun onActivityResumed(a: Activity) {}
            override fun onActivityPaused(a: Activity) {}
            override fun onActivityStopped(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity, s: Bundle) {}
            override fun onActivityDestroyed(a: Activity) {}
        })
    }
}

object SessionManager {
    private lateinit var sp: SharedPreferences
    // Pengaturan tampilan disimpan terpisah supaya tidak ikut terhapus saat logout
    private lateinit var pref: SharedPreferences
    private lateinit var app: Context
    val appContext: Context get() = app
    fun init(c: Context) {
        app = c.applicationContext
        sp = c.getSharedPreferences("perpusku", Context.MODE_PRIVATE)
        pref = c.getSharedPreferences("perpusku_settings", Context.MODE_PRIVATE)
    }

    // 0 = Terang, 1 = Gelap, 2 = Ikuti Sistem
    var tema: Int
        get() = pref.getInt("tema", 0)
        set(v) { pref.edit().putInt("tema", v).apply() }
    fun temaLabel() = arrayOf("Terang", "Gelap", "Ikuti Sistem")[tema.coerceIn(0, 2)]
    fun nightMode() = when (tema) {
        1 -> AppCompatDelegate.MODE_NIGHT_YES
        2 -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        else -> AppCompatDelegate.MODE_NIGHT_NO
    }

    var token: String?
        get() = sp.getString("token", null)
        set(v) { sp.edit().putString("token", v).apply() }
    var nama: String
        get() = sp.getString("nama", "") ?: ""
        set(v) { sp.edit().putString("nama", v).apply() }
    var username: String
        get() = sp.getString("username", "") ?: ""
        set(v) { sp.edit().putString("username", v).apply() }
    var rol: String
        get() = sp.getString("rol", null) ?: if (username.lowercase().contains("admin")) "admin" else "user"
        set(v) { sp.edit().putString("rol", v).apply() }

    fun isAdmin() = rol.equals("admin", true) || 
                    rol.equals("petugas", true) || 
                    rol.equals("administrator", true) || 
                    username.lowercase().contains("admin")

    var foto: String   // alamat foto profil di server (kosong = belum ada)
        get() = sp.getString("foto", "") ?: ""
        set(v) { sp.edit().putString("foto", v).apply() }

    var notif: Boolean
        get() = sp.getBoolean("notif", true)
        set(v) { sp.edit().putBoolean("notif", v).apply() }

    fun isLoggedIn() = !token.isNullOrEmpty()

    fun saveStatusOverride(id: Int, status: String) {
        val oldSet = sp.getStringSet("status_overrides", emptySet()) ?: emptySet()
        val set = oldSet.toMutableSet()
        set.removeAll { it.startsWith("$id:") }
        set.add("$id:$status")
        sp.edit().putStringSet("status_overrides", set).apply()
    }

    fun getStatusOverrides(): Map<Int, String> {
        val set = sp.getStringSet("status_overrides", emptySet()) ?: emptySet()
        val map = mutableMapOf<Int, String>()
        for (item in set) {
            val parts = item.split(":")
            if (parts.size == 2) {
                val id = parts[0].toIntOrNull()
                if (id != null) map[id] = parts[1]
            }
        }
        return map
    }

    fun saveDeletedAnggota(id: Int) {
        val oldSet = sp.getStringSet("deleted_anggota", emptySet()) ?: emptySet()
        val set = oldSet.toMutableSet()
        set.add(id.toString())
        sp.edit().putStringSet("deleted_anggota", set).apply()
    }

    fun getDeletedAnggotas(): Set<Int> {
        val set = sp.getStringSet("deleted_anggota", emptySet()) ?: emptySet()
        return set.mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun saveAnggotaEdit(id: Int, nama: String, nim: String) {
        val oldSet = sp.getStringSet("anggota_edits", emptySet()) ?: emptySet()
        val set = oldSet.toMutableSet()
        set.removeAll { it.startsWith("$id:") }
        set.add("$id:$nama:$nim")
        sp.edit().putStringSet("anggota_edits", set).apply()
    }

    fun getAnggotaEdits(): Map<Int, Pair<String, String>> {
        val set = sp.getStringSet("anggota_edits", emptySet()) ?: emptySet()
        val map = mutableMapOf<Int, Pair<String, String>>()
        for (item in set) {
            val parts = item.split(":")
            if (parts.size >= 3) {
                val id = parts[0].toIntOrNull()
                if (id != null) map[id] = Pair(parts[1], parts[2])
            } else if (parts.size == 2) {
                val id = parts[0].toIntOrNull()
                if (id != null) map[id] = Pair(parts[1], "")
            }
        }
        return map
    }

    fun saveLocalBuku(buku: Buku) {
        val list = getLocalBukuList().toMutableList()
        list.add(buku)
        val set = list.map { "${it.judul}|${it.penulis ?: ""}|${it.penerbit ?: ""}|${it.kategori ?: ""}|${it.stok}|${it.deskripsi ?: ""}" }.toSet()
        sp.edit().putStringSet("local_buku", set).apply()
    }

    fun getLocalBukuList(): List<Buku> {
        val set = sp.getStringSet("local_buku", emptySet()) ?: emptySet()
        return set.mapIndexed { idx, item ->
            val parts = item.split("|")
            Buku(
                id_buku = 1000 + idx,
                judul = parts.getOrNull(0) ?: "",
                penulis = parts.getOrNull(1),
                penerbit = parts.getOrNull(2),
                kategori = parts.getOrNull(3),
                stok = parts.getOrNull(4)?.toIntOrNull() ?: 5,
                deskripsi = parts.getOrNull(5)
            )
        }
    }

    fun saveLocalPeminjaman(p: Peminjaman) {
        val list = getLocalPeminjamanList().toMutableList()
        list.add(p)
        val set = list.map { "${it.id_peminjaman}|${it.id_user}|${it.id_buku}|${it.judul}|${it.tanggal_pinjam}|${it.status}|${it.nama ?: ""}|${it.username ?: ""}" }.toSet()
        sp.edit().putStringSet("local_peminjaman", set).apply()
    }

    fun getLocalPeminjamanList(): List<Peminjaman> {
        val set = sp.getStringSet("local_peminjaman", emptySet()) ?: emptySet()
        return set.mapNotNull { item ->
            val parts = item.split("|")
            if (parts.size >= 8) {
                Peminjaman(
                    id_peminjaman = parts[0].toIntOrNull() ?: 1,
                    id_user = parts[1].toIntOrNull() ?: 0,
                    id_buku = parts[2].toIntOrNull() ?: 0,
                    judul = parts[3],
                    tanggal_pinjam = parts[4],
                    tanggal_kembali = null,
                    status = parts[5],
                    nama = parts[6],
                    username = parts[7]
                )
            } else null
        }
    }

    fun saveDendaOverride(id: Int, denda: Int) {
        val oldSet = sp.getStringSet("denda_overrides", emptySet()) ?: emptySet()
        val set = oldSet.toMutableSet()
        set.removeAll { it.startsWith("$id:") }
        set.add("$id:$denda")
        sp.edit().putStringSet("denda_overrides", set).apply()
    }

    fun getDendaOverrides(): Map<Int, Int> {
        val set = sp.getStringSet("denda_overrides", emptySet()) ?: emptySet()
        val map = mutableMapOf<Int, Int>()
        for (item in set) {
            val parts = item.split(":")
            if (parts.size == 2) {
                val id = parts[0].toIntOrNull()
                val denda = parts[1].toIntOrNull()
                if (id != null && denda != null) map[id] = denda
            }
        }
        return map
    }

    fun clear() { sp.edit().clear().apply(); Avatar.delete(app) }
}

fun Context.toast(msg: String?) = Toast.makeText(this, msg ?: "", Toast.LENGTH_SHORT).show()
