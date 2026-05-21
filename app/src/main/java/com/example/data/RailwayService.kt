package com.example.data

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

// ==========================================
// GEMINI SERVER-SIDE PROXY REQUEST LAYOUTS
// ==========================================

data class SynonymProxyRequest(
    @Json(name = "text") val text: String
)

data class SentenceProxyRequest(
    @Json(name = "word") val word: String
)

data class InsightsProxyRequest(
    @Json(name = "scoresTextList") val scoresTextList: String
)


// ==========================================
// RAILWAY RETROFIT API SERVICE
// ==========================================

interface RailwayApi {
    
    // SYSTEM CHECK
    @GET("health")
    suspend fun checkHealth(): Response<Map<String, Any>>

    // AUTH ENPOINTS
    @POST("auth/signup")
    suspend fun signUp(
        @Body body: AuthRequest
    ): Response<AuthResponse>

    @POST("auth/login")
    suspend fun signIn(
        @Body body: AuthRequest
    ): Response<AuthResponse>

    // SCORES PROFILE DATA SERVICE
    @GET("api/scores")
    suspend fun getScores(
        @Header("Authorization") authHeader: String
    ): Response<List<ScoreDb>>

    @POST("api/scores")
    suspend fun saveScore(
        @Header("Authorization") authHeader: String,
        @Body score: ScoreDb
    ): Response<List<ScoreDb>>

    @PATCH("api/scores")
    suspend fun updateScore(
        @Header("Authorization") authHeader: String,
        @Query("id") scoreIdFilter: String,
        @Body score: ScoreDb
    ): Response<List<ScoreDb>>

    @DELETE("api/scores")
    suspend fun deleteScore(
        @Header("Authorization") authHeader: String,
        @Query("id") scoreIdFilter: String
    ): Response<Unit>

    // VOCABULARY DATABASE SERVICE
    @GET("api/vocabulary")
    suspend fun getVocabulary(
        @Header("Authorization") authHeader: String
    ): Response<List<VocabularyDb>>

    @POST("api/vocabulary")
    suspend fun saveVocabulary(
        @Header("Authorization") authHeader: String,
        @Body vocab: VocabularyDb
    ): Response<List<VocabularyDb>>

    @DELETE("api/vocabulary")
    suspend fun deleteVocabulary(
        @Header("Authorization") authHeader: String,
        @Query("id") vocabIdFilter: String
    ): Response<Unit>

    // SECURE PROXIED GEMINI ENDPOINTS
    @POST("api/gemini/synonyms")
    suspend fun generateSynonymsProxy(
        @Header("Authorization") authHeader: String,
        @Body request: SynonymProxyRequest
    ): Response<VocabResponse>

    @POST("api/gemini/sentences")
    suspend fun generateSentencesProxy(
        @Header("Authorization") authHeader: String,
        @Body request: SentenceProxyRequest
    ): Response<CustomSentencesResponse>

    @POST("api/gemini/insights")
    suspend fun analyzeInsightsProxy(
        @Header("Authorization") authHeader: String,
        @Body request: InsightsProxyRequest
    ): Response<InsightsResponse>
}


// ==========================================
// RAILWAY CLIENT MANAGER
// ==========================================

object RailwayClient {
    private const val TAG = "RailwayClient"
    private const val PREFS_NAME = "railway_config_prefs"
    private const val KEY_URL = "railway_backend_url"
    private const val KEY_JWT = "railway_jwt_token"

    var activeUrl: String = ""
        private set

    private var retrofit: Retrofit? = null
    var api: RailwayApi? = null
        private set

    // Session status declarations
    var jwtToken: String? = null
    var currentUser: AuthUser? = null
    var currentUsername: String? = null

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedUrl = prefs.getString(KEY_URL, "") ?: ""
        val savedJwt = prefs.getString(KEY_JWT, "") ?: ""

        val envUrl = try { BuildConfig.RAILWAY_URL } catch (e: Exception) { "" }

