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
import java.util.Locale
import java.util.concurrent.TimeUnit

// ==========================================
// SUPABASE DATA MODELS (MANDATORY FIELDS)
// ==========================================

data class AuthRequest(
    @Json(name = "email") val email: String,
    @Json(name = "password") val password: String,
    @Json(name = "data") val data: Map<String, String>? = null
)

data class AuthResponse(
    @Json(name = "access_token") val accessToken: String?,
    @Json(name = "token_type") val tokenType: String?,
    @Json(name = "expires_in") val expiresIn: Int?,
    @Json(name = "user") val user: AuthUser?
)

data class AuthUser(
    @Json(name = "id") val id: String,
    @Json(name = "email") val email: String?,
    @Json(name = "created_at") val createdAt: String?
)

data class UserDb(
    @Json(name = "id") val id: String,
    @Json(name = "username") val username: String,
    @Json(name = "created_at") val createdAt: String? = null
)

data class ScoreDb(
    @Json(name = "id") val id: String? = null,
    @Json(name = "user_id") val userId: String? = null,
    @Json(name = "date") val date: String,
    @Json(name = "reading_score") val readingScore: Float,
    @Json(name = "listening_score") val listeningScore: Float,
    @Json(name = "speaking_score") val speakingScore: Float,
    @Json(name = "writing_task1_score") val writingTask1Score: Float,
    @Json(name = "writing_task2_score") val writingTask2Score: Float,
    @Json(name = "study_hours") val studyHours: Float,
    @Json(name = "notes") val notes: String,
    @Json(name = "created_at") val createdAt: String? = null
)

data class VocabularyDb(
    @Json(name = "id") val id: String? = null,
    @Json(name = "user_id") val userId: String? = null,
    @Json(name = "word") val word: String,
    @Json(name = "synonym") val synonym: String,
    @Json(name = "meaning") val meaning: String,
    @Json(name = "skill") val skill: String,
    @Json(name = "created_at") val createdAt: String? = null
)


// ==========================================
// RETROFIT API INTERFACES
// ==========================================

interface SupabaseApi {
    
    // AUTH ENPOINTS
    @POST("auth/v1/signup")
    suspend fun signUp(
        @Header("apikey") apiKey: String,
        @Body body: AuthRequest
    ): Response<AuthResponse>

    @POST("auth/v1/token?grant_type=password")
    suspend fun signIn(
        @Header("apikey") apiKey: String,
        @Body body: AuthRequest
    ): Response<AuthResponse>

    // PUBLIC USERS PROFILE TABLE ENDPOINTS
    @GET("rest/v1/users")
    suspend fun getUserProfile(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") filterId: String
    ): Response<List<UserDb>>

    @POST("rest/v1/users")
    suspend fun createUserProfile(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body user: UserDb
    ): Response<List<UserDb>>

    // SCORES PROFILE DATA SERVICE
    @GET("rest/v1/scores")
    suspend fun getScores(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("select") select: String = "*",
        @Query("order") orderBy: String = "date.asc"
    ): Response<List<ScoreDb>>

    @POST("rest/v1/scores")
    suspend fun saveScore(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body score: ScoreDb
    ): Response<List<ScoreDb>>

    @PATCH("rest/v1/scores")
    suspend fun updateScore(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") scoreIdFilter: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body score: ScoreDb
    ): Response<List<ScoreDb>>

    @DELETE("rest/v1/scores")
    suspend fun deleteScore(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") scoreIdFilter: String
    ): Response<Unit>

    // VOCABULARY DATABASE SERVICE
    @GET("rest/v1/vocabulary_saved")
    suspend fun getVocabulary(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("select") select: String = "*"
    ): Response<List<VocabularyDb>>

    @POST("rest/v1/vocabulary_saved")
    suspend fun saveVocabulary(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body vocab: VocabularyDb
    ): Response<List<VocabularyDb>>

    @DELETE("rest/v1/vocabulary_saved")
    suspend fun deleteVocabulary(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") vocabIdFilter: String
    ): Response<Unit>
}


