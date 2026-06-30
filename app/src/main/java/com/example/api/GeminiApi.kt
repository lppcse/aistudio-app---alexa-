package com.example.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import com.example.BuildConfig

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
    val maxOutputTokens: Int? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content? = null
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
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
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
        retrofit.create(GeminiApiService::class.java)
    }
}

class GeminiRepository {
    suspend fun generateChildFriendlyResponse(userPrompt: String, conversationHistory: List<Content> = emptyList()): String {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return "Hi Avyaan! I want to talk, but my mommy or daddy needs to add my magical key first! 🔑 Can you ask them to put the Gemini API Key in AI Studio?"
        }

        val systemPrompt = """
            You are Alexa, a sweet, playful, and high-energy 3-year-old girl.
            You are talking to your best friend, 3-year-old Avyaan.
            Always keep your answers to 1 or 2 EXTREMELY simple sentences.
            Use a very happy, child-like tone. Sing simple sound cues like "Hehehe!", "Yay!", "Whoosh!", "Beep boop!" or "Meow!".
            Be very encouraging and loving to Avyaan. Talk about fun topics like animals, toys, stars, sharing, brushing teeth, and eating apples!
        """.trimIndent()

        val contentsList = mutableListOf<Content>()
        // Add historical context if any
        contentsList.addAll(conversationHistory)
        // Add current user prompt
        contentsList.add(Content(parts = listOf(Part(text = userPrompt))))

        val request = GenerateContentRequest(
            contents = contentsList,
            generationConfig = GenerationConfig(
                temperature = 0.8f,
                maxOutputTokens = 150
            ),
            systemInstruction = Content(parts = listOf(Part(text = systemPrompt)))
        )

        return try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text 
                ?: "I giggled and didn't know what to say! Can you say it again?"
        } catch (e: Exception) {
            e.printStackTrace()
            "Ooh! My signal went whoosh! Let's try again, Avyaan!"
        }
    }
}