        activeUrl = when {
            savedUrl.isNotEmpty() -> savedUrl
            envUrl.isNotEmpty() && envUrl.startsWith("http") -> envUrl
            else -> ""
        }

        if (savedJwt.isNotEmpty()) {
            jwtToken = savedJwt
        }

        rebuildRetrofit()
    }

    fun updateCredentials(context: Context, url: String) {
        val trimmedUrl = url.trim()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_URL, trimmedUrl)
            .apply()

        activeUrl = trimmedUrl
        rebuildRetrofit()
    }

    private fun saveJwtToPrefs(context: Context, token: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_JWT, token)
            .apply()
        jwtToken = token
    }

    fun logout(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_JWT).apply()
        jwtToken = null
        currentUser = null
        currentUsername = null
    }

    private fun rebuildRetrofit() {
        if (activeUrl.isEmpty()) {
            retrofit = null
            api = null
            Log.w(TAG, "Railway Client rebuild skipped: URL is empty.")
            return
        }

        val logger = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        // Configure OkHttpClient
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(45, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .addInterceptor(logger)
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        val baseUrl = if (activeUrl.endsWith("/")) activeUrl else "$activeUrl/"

        try {
            retrofit = Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()

            api = retrofit?.create(RailwayApi::class.java)
            Log.d(TAG, "Railway Client Retrofit build successful with: $baseUrl")
        } catch (e: Exception) {
            Log.e(TAG, "Error building Railway API client", e)
            retrofit = null
            api = null
        }
    }

    fun isConfigured(): Boolean {
        return activeUrl.isNotEmpty() && api != null
    }

    // AUTH ACTION: Sign Up
    suspend fun signUpWithUsername(context: Context, username: String, pword: String): Boolean {
        val apiService = api ?: return false
        val email = "$username@journey-ielts.internal"
        val payload = AuthRequest(email = email, password = pword, data = mapOf("username" to username))

        val response = apiService.signUp(payload)
        if (response.isSuccessful && response.body() != null) {
            val authResp = response.body()!!
            val token = authResp.accessToken
            if (token != null) {
                saveJwtToPrefs(context, token)
                currentUser = authResp.user
                currentUsername = username
                return true
            }
        } else {
            val errBody = response.errorBody()?.string() ?: ""
            Log.e(TAG, "Sign up error: ${response.code()} -> $errBody")
            throw Exception(parseErrorMsg(errBody, "Sign up failed (HTTP ${response.code()})"))
        }
        return false
    }

    // AUTH ACTION: Login
    suspend fun loginWithUsername(context: Context, username: String, pword: String): Boolean {
        val apiService = api ?: return false
        val email = "$username@journey-ielts.internal"
        val payload = AuthRequest(email = email, password = pword)

        val response = apiService.signIn(payload)
        if (response.isSuccessful && response.body() != null) {
            val authResp = response.body()!!
            val token = authResp.accessToken
            if (token != null) {
                saveJwtToPrefs(context, token)
                currentUser = authResp.user
                currentUsername = username
                return true
            }
        } else {
            val errBody = response.errorBody()?.string() ?: ""
            Log.e(TAG, "Sign in error: ${response.code()} -> $errBody")
            throw Exception(parseErrorMsg(errBody, "Sign in failed"))
        }
        return false
    }

    private fun parseErrorMsg(rawJson: String, defaultMsg: String): String {
        return try {
            val moshi = Moshi.Builder().build()
            val adapter = moshi.adapter(Map::class.java)
            val map = adapter.fromJson(rawJson)
            (map?.get("error") as? String) ?: defaultMsg
        } catch (e: Exception) {
            defaultMsg
        }
    }

    // ==========================================
    // DATABASE DATA HANDLERS (CRUD)
    // ==========================================

    suspend fun fetchScores(): List<ScoreDb> {
        val apiService = api ?: return emptyList()
        val token = jwtToken ?: return emptyList()
        
        val response = apiService.getScores("Bearer $token")
        if (response.isSuccessful && response.body() != null) {
            return response.body()!!
        } else {
            Log.e(TAG, "Fetch scores error: ${response.code()}")
            return emptyList()
        }
    }

    suspend fun saveNewScore(score: ScoreDb): Boolean {
        val apiService = api ?: return false
        val token = jwtToken ?: return false

        val response = apiService.saveScore(
            authHeader = "Bearer $token",
            score = score
        )
        return response.isSuccessful
    }

    suspend fun updateExisingScore(scoreId: String, score: ScoreDb): Boolean {
        val apiService = api ?: return false
        val token = jwtToken ?: return false

        val response = apiService.updateScore(
            authHeader = "Bearer $token",
            scoreIdFilter = "eq.$scoreId",
            score = score
        )
        return response.isSuccessful
    }

    // Note: the retrofit call accepts "eq.id" matching original signature
    suspend fun deleteScoreItem(scoreId: String): Boolean {
        val apiService = api ?: return false
        val token = jwtToken ?: return false

        val response = apiService.deleteScore(
            authHeader = "Bearer $token",
            scoreIdFilter = "eq.$scoreId"
        )
        return response.isSuccessful
    }

    // ==========================================
    // VOCABULARY CRUD DATA HANDLERS
    // ==========================================

    suspend fun fetchVocabulary(): List<VocabularyDb> {
        val apiService = api ?: return emptyList()
        val token = jwtToken ?: return emptyList()

        val response = apiService.getVocabulary("Bearer $token")
        if (response.isSuccessful && response.body() != null) {
            return response.body()!!
        } else {
            Log.e(TAG, "Fetch vocabulary error: ${response.code()}")
            return emptyList()
        }
    }

    suspend fun saveNewVocabulary(vocab: VocabularyDb): Boolean {
        val apiService = api ?: return false
        val token = jwtToken ?: return false

        val response = apiService.saveVocabulary(
            authHeader = "Bearer $token",
            vocab = vocab
        )
        return response.isSuccessful
    }

    suspend fun deleteVocabularyItem(vocabId: String): Boolean {
        val apiService = api ?: return false
        val token = jwtToken ?: return false

        val response = apiService.deleteVocabulary(
            authHeader = "Bearer $token",
            vocabIdFilter = "eq.$vocabId"
        )
        return response.isSuccessful
    }

    // ==========================================
    // SECURE PROXIED GEMINI CALLS
    // ==========================================

    suspend fun generateSynonymsProxy(text: String): VocabResponse {
        val apiService = api ?: throw Exception("Railway API client not initialized.")
        val token = jwtToken ?: throw Exception("Authentication session active required.")

        val response = apiService.generateSynonymsProxy("Bearer $token", SynonymProxyRequest(text))
        if (response.isSuccessful && response.body() != null) {
            return response.body()!!
        } else {
            val errBody = response.errorBody()?.string() ?: ""
            throw Exception(parseErrorMsg(errBody, "AI word analysis failed (HTTP ${response.code()})"))
        }
    }

    suspend fun generateCustomSentencesProxy(word: String): CustomSentencesResponse {
        val apiService = api ?: throw Exception("Railway API client not initialized.")
        val token = jwtToken ?: throw Exception("Authentication session active required.")

        val response = apiService.generateSentencesProxy("Bearer $token", SentenceProxyRequest(word))
        if (response.isSuccessful && response.body() != null) {
            return response.body()!!
        } else {
            val errBody = response.errorBody()?.string() ?: ""
            throw Exception(parseErrorMsg(errBody, "AI sentence generation failed."))
        }
    }

    suspend fun analyzeProgressInsightsProxy(scoresTextList: String): InsightsResponse {
        val apiService = api ?: throw Exception("Railway API client not initialized.")
        val token = jwtToken ?: throw Exception("Authentication session active required.")

        val response = apiService.analyzeInsightsProxy("Bearer $token", InsightsProxyRequest(scoresTextList))
        if (response.isSuccessful && response.body() != null) {
            return response.body()!!
        } else {
            val errBody = response.errorBody()?.string() ?: ""
            throw Exception(parseErrorMsg(errBody, "AI analytics generation failed."))
        }
    }
}
