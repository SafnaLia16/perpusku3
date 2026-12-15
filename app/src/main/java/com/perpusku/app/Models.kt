package com.perpusku.app

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import okhttp3.ResponseBody
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ApiResponse<T>(val success: Boolean, val message: String?, val data: T?)

data class User(
    val id_user: Int,
    val nama: String,
    val username: String,
    val rol: String? = null,
    val role: String? = null,
    val level: String? = null,
    val foto: String? = null
) {
    val effectiveRole: String
        get() = rol ?: role ?: level ?: if (username.lowercase().contains("admin")) "admin" else "user"
}
data class FotoData(val foto: String?)
data class LoginData(val token: String, val user: User)

data class Buku(
    val id_buku: Int,
    val judul: String,
    val penulis: String?,
    val penerbit: String?,
    val kategori: String?,
    val stok: Int,
    val deskripsi: String?,
    val foto: String? = null,
    val cover: String? = null
)

data class Peminjaman(
    val id_peminjaman: Int,
    val id_user: Int = 0,
    val id_buku: Int,
    val judul: String,
    val tanggal_pinjam: String,
    val tanggal_kembali: String?,
    val status: String,
    val nama: String? = null,
    val nama_peminjam: String? = null,
    val username: String? = null,
    val nim: String? = null,
    val denda: Int = 0
)

fun Peminjaman.calculateDenda(): Int {
    val localDenda = SessionManager.getDendaOverrides()[id_peminjaman]
    if (localDenda != null && localDenda > 0) return localDenda
    if (denda > 0) return denda
    if (status != "Aktif" && status != "Terlambat") return 0
    if (tanggal_kembali.isNullOrEmpty()) return 0
    return try {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val due = fmt.parse(tanggal_kembali) ?: return 0
        val today = Date()
        val diffDays = ((today.time - due.time) / (1000 * 60 * 60 * 24)).toInt()
        if (diffDays > 0) diffDays * 2000
        else 0
    } catch (e: Exception) {
        0
    }
}

data class Anggota(
    @SerializedName(value = "id_user", alternate = ["id", "id_anggota"])
    val id_user: Int = 0,
    @SerializedName(value = "nama", alternate = ["name", "nama_lengkap"])
    val nama: String = "",
    @SerializedName(value = "username", alternate = ["user", "email"])
    val username: String = "",
    @SerializedName(value = "nim", alternate = ["nomor_induk", "no_induk", "kode_anggota", "id_anggota"])
    val nim: String? = null,
    val foto: String? = null,
    val rol: String? = null
) {
    val effectiveNim: String?
        get() = if (!nim.isNullOrBlank()) nim else null
}


fun <T> Response<ApiResponse<T>>.result(): ApiResponse<T> {
    if (isSuccessful && body() != null) return body()!!
    val errStr = try {
        errorBody()?.string() ?: ""
    } catch (e: Exception) {
        ""
    }

    val trimmed = errStr.trim()
    if (trimmed.startsWith("[")) {
        try {
            val type = object : TypeToken<T>() {}.type
            val parsedList = Gson().fromJson<T>(trimmed, type)
            return ApiResponse(true, "OK", parsedList)
        } catch (_: Exception) {}
    }

    return try {
        Gson().fromJson(errStr, object : TypeToken<ApiResponse<T>>() {}.type)
    } catch (e: Exception) {
        val cleanMsg = if (errStr.contains("<html", true) || errStr.contains("<!DOCTYPE", true)) {
            "Terjadi kesalahan server (${code()}) - File PHP tidak ditemukan / Error 404"
        } else {
            errStr.ifEmpty { "Terjadi kesalahan (${code()})" }
        }
        val isSuccess = isSuccessful || cleanMsg.contains("berhasil", true) || cleanMsg.contains("sukses", true) || cleanMsg.contains("ok", true) || code() in 200..299
        @Suppress("UNCHECKED_CAST")
        ApiResponse(isSuccess, cleanMsg, null) as ApiResponse<T>
    }
}

inline fun <reified T> Response<ResponseBody>.resultList(): ApiResponse<List<T>> {
    val str = try {
        body()?.string() ?: errorBody()?.string() ?: ""
    } catch (e: Exception) {
        ""
    }

    val trimmed = str.trim()
    return try {
        if (trimmed.startsWith("[")) {
            val type = object : TypeToken<List<T>>() {}.type
            val list = Gson().fromJson<List<T>>(trimmed, type)
            ApiResponse(true, "OK", list ?: emptyList())
        } else if (trimmed.startsWith("{")) {
            val type = object : TypeToken<ApiResponse<List<T>>>() {}.type
            val apiRes = Gson().fromJson<ApiResponse<List<T>>>(trimmed, type)
            apiRes ?: ApiResponse(false, trimmed, emptyList())
        } else {
            val cleanMsg = if (trimmed.contains("<html", true) || trimmed.contains("<!DOCTYPE", true)) {
                "Terjadi kesalahan server (${code()}) - File PHP tidak ditemukan / Error 404"
            } else {
                trimmed.ifEmpty { "Gagal memuat data (${code()})" }
            }
            ApiResponse(false, cleanMsg, emptyList())
        }
    } catch (e: Exception) {
        ApiResponse(false, "Parsing Error: ${e.localizedMessage}", emptyList())
    }
}