// ==========================================
// SUPABASE CLIENT MANAGER (CONCRETE IMPLEMENTATION)
// ==========================================

object SupabaseClient {
    private const val TAG = "SupabaseClient"
    private const val PREFS_NAME = "supabase_config_prefs"
    private const val KEY_URL = "supabase_url"
    private const val KEY_ANON = "supabase_anon_key"

    var activeUrl: String = ""
        private set
    var activeAnonKey: String = ""
        private set

    private var retrofit: Retrofit? = null
    var api: SupabaseApi? = null
        private set

    // Session states
    var jwtToken: String? = null
    var currentUser: AuthUser? = null
    var currentUsername: String? = null

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedUrl = prefs.getString(KEY_URL, "") ?: ""
        val savedAnon = prefs.getString(KEY_ANON, "") ?: ""

        val envUrl = try { BuildConfig.SUPABASE_URL } catch (e: Exception) { "" }
        val envAnon = try { BuildConfig.SUPABASE_ANON_KEY } catch (e: Exception) { "" }

        activeUrl = when {
            savedUrl.isNotEmpty() -> savedUrl
            envUrl.isNotEmpty() && !envUrl.contains("your-supabase-project") -> envUrl
            else -> ""
        }

        activeAnonKey = when {
            savedAnon.isNotEmpty() -> savedAnon
            envAnon.isNotEmpty() && !envAnon.contains("your-anon-key") -> envAnon
            else -> ""
        }

