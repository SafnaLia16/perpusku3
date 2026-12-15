package com.perpusku.app

import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {
    @POST("login.php")
    suspend fun login(@Body body: Map<String, String>): Response<ApiResponse<LoginData>>

    @POST("register.php")
    suspend fun register(@Body body: Map<String, String>): Response<ApiResponse<Any>>

    @POST("logout.php")
    suspend fun logout(): Response<ApiResponse<Any>>

    @GET("buku.php")
    suspend fun getBuku(
        @Query("search") search: String? = null,
        @Query("limit") limit: Int? = null
    ): Response<ApiResponse<List<Buku>>>

    @GET("buku.php")
    suspend fun getDetailBuku(@Query("id") id: Int): Response<ApiResponse<Buku>>

    @POST("buku.php")
    suspend fun tambahBuku(@Body body: Map<String, Any>): Response<ApiResponse<Any>>

    @PUT("buku.php")
    suspend fun updateBuku(@Body body: Map<String, Any>): Response<ApiResponse<Any>>

    @POST("buku.php")
    suspend fun updateBukuPost(@Body body: Map<String, Any>): Response<ApiResponse<Any>>

    @DELETE("buku.php")
    suspend fun hapusBuku(@Query("id") id: Int): Response<ApiResponse<Any>>

    @POST("peminjaman.php")
    suspend fun ajukanPeminjaman(@Body body: Map<String, Int>): Response<ApiResponse<Any>>

    @PUT("peminjaman.php")
    suspend fun updatePeminjamanStatus(@Body body: Map<String, String>): Response<ApiResponse<Any>>

    @GET("peminjaman.php")
    suspend fun getRiwayat(): Response<ApiResponse<List<Peminjaman>>>

    @GET("profil.php")
    suspend fun getProfil(): Response<ApiResponse<User>>

    @Multipart
    @POST("foto.php")
    suspend fun uploadFoto(@Part foto: MultipartBody.Part): Response<ApiResponse<FotoData>>

    @DELETE("foto.php")
    suspend fun hapusFoto(): Response<ApiResponse<FotoData>>

    @PUT("profil.php")
    suspend fun updateProfil(@Body body: Map<String, String>): Response<ApiResponse<Any>>

    @GET("anggota.php")
    suspend fun getAnggota(): Response<ResponseBody>

    @GET("users.php")
    suspend fun getAnggotaAlt(): Response<ResponseBody>

    @GET("user.php")
    suspend fun getAnggotaUser(): Response<ResponseBody>

    @DELETE("anggota.php")
    suspend fun hapusAnggota(@Query("id") id: Int): Response<ApiResponse<Any>>

    @DELETE("users.php")
    suspend fun hapusAnggotaAlt(@Query("id") id: Int): Response<ApiResponse<Any>>

    @POST("anggota.php")
    suspend fun hapusAnggotaPost(@Body body: Map<String, Any>): Response<ApiResponse<Any>>
}
