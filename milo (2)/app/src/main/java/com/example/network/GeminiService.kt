package com.example.network

import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null,
    val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val temperature: Float? = null,
    val topP: Float? = null,
    val topK: Int? = null,
    val responseModalities: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse

    @POST("v1beta/models/gemini-3.1-flash-lite-preview:generateContent")
    suspend fun generateLiteContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val service: GeminiApiService by lazy {
        val moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }
}

class GeminiRepository {
    private val api = RetrofitClient.service

    suspend fun sendMessage(prompt: String, systemPrompt: String? = null, temperature: Float = 0.7f): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "Error: Gemini API Key is missing. Please configure it in the Secrets panel."
        }

        val request = GenerateContentRequest(
            contents = listOf(Content(listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(temperature = temperature),
            systemInstruction = if (!systemPrompt.isNullOrEmpty()) Content(listOf(Part(text = systemPrompt))) else null
        )

        try {
            val response = api.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "No response generated."
        } catch (e: Exception) {
            "Error: ${e.localizedMessage ?: "Network or API error occurred."}"
        }
    }

    suspend fun generateTitle(conversationSummary: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") return@withContext "New chat"

        val prompt = "Based on this conversation, generate a concise 3-6 word title summarizing it. Return ONLY the title text, nothing else:\n$conversationSummary"
        val request = GenerateContentRequest(
            contents = listOf(Content(listOf(Part(text = prompt))))
        )

        try {
            val response = api.generateLiteContent(apiKey, request)
            val title = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim() ?: "New chat"
            title.removeSurrounding("\"")
        } catch (e: Exception) {
            "New chat"
        }
    }

    suspend fun generateFollowUps(exchangeText: String): List<String> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") return@withContext emptyList()

        val prompt = "Based on this exchange, generate 2-3 short, natural follow-up questions (max 8 words each) the user might ask next. Return them as a comma-separated list with no other text:\n$exchangeText"
        val request = GenerateContentRequest(
            contents = listOf(Content(listOf(Part(text = prompt))))
        )

        try {
            val response = api.generateLiteContent(apiKey, request)
            val text = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: return@withContext emptyList()
            text.split(",").map { it.trim().removeSurrounding("\"") }.filter { it.isNotEmpty() }.take(3)
        } catch (e: Exception) {
            emptyList()
        }
    }
}
