package com.perpusku.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.view.ViewOutlineProvider
import android.widget.ImageView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.min

// Foto profil: file asli ada di server; salinan disimpan di HP (filesDir/avatar.jpg) supaya cepat tampil.
object Avatar {
    private const val UKURAN = 512

    fun file(ctx: Context) = File(ctx.filesDir, "avatar.jpg")

    /** Baca gambar pilihan -> pangkas persegi di tengah -> 512x512 -> JPEG. Null jika gambar tidak bisa dibaca. */
    fun prepare(ctx: Context, uri: Uri): ByteArray? = try {
        val cr = ctx.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) null else {
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 1024 && bounds.outHeight / (sample * 2) >= 1024) sample *= 2
            val src = cr.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }
            if (src == null) null else {
                val derajat = cr.openInputStream(uri)?.use {
                    try {
                        when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                            else -> 0f
                        }
                    } catch (e: Exception) { 0f }
                } ?: 0f
                val sisi = min(src.width, src.height)
                val skala = if (sisi > UKURAN) UKURAN.toFloat() / sisi else 1f
                val m = Matrix().apply { postScale(skala, skala); if (derajat != 0f) postRotate(derajat) }
                val kotak = Bitmap.createBitmap(src, (src.width - sisi) / 2, (src.height - sisi) / 2, sisi, sisi, m, true)
                ByteArrayOutputStream().also { kotak.compress(Bitmap.CompressFormat.JPEG, 88, it) }.toByteArray()
            }
        }
    } catch (e: Exception) { null }

    fun save(ctx: Context, bytes: ByteArray) { file(ctx).writeBytes(bytes) }
    fun delete(ctx: Context) { file(ctx).delete() }

    /**
     * Samakan salinan di HP dengan data server. Mengembalikan true jika fotonya berubah
     * (baru diunduh atau dihapus), artinya tampilan perlu disegarkan.
     */
    suspend fun refresh(ctx: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            val r = ApiClient.api.getProfil().result()
            val u = r.data
            if (!r.success || u == null) return@withContext false
            val url = u.foto ?: ""
            val f = file(ctx)
            if (url == SessionManager.foto && (url.isEmpty() || f.exists())) return@withContext false
            if (url.isEmpty()) {
                SessionManager.foto = ""; f.delete(); return@withContext true
            }
            val resp = OkHttpClient().newCall(Request.Builder().url(url).build()).execute()
            resp.use {
                val body = it.body
                if (!it.isSuccessful || body == null) return@withContext false
                f.writeBytes(body.bytes())
            }
            SessionManager.foto = url
            true
        } catch (e: Exception) { false }
    }
}

/** Tampilkan foto profil (bulat). Jika belum ada, tampil ikon orang dengan padding [padDp]. */
fun ImageView.showAvatar(padDp: Int) {
    val f = Avatar.file(context)
    val bmp = if (f.exists()) BitmapFactory.decodeFile(f.path) else null
    clipToOutline = true
    outlineProvider = ViewOutlineProvider.BACKGROUND
    if (bmp != null) {
        setPadding(0, 0, 0, 0)
        scaleType = ImageView.ScaleType.CENTER_CROP
        setImageBitmap(bmp)
    } else {
        val p = (padDp * resources.displayMetrics.density).toInt()
        setPadding(p, p, p, p)
        scaleType = ImageView.ScaleType.FIT_CENTER
        setImageResource(R.drawable.ic_person)
    }
}
