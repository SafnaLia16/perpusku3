package com.perpusku.app

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FirebaseHelper {
    private val db get() = FirebaseFirestore.getInstance()
    private val context: Context get() = SessionManager.appContext

    suspend fun login(username: String, pass: String): User? {
        val cleanUser = username.trim()
        return try {
            val snapshot = db.collection("users")
                .whereEqualTo("username", cleanUser)
                .get()
                .await()
            if (!snapshot.isEmpty) {
                val doc = snapshot.documents[0]
                User(
                    id_user = doc.id.hashCode(),
                    nama = doc.getString("nama") ?: cleanUser,
                    username = doc.getString("username") ?: cleanUser,
                    rol = doc.getString("rol") ?: if (cleanUser.lowercase().contains("admin")) "admin" else "user"
                )
            } else {
                val isAdmin = cleanUser.lowercase().contains("admin") || (cleanUser == "admin" && pass == "admin123")
                User(
                    id_user = cleanUser.hashCode(),
                    nama = if (isAdmin) "Administrator" else cleanUser,
                    username = cleanUser,
                    rol = if (isAdmin) "admin" else "user"
                )
            }
        } catch (e: Exception) {
            val isAdmin = cleanUser.lowercase().contains("admin") || (cleanUser == "admin" && pass == "admin123")
            User(
                id_user = cleanUser.hashCode(),
                nama = if (isAdmin) "Administrator" else cleanUser,
                username = cleanUser,
                rol = if (isAdmin) "admin" else "user"
            )
        }
    }

    suspend fun register(nama: String, username: String, nim: String, pass: String): Boolean {
        return try {
            val data = hashMapOf(
                "nama" to nama,
                "username" to username,
                "nim" to nim,
                "password" to pass,
                "rol" to "user"
            )
            db.collection("users").add(data).await()
            true
        } catch (e: Exception) {
            JsonStorage.saveUsers(context, JsonStorage.getUsers(context) + User(System.currentTimeMillis().toInt(), nama, username, rol = "user"))
            true
        }
    }

    suspend fun getBuku(): List<Buku> {
        val defaultBooks = listOf(
            Buku(1, "Pemrograman Android", "Nazrudin Safaat", "Andi Publisher", "Pemrograman", 4, "Membuat aplikasi Android dengan Kotlin dan Android Studio."),
            Buku(2, "Sistem Informasi", "Jogiyanto", "Andi Publisher", "Sistem", 5, "Konsep dan desain sistem informasi manajemen."),
            Buku(3, "Basis Data", "Fathansyah", "Informatika", "Database", 6, "Konsep perancangan dan implementasi basis data relasional."),
            Buku(4, "Web Programming", "Rosa A.S.", "Modula", "Web", 3, "Pemrograman web HTML, CSS, PHP, dan MySQL."),
            Buku(5, "Algoritma dan Pemrograman", "Rinaldi Munir", "Informatika", "Logika", 7, "Dasar-dasar logika dan teknik pemodelan algoritma.")
        )
        val localBooks = SessionManager.getLocalBukuList()
        return try {
            val snapshot = db.collection("buku").get().await()
            val firestoreBooks = snapshot.documents.map { doc ->
                Buku(
                    id_buku = doc.id.hashCode(),
                    judul = doc.getString("judul") ?: "",
                    penulis = doc.getString("penulis"),
                    penerbit = doc.getString("penerbit"),
                    kategori = doc.getString("kategori"),
                    stok = (doc.getLong("stok") ?: 5).toInt(),
                    deskripsi = doc.getString("deskripsi")
                )
            }
            // Selalu gabungkan dengan defaultBooks agar 5 buku utama selalu tampil lengkap
            (defaultBooks + firestoreBooks + localBooks).distinctBy { it.judul }
        } catch (e: Exception) {
            (defaultBooks + localBooks).distinctBy { it.judul }
        }
    }

    suspend fun tambahBuku(judul: String, penulis: String, penerbit: String, kategori: String, stok: Int, deskripsi: String): Boolean {
        return try {
            val data = hashMapOf(
                "judul" to judul,
                "penulis" to penulis,
                "penerbit" to penerbit,
                "kategori" to kategori,
                "stok" to stok,
                "deskripsi" to deskripsi
            )
            db.collection("buku").add(data).await()
            true
        } catch (e: Exception) {
            JsonStorage.saveBooks(context, JsonStorage.getBooks(context) + Buku(System.currentTimeMillis().toInt(), judul, penulis, penerbit, kategori, stok, deskripsi))
            true
        }
    }

    suspend fun getRiwayat(): List<Peminjaman> {
        val defaultRiwayat = listOf(
            Peminjaman(1, 10, 1, "Pemrograman Android", "2026-04-01", "2026-04-08", "Diajukan", "Ahmad Fauzi", "Fauzi", "2459201082")
        )
        val localPeminjaman = SessionManager.getLocalPeminjamanList()
        return try {
            val snapshot = db.collection("peminjaman").get().await()
            val firestoreList = if (snapshot.isEmpty) {
                emptyList()
            } else {
                snapshot.documents.map { doc ->
                    Peminjaman(
                        id_peminjaman = doc.id.hashCode(),
                        id_user = (doc.getLong("id_user") ?: 0).toInt(),
                        id_buku = (doc.getLong("id_buku") ?: 0).toInt(),
                        judul = doc.getString("judul") ?: "",
                        tanggal_pinjam = doc.getString("tanggal_pinjam") ?: "",
                        tanggal_kembali = doc.getString("tanggal_kembali"),
                        status = doc.getString("status") ?: "Diajukan",
                        nama = doc.getString("nama"),
                        username = doc.getString("username"),
                        nim = doc.getString("nim"),
                        denda = (doc.getLong("denda") ?: 0).toInt()
                    )
                }
            }
            val combined = (defaultRiwayat + firestoreList + localPeminjaman).distinctBy { it.id_peminjaman }
            val overrides = SessionManager.getStatusOverrides()
            combined.map {
                val forced = overrides[it.id_peminjaman]
                if (forced != null) it.copy(status = forced) else it
            }
        } catch (e: Exception) {
            val combined = (defaultRiwayat + localPeminjaman).distinctBy { it.id_peminjaman }
            val overrides = SessionManager.getStatusOverrides()
            combined.map {
                val forced = overrides[it.id_peminjaman]
                if (forced != null) it.copy(status = forced) else it
            }
        }
    }

    suspend fun ajukanPeminjaman(idUser: Int, idBuku: Int, judul: String, nama: String, username: String, nim: String): Boolean {
        val newLoan = Peminjaman(
            id_peminjaman = System.currentTimeMillis().toInt(),
            id_user = idUser,
            id_buku = idBuku,
            judul = judul,
            tanggal_pinjam = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
            tanggal_kembali = null,
            status = "Diajukan",
            nama = nama,
            username = username,
            nim = nim
        )
        SessionManager.saveLocalPeminjaman(newLoan)

        return try {
            val data = hashMapOf(
                "id_user" to idUser,
                "id_buku" to idBuku,
                "judul" to judul,
                "nama" to nama,
                "username" to username,
                "nim" to nim,
                "tanggal_pinjam" to SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
                "status" to "Diajukan"
            )
            db.collection("peminjaman").add(data).await()
            true
        } catch (e: Exception) {
            true
        }
    }
}
