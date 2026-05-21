package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// ==========================================
// GEMINI API DATA MODELS
// ==========================================

data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig? = null
)

data class GeminiContent(
    val parts: List<GeminiPart>
)

data class GeminiPart(
    val text: String
)

data class GeminiGenerationConfig(
    val responseMimeType: String? = null,
    val temperature: Float? = null
)

data class GeminiResponse(
    val candidates: List<GeminiCandidate>?
)

data class GeminiCandidate(
    val content: GeminiContent?
)

// ==========================================
// STRUCTURED GEMINI RESPONSES
// ==========================================

data class VocabSynonymBand(
    val synonym: String,
    val partOfSpeech: String,
    val meaning: String,
    val collocations: List<String>,
    val exampleSentence: String
)

data class VocabResponse(
    val word: String,
    val band6: VocabSynonymBand,
    val band7: VocabSynonymBand,
    val band8: VocabSynonymBand,
    val band9: VocabSynonymBand
)

data class CustomSentencesResponse(
    val band6: String,
    val band7: String,
    val band8: String,
    val band9: String
)

data class InsightsResponse(
    val insights: List<String>
)

// ==========================================
// GEMINI REST SERVICE CONTRACT
// ==========================================

interface GeminiApi {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): Response<GeminiResponse>
}

