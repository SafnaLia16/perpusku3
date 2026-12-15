package com.perpusku.app

import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Converter
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.lang.reflect.Type

object ApiClient {
    // Emulator Android -> 10.0.2.2 = localhost komputer.
    // HP asli: ganti dengan IP laptop, mis. "http://192.168.1.10/perpusku_api/"
    const val BASE_URL = "http://10.138.49.171/perpusku_api/"

    private val client by lazy {
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                val original = chain.request()
                val originalUrl = original.url
                
                val url = if (original.method == "GET" && originalUrl.queryParameter("token") == null) {
                    SessionManager.token?.let { originalUrl.newBuilder().addQueryParameter("token", it).build() } ?: originalUrl
                } else {
                    originalUrl
                }

                val req = original.newBuilder()
                    .url(url)
                    .addHeader("Accept", "application/json")
                SessionManager.token?.let { 
                    req.addHeader("Authorization", "Bearer $it") 
                }
                chain.proceed(req.build())
            }
            .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
            .build()
    }

    val api: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(PlainTextOrJsonConverterFactory())
            .build()
            .create(ApiService::class.java)
    }
}

class PlainTextOrJsonConverterFactory : Converter.Factory() {
    private val jsonFactory = GsonConverterFactory.create()

    override fun requestBodyConverter(
        type: Type,
        parameterAnnotations: Array<out Annotation>,
        methodAnnotations: Array<out Annotation>,
        retrofit: Retrofit
    ): Converter<*, RequestBody>? {
        return jsonFactory.requestBodyConverter(type, parameterAnnotations, methodAnnotations, retrofit)
    }

    override fun responseBodyConverter(
        type: Type,
        annotations: Array<out Annotation>,
        retrofit: Retrofit
    ): Converter<ResponseBody, *> {
        val delegate = try {
            jsonFactory.responseBodyConverter(type, annotations, retrofit)
        } catch (_: Exception) {
            null
        }
        return Converter<ResponseBody, Any> { body ->
            val string = body.string()
            try {
                delegate?.convert(string.toResponseBody(body.contentType())) ?: string
            } catch (_: Exception) {
                val success = string.contains("berhasil", true) || string.contains("sukses", true) || string.contains("ok", true)
                ApiResponse<Any>(success, string, null)
            }
        }
    }
}
