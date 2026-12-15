package com.perpusku.app

import android.content.Intent
import android.content.res.ColorStateList
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

// Memberi jarak agar konten tidak tertimpa status bar / tombol navigasi HP
fun View.padWithInsets(top: Boolean, bottom: Boolean) {
    val t = paddingTop
    val b = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val s = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        v.setPadding(v.paddingLeft, if (top) t + s.top else t, v.paddingRight, if (bottom) b + s.bottom else b)
        insets
    }
}

// Ikon mata untuk menampilkan / menyembunyikan password
fun EditText.bindEye(eye: ImageView) {
    var show = false
    eye.setOnClickListener {
        show = !show
        inputType = InputType.TYPE_CLASS_TEXT or
            if (show) InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD else InputType.TYPE_TEXT_VARIATION_PASSWORD
        eye.setImageResource(if (show) R.drawable.ic_eye else R.drawable.ic_eye_off)
        setSelection(text.length)
    }
}

// Header halaman dalam: tombol kembali + judul di tengah
fun AppCompatActivity.setupHeader(title: String) {
    findViewById<View>(R.id.headerBar).padWithInsets(top = true, bottom = false)
    findViewById<TextView>(R.id.tvTitle).text = title
    findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
}

fun AppCompatActivity.setupHeaderWithAction(title: String, iconRes: Int, onClick: () -> Unit) {
    findViewById<View>(R.id.headerBar).padWithInsets(top = true, bottom = false)
    findViewById<TextView>(R.id.tvTitle).text = title
    findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
    val action = findViewById<ImageView>(R.id.btnAction)
    action.visibility = View.VISIBLE
    action.setImageResource(iconRes)
    action.setOnClickListener { onClick() }
}

// Warna sampul buku bergantian supaya daftar buku tidak monoton
private val coverColors = intArrayOf(0xFF1F6FE0.toInt(), 0xFFE8872B.toInt(), 0xFF1E9E8C.toInt(), 0xFF7B52D9.toInt(), 0xFFD9534F.toInt())
fun ImageView.setCover(idBuku: Int) {
    (background.mutate() as android.graphics.drawable.GradientDrawable).setColor(coverColors[idBuku.mod(coverColors.size)])
}

// Bottom navigation: 0 = Beranda, 1 = Buku, 2 = Riwayat, 3 = Profil
fun AppCompatActivity.setupBottomNav(selected: Int) {
    val isAdmin = SessionManager.isAdmin()
    val targets = if (isAdmin) {
        listOf(MainActivity::class.java, BookListActivity::class.java,
            KelolaAnggotaActivity::class.java, LaporanActivity::class.java)
    } else {
        listOf(MainActivity::class.java, BookListActivity::class.java,
            RiwayatActivity::class.java, ProfilActivity::class.java)
    }
    val ids = listOf(R.id.navBeranda, R.id.navBuku, R.id.navRiwayat, R.id.navProfil)
    findViewById<View>(R.id.bottomNav).padWithInsets(top = false, bottom = true)
    ids.forEachIndexed { i, id ->
        val item = findViewById<LinearLayout>(id)
        val active = i == selected
        val color = androidx.core.content.ContextCompat.getColor(this, if (active) R.color.pk_blue else R.color.pk_gray)
        val iv = item.getChildAt(0) as ImageView
        val tv = item.getChildAt(1) as TextView

        if (isAdmin) {
            when (i) {
                0 -> { iv.setImageResource(R.drawable.ic_home); tv.text = "Beranda" }
                1 -> { iv.setImageResource(R.drawable.ic_book); tv.text = "Buku" }
                2 -> { iv.setImageResource(R.drawable.ic_person); tv.text = "Anggota" }
                3 -> { iv.setImageResource(R.drawable.ic_palette); tv.text = "Laporan" }
            }
        }

        iv.imageTintList = ColorStateList.valueOf(color)
        tv.apply {
            setTextColor(color)
            setTypeface(null, if (active) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
        }
        item.setOnClickListener {
            if (!active) {
                val intent = Intent(this, targets[i])
                if (i == 0) intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                startActivity(intent)
                if (this !is MainActivity) finish()
            }
        }
    }
}