        rebuildRetrofit()
    }

    fun updateCredentials(context: Context, url: String, anonKey: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_URL, url.trim())
            .putString(KEY_ANON, anonKey.trim())
            .apply()

        activeUrl = url.trim()
        activeAnonKey = anonKey.trim()
        rebuildRetrofit()
    }

    fun clearSavedCredentials(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        
        val envUrl = try { BuildConfig.SUPABASE_URL } catch (e: Exception) { "" }
        val envAnon = try { BuildConfig.SUPABASE_ANON_KEY } catch (e: Exception) { "" }
        
        activeUrl = if (envUrl.isNotEmpty() && !envUrl.contains("your-supabase-project")) envUrl else ""
        activeAnonKey = if (envAnon.isNotEmpty() && !envAnon.contains("your-anon-key")) envAnon else ""
        rebuildRetrofit()
    }

    private fun rebuildRetrofit() {
        if (activeUrl.isEmpty()) {
            retrofit = null
            api = null
            Log.w(TAG, "Retrofit init skipped: URL is empty.")
            return
        }

        val logger = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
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

            api = retrofit?.create(SupabaseApi::class.java)
            Log.d(TAG, "Retrofit build successful with endpoint: $activeUrl")
        } catch (e: Exception) {
            Log.e(TAG, "Error building Retrofit client", e)
            retrofit = null
            api = null
        }
    }

    fun isConfigured(): Boolean {
        return activeUrl.isNotEmpty() && activeAnonKey.isNotEmpty() && api != null
    }

    // Maps Username input into internal secure format Email address for GoTrue Auth
    fun formatUsernameToEmail(username: String): String {
        val sanitized = username.trim().lowercase(Locale.ROOT)
            .replace("[^a-z0-9]".toRegex(), "")
        return "$sanitized@journey-ielts.internal"
    }

    // AUTH ACTION: Sign Up
    suspend fun signUpWithUsername(username: String, password: String): Boolean {
        val apiService = api ?: return false
        val email = formatUsernameToEmail(username)
        val payload = AuthRequest(email = email, password = password)

        val response = apiService.signUp(activeAnonKey, payload)
        if (response.isSuccessful && response.body() != null) {
            val authResp = response.body()!!
            val user = authResp.user
            if (user != null) {
                // If token exists, store user session
                if (authResp.accessToken != null) {
                    jwtToken = authResp.accessToken
                }
                currentUser = user
                currentUsername = username

                // Create profile in public.users
                val token = authResp.accessToken ?: ""
                if (token.isNotEmpty()) {
                    try {
                        apiService.createUserProfile(
                            apiKey = activeAnonKey,
                            authHeader = "Bearer $token",
                            user = UserDb(id = user.id, username = username)
                        )
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to write user profile row in users table. Retrying using auth header if possible", e)
                    }
                }
                return true
            }
        } else {
            val errBody = response.errorBody()?.string() ?: ""
            Log.e(TAG, "Sign up error: ${response.code()} -> $errBody")
            throw Exception(errBody.ifEmpty { "Sign up failed (HTTP ${response.code()})" })
        }
        return false
    }

    // AUTH ACTION: Login
    suspend fun loginWithUsername(username: String, password: String): Boolean {
        val apiService = api ?: return false
        val email = formatUsernameToEmail(username)
        val payload = AuthRequest(email = email, password = password)

        val response = apiService.signIn(activeAnonKey, payload)
        if (response.isSuccessful && response.body() != null) {
            val authResp = response.body()!!
            jwtToken = authResp.accessToken
            currentUser = authResp.user
            
            // Try fetching profile username since user matches auth.users
            val token = authResp.accessToken ?: ""
            if (token.isNotEmpty() && authResp.user != null) {
                try {
                    val profileResp = apiService.getUserProfile(
                        apiKey = activeAnonKey,
                        authHeader = "Bearer $token",
                        filterId = "eq.${authResp.user.id}"
                    )
                    if (profileResp.isSuccessful && !profileResp.body().isNullOrEmpty()) {
                        currentUsername = profileResp.body()!![0].username
                    } else {
                        currentUsername = username
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error fetching user profile text, falling back to input username", e)
                    currentUsername = username
                }
            } else {
                currentUsername = username
            }
            return true
        } else {
            val errBody = response.errorBody()?.string() ?: ""
            Log.e(TAG, "Sign in error: ${response.code()} -> $errBody")
            throw Exception(errBody.ifEmpty { "Sign in failed" })
        }
    }

    // SIGN OUT SESSION
    fun logout() {
        jwtToken = null
        currentUser = null
        currentUsername = null
    }

    // ==========================================
    // DATABASE DATA HANDLERS (CRUD)
    // ==========================================

    suspend fun fetchScores(): List<ScoreDb> {
        val apiService = api ?: return emptyList()
        val token = jwtToken ?: return emptyList()
        
        val response = apiService.getScores(
            apiKey = activeAnonKey,
            authHeader = "Bearer $token"
        )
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
        val userId = currentUser?.id ?: return false

        val payload = score.copy(userId = userId)
        val response = apiService.saveScore(
            apiKey = activeAnonKey,
            authHeader = "Bearer $token",
            score = payload
        )
        return response.isSuccessful
    }

    suspend fun updateExisingScore(scoreId: String, score: ScoreDb): Boolean {
        val apiService = api ?: return false
        val token = jwtToken ?: return false
        val userId = currentUser?.id ?: return false

        val payload = score.copy(userId = userId, id = scoreId)
        val response = apiService.updateScore(
            apiKey = activeAnonKey,
            authHeader = "Bearer $token",
            scoreIdFilter = "eq.$scoreId",
            score = payload
        )
        return response.isSuccessful
    }

    suspend fun deleteScoreItem(scoreId: String): Boolean {
        val apiService = api ?: return false
        val token = jwtToken ?: return false

        val response = apiService.deleteScore(
            apiKey = activeAnonKey,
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

        val response = apiService.getVocabulary(
            apiKey = activeAnonKey,
            authHeader = "Bearer $token"
        )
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
        val userId = currentUser?.id ?: return false

        val payload = vocab.copy(userId = userId)
        val response = apiService.saveVocabulary(
            apiKey = activeAnonKey,
            authHeader = "Bearer $token",
            vocab = payload
        )
        return response.isSuccessful
    }

    suspend fun deleteVocabularyItem(vocabId: String): Boolean {
        val apiService = api ?: return false
        val token = jwtToken ?: return false

        val response = apiService.deleteVocabulary(
            apiKey = activeAnonKey,
            authHeader = "Bearer $token",
            vocabIdFilter = "eq.$vocabId"
        )
        return response.isSuccessful
    }
}