// ==========================================
// GEMINI CLIENT PROVIDER
// ==========================================

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private var api: GeminiApi? = null
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    init {
        rebuildClient()
    }

    private fun rebuildClient() {
        val logger = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        // Configure OkHttpClient with generous timeouts for Gemini inference
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .addInterceptor(logger)
            .build()

        try {
            val retrofit = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()

            api = retrofit.create(GeminiApi::class.java)
            Log.d(TAG, "Gemini Retrofit build successful.")
        } catch (e: Exception) {
            Log.e(TAG, "Error building Gemini API client", e)
        }
    }

    fun getApiKey(): String {
        return try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }.trim()
    }

    fun isConfigured(): Boolean {
        val key = getApiKey()
        return key.isNotEmpty() && !key.contains("MY_GEMINI_API_KEY") && api != null
    }

    private fun cleanJsonResponse(raw: String): String {
        var cleaned = raw.trim()
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substringAfter("```json")
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substringAfter("```")
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substringBeforeLast("```")
        }
        return cleaned.trim()
    }

    // Features 1: synonym generator prompt
    suspend fun generateSynonyms(inputText: String): VocabResponse {
        val activeApi = api ?: throw Exception("Gemini client not initialized")
        val apiKey = getApiKey()
        if (apiKey.isEmpty() || apiKey.contains("MY_GEMINI_API_KEY")) {
            throw Exception("Gemini API key is unconfigured. Set it in local secrets.")
        }

        val prompt = """
            You are an expert IELTS vocabulary tutor. The student enters a word, phrase, or sentence: '$inputText'.
            Generate equivalent synonyms of this word/phrase/sentence representing Band 6, Band 7, Band 8, and Band 9 levels.
            For each band, provide:
            1. The Synonym (rephrased word or phrase).
            2. Part of Speech of the synonym (like Adjective, Noun, Verb, etc.).
            3. Meaning (concise explanation).
            4. Typical English Collocations (3 list items).
            5. A high-quality IELTS-style example sentence showcasing that band's synonym.

            Format your output strictly as a JSON object, with the exact structure:
            {
              "word": "$inputText",
              "band6": { "synonym": "...", "partOfSpeech": "...", "meaning": "...", "collocations": ["...", "...", "..."], "exampleSentence": "..." },
              "band7": { "synonym": "...", "partOfSpeech": "...", "meaning": "...", "collocations": ["...", "...", "..."], "exampleSentence": "..." },
              "band8": { "synonym": "...", "partOfSpeech": "...", "meaning": "...", "collocations": ["...", "...", "..."], "exampleSentence": "..." },
              "band9": { "synonym": "...", "partOfSpeech": "...", "meaning": "...", "collocations": ["...", "...", "..."], "exampleSentence": "..." }
            }
            Do not return any markdown wraps, backticks, or text before/after the JSON. Ensure it is valid JSON.
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(parts = listOf(GeminiPart(text = prompt)))
            ),
            generationConfig = GeminiGenerationConfig(responseMimeType = "application/json", temperature = 0.2f)
        )

        val response = activeApi.generateContent(apiKey, request)
        if (response.isSuccessful && response.body() != null) {
            val choice = response.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
            val cleanedJson = cleanJsonResponse(choice)
            try {
                val adapter = moshi.adapter(VocabResponse::class.java)
                return adapter.fromJson(cleanedJson) ?: throw Exception("JSON conversion returned null.")
            } catch (jsonEx: Exception) {
                Log.e(TAG, "Moshi parsing failed. Raw response: $choice", jsonEx)
                throw Exception("Failed to parse Gemini JSON output. Raw text: $choice")
            }
        } else {
            val errBody = response.errorBody()?.string() ?: ""
            throw Exception("Gemini request failed: ${response.code()} -> $errBody")
        }
    }

    // Feature 3: AI sentence generator prompt
    suspend fun generateCustomSentences(word: String): CustomSentencesResponse {
        val activeApi = api ?: throw Exception("Gemini client not initialized")
        val apiKey = getApiKey()
        if (apiKey.isEmpty() || apiKey.contains("MY_GEMINI_API_KEY")) {
            throw Exception("Gemini API key is unconfigured. Set it in local secrets.")
        }

        val prompt = """
            You are an expert IELTS tutor. Generate four custom sample sentences of increasing IELTS score quality (Band 6, Band 7, Band 8, and Band 9) incorporating or rephrasing the vocabulary word/phrase/sentence: '$word'.
            Format the output strictly as a JSON object with this exact structure:
            {
              "band6": "simple standard sentence containing word",
              "band7": "improved structured sentence with standard connectors",
              "band8": "sophisticated contextual sentence using academic grammar structures",
              "band9": "highly natural, elegant native-level sentence with rich vocabulary"
            }
            Do not return any backticks or markdown wraps. Valid JSON only.
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(parts = listOf(GeminiPart(text = prompt)))
            ),
            generationConfig = GeminiGenerationConfig(responseMimeType = "application/json", temperature = 0.2f)
        )

        val response = activeApi.generateContent(apiKey, request)
        if (response.isSuccessful && response.body() != null) {
            val choice = response.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
            val cleanedJson = cleanJsonResponse(choice)
            try {
                val adapter = moshi.adapter(CustomSentencesResponse::class.java)
                return adapter.fromJson(cleanedJson) ?: throw Exception("JSON conversion returned null.")
            } catch (jsonEx: Exception) {
                Log.e(TAG, "Moshi writing custom sentences parsing failed. Raw: $choice", jsonEx)
                throw Exception("Failed to parse custom sentences JSON mapping.")
            }
        } else {
            val errBody = response.errorBody()?.string() ?: ""
            throw Exception("Sentence generator call failed: ${response.code()}")
        }
    }

    // Feature 5: AI Score insights prompt
    suspend fun analyzeProgressInsights(scoresTextList: String): InsightsResponse {
        val activeApi = api ?: throw Exception("Gemini client not initialized")
        val apiKey = getApiKey()
        if (apiKey.isEmpty() || apiKey.contains("MY_GEMINI_API_KEY")) {
            throw Exception("Gemini API key is unconfigured. Set it in local secrets.")
        }

        val prompt = """
            You are an expert IELTS coach analyzing this student's score history log:
            $scoresTextList
            
            Provide 3 concise, highly personal, and actionable coaching insights or trend analysis sentences based strictly on their progress (discuss specific skills like Reading, Listening, speaking or writing, study hours, or dates if visible).
            We want exact, professional analytical feedback like:
            - 'Listening improved by 0.5 over 2 weeks with continuous auditory trial drills.'
            - 'Writing Task 2 shows inconsistent progress, indicating a need for stable thesis structures.'
            - 'Reading has steady growth due to systematic speed-skimming practices.'

            Format the response strictly as a JSON object with this exact structure:
            {
              "insights": [
                "insight sentence 1",
                "insight sentence 2",
                "insight sentence 3"
              ]
            }
            Valid JSON only. No markdown formatting, tags, or surrounding texts.
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(parts = listOf(GeminiPart(text = prompt)))
            ),
            generationConfig = GeminiGenerationConfig(responseMimeType = "application/json", temperature = 0.3f)
        )

        val response = activeApi.generateContent(apiKey, request)
        if (response.isSuccessful && response.body() != null) {
            val choice = response.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
            val cleanedJson = cleanJsonResponse(choice)
            try {
                val adapter = moshi.adapter(InsightsResponse::class.java)
                return adapter.fromJson(cleanedJson) ?: throw Exception("JSON Conversion failed")
            } catch (jsonEx: Exception) {
                Log.e(TAG, "Moshi insights parsing failed", jsonEx)
                throw Exception("Failed to parse progress feedback analytics insights.")
            }
        } else {
            val errBody = response.errorBody()?.string() ?: ""
            throw Exception("Insights service call failure: ${response.code()}")
        }
    }
}
