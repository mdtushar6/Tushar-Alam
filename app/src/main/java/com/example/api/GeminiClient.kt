package com.example.api

import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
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
    val topK: Int? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>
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
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val service: GeminiApiService by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
        retrofit.create(GeminiApiService::class.java)
    }
}

object GeminiHelper {
    suspend fun generateCoachFeedback(
        scrollCount: Int,
        limit: Int,
        instagram: Int,
        facebook: Int,
        youtube: Int,
        tiktok: Int,
        language: String
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext if (language == "bn") {
                "দুঃখিত, জেমিনি এপিআই কি (API Key) সেট আপ করা নেই। অনুগ্রহ করে এআই স্টুডিও সিক্রেট প্যানেলে GEMINI_API_KEY যুক্ত করুন।"
            } else {
                "Sorry, the Gemini API Key is not configured. Please add GEMINI_API_KEY in the AI Studio Secrets panel."
            }
        }

        val prompt = if (language == "bn") {
            """
            আপনি ব্রেইনপাল (BrainPal) নামক একটি সোশ্যাল মিডিয়া আসক্তি নিরাময় অ্যাপের একজন এআই হ্যাবিট কোচ (AI Habit Coach)।
            ব্যবহারকারীর আজকের ডেটা:
            - মোট স্ক্রল: $scrollCount বার (সীমাবদ্ধতা: $limit বার)
            - ইনস্টাগ্রাম: $instagram স্ক্রল
            - ফেসবুক: $facebook স্ক্রল
            - ইউটিউব শর্টস: $youtube স্ক্রল
            - টিকটক: $tiktok স্ক্রল
            
            এই তথ্যের উপর ভিত্তি করে ব্যবহারকারীকে একটি অত্যন্ত সুন্দর, বন্ধুত্বপূর্ণ, অনুপ্রেরণাদায়ক এবং কার্যকর প্রতিক্রিয়া দিন (বাংলায়)। তাকে স্ক্রলিং কমানোর জন্য বাস্তবসম্মত ৩টি টিপস দিন। তার স্ক্রলিং সীমা অতিক্রম করার ঝুঁকির কথা সংক্ষেপে বলুন।
            """.trimIndent()
        } else {
            """
            You are the AI Habit Coach for 'BrainPal', an Android app designed to combat social media scrolling addiction.
            User's scrolling data for today:
            - Total scrolls: $scrollCount (Daily Limit: $limit)
            - Instagram: $instagram scrolls
            - Facebook: $facebook scrolls
            - YouTube Shorts: $youtube scrolls
            - TikTok: $tiktok scrolls
            
            Based on this data, provide highly motivational, empathetic, and actionable feedback in English. Suggest 3 concrete real-life tips to replace scrolling (e.g., puzzles, walk, reading) and warn them gently about social media hooks.
            """.trimIndent()
        }

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            systemInstruction = Content(parts = listOf(Part(text = "You are a professional, motivational psychology coach who speaks beautifully.")))
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "No advice available at this moment."
        } catch (e: Exception) {
            "Error: ${e.localizedMessage}"
        }
    }

    suspend fun generateQuickMotivation(language: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext if (language == "bn") {
                "আপনার ভবিষ্যৎ আপনার আজকের অভ্যাসের উপর নির্ভর করে।"
            } else {
                "Your future is created by what you do today, not tomorrow."
            }
        }

        val prompt = if (language == "bn") {
            "সোশ্যাল মিডিয়া স্ক্রলিংয়ের আসক্তি কাটিয়ে পড়ালেখা বা অন্য প্রোডাক্টিভ কাজে মনোযোগ দিতে অনুপ্রাণিত করে এমন একটি চমৎকার ১ লাইনের কোটেশন দিন।"
        } else {
            "Give a powerful, 1-line motivational quote to inspire someone to stop doom-scrolling social media and focus on real life."
        }

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt))))
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "Focus on what matters."
        } catch (e: Exception) {
            if (language == "bn") "মনোযোগ দিন আপনার স্বাস্থ্যের প্রতি।" else "Focus on what truly matters."
        }
    }
}
