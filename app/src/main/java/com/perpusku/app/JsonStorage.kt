package com.perpusku.app

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object JsonStorage {
    private const val PREF_NAME = "perpusku_json_db"
    private val gson = Gson()

    private fun getPrefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun getBooks(context: Context): List<Buku> {
        val json = getPrefs(context).getString("books_json", null)
        if (json.isNullOrEmpty()) {
            val defaults = listOf(
                Buku(1, "Pemrograman Android", "Nazrudin Safaat", "Andi Publisher", "Pemrograman", 4, "Membuat aplikasi Android dengan Kotlin dan Android Studio."),
                Buku(2, "Sistem Informasi", "Jogiyanto", "Andi Publisher", "Sistem", 5, "Konsep dan desain sistem informasi manajemen."),
                Buku(3, "Basis Data", "Fathansyah", "Informatika", "Database", 6, "Konsep perancangan dan implementasi basis data relasional."),
                Buku(4, "Web Programming", "Rosa A.S.", "Modula", "Web", 3, "Pemrograman web HTML, CSS, PHP, dan MySQL."),
                Buku(5, "Algoritma dan Pemrograman", "Rinaldi Munir", "Informatika", "Logika", 7, "Dasar-dasar logika dan teknik pemodelan algoritma.")
            )
            saveBooks(context, defaults)
            return defaults
        }
        val type = object : TypeToken<List<Buku>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }

    fun saveBooks(context: Context, list: List<Buku>) {
        val json = gson.toJson(list)
        getPrefs(context).edit().putString("books_json", json).apply()
    }

    fun getLoans(context: Context): List<Peminjaman> {
        val json = getPrefs(context).getString("loans_json", null)
        if (json.isNullOrEmpty()) {
            val defaults = listOf(
                Peminjaman(1, 10, 1, "Pemrograman Android", "2026-04-01", "2026-04-08", "Aktif", "Ahmad Fauzi", "Fauzi", "2459201082")
            )
            saveLoans(context, defaults)
            return defaults
        }
        val type = object : TypeToken<List<Peminjaman>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }

    fun saveLoans(context: Context, list: List<Peminjaman>) {
        val json = gson.toJson(list)
        getPrefs(context).edit().putString("loans_json", json).apply()
    }

    fun getUsers(context: Context): List<User> {
        val json = getPrefs(context).getString("users_json", null)
        if (json.isNullOrEmpty()) {
            val defaults = listOf(
                User(1, "Administrator", "admin", rol = "admin"),
                User(10, "Ahmad Fauzi", "Fauzi", rol = "user"),
                User(12, "Safna Lia", "Safna", rol = "user")
            )
            saveUsers(context, defaults)
            return defaults
        }
        val type = object : TypeToken<List<User>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }

    fun saveUsers(context: Context, list: List<User>) {
        val json = gson.toJson(list)
        getPrefs(context).edit().putString("users_json", json).apply()
    }
}
