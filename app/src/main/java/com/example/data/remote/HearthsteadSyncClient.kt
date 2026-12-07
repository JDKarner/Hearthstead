package com.example.data.remote

import com.squareup.moshi.Moshi
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

interface HearthsteadSyncService {
    @GET("api/v1/auth/whoami")
    suspend fun whoAmI(
        @Header("Authorization") bearerAuth: String
    ): Response<WhoAmIResponse>

    @GET("api/v1/sync/version")
    suspend fun getSyncVersion(
        @Header("Authorization") bearerAuth: String
    ): Response<SyncVersionResponse>

    @POST("api/v1/sync")
    suspend fun syncBatch(
        @Header("Authorization") bearerAuth: String,
        @Body request: SyncRequest
    ): Response<SyncResponse>
}

object HearthsteadSyncClient {
    private val moshi: Moshi = Moshi.Builder().build()

    // Intentionally zero HTTP logging interceptor so per-user secret keys are never written to logcat
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    /**
     * Validates and normalizes the self-hosted sync URL.
     * Enforces HTTPS for all external domains; permits HTTP strictly for loopback/emulator dev hosts.
     */
    fun normalizeAndValidateServerUrl(rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your Hearthstead server URL (e.g., https://hearthstead.yourdomain.com)."))
        }
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val parsed = withScheme.toHttpUrlOrNull()
            ?: return Result.failure(IllegalArgumentException("Invalid server URL format."))

        val host = parsed.host.lowercase()
        val isLocalLoopback = host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2"
        if (!parsed.isHttps && !isLocalLoopback) {
            return Result.failure(
                IllegalArgumentException("External servers must use HTTPS (https://) to protect your household secret key.")
            )
        }
        return Result.success(parsed.toString().trimEnd('/'))
    }

    fun createService(normalizedBaseUrl: String): HearthsteadSyncService {
        val baseWithSlash = if (normalizedBaseUrl.endsWith("/")) normalizedBaseUrl else "$normalizedBaseUrl/"
        return Retrofit.Builder()
            .baseUrl(baseWithSlash)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(HearthsteadSyncService::class.java)
    }

    fun bearerHeader(apiKey: String): String = "Bearer ${apiKey.trim()}"
}
