package com.example.data.api

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import com.example.BuildConfig
import com.example.data.database.QuizQuestionData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// --- Gemini API Request & Response Models ---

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
    val text: String? = null,
    val inlineData: InlineData? = null
)

@JsonClass(generateAdapter = true)
data class InlineData(
    val mimeType: String,
    val data: String // Base64 encoded image content
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val responseMimeType: String? = null, // Set to "application/json" for JSON mode
    val temperature: Float? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>?
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content?
)

// --- Custom Parsed Models ---

@JsonClass(generateAdapter = true)
data class ScannedNoteResult(
    val title: String,
    val topic: String,
    val content: String,
    val summary: String
)

@JsonClass(generateAdapter = true)
data class QuizQuestionParsed(
    val question: String,
    val options: List<String>,
    val correctIndex: Int
)

@JsonClass(generateAdapter = true)
data class FlashcardParsed(
    val question: String,
    val answer: String
)

// --- Retrofit Service ---

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

// --- Retrofit Client ---

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val service: GeminiApiService by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
        retrofit.create(GeminiApiService::class.java)
    }

    // JSON parsing helper adapters
    val scannedNoteAdapter = moshi.adapter(ScannedNoteResult::class.java)
    val quizListAdapter = moshi.adapter<List<QuizQuestionParsed>>(
        Types.newParameterizedType(List::class.java, QuizQuestionParsed::class.java)
    )
    val flashcardListAdapter = moshi.adapter<List<FlashcardParsed>>(
        Types.newParameterizedType(List::class.java, FlashcardParsed::class.java)
    )
}

// --- Gemini API Manager ---

object GeminiApiManager {

    private fun getApiKey(): String {
        return BuildConfig.GEMINI_API_KEY
    }

    suspend fun scanNote(imageUriBase64: String?, rawText: String?): ScannedNoteResult? = withContext(Dispatchers.IO) {
        val prompt = """
            Analyze this study material (either from the scanned image or text provided below) and extract the key information.
            Create a structured study note with:
            1. An appropriate concise title.
            2. A general category or topic (e.g., Biology, Physics, Calculus, US History, World Literature, Computer Science).
            3. Fully extracted, clean, and organized study notes.
            4. A concise, comprehensive summary explaining the primary concepts clearly.
            
            Format your entire response as a single valid JSON object with the following schema:
            {
              "title": "Concise Title",
              "topic": "Topic/Subject Name",
              "content": "Fully structured notes with headers and key terms",
              "summary": "Clear, readable summary of concepts"
            }
            Do not include any wrapping markdown formatting like ```json ... ```. Just return raw JSON.
        """.trimIndent()

        val parts = mutableListOf<Part>()
        if (imageUriBase64 != null) {
            parts.add(Part(inlineData = InlineData(mimeType = "image/jpeg", data = imageUriBase64)))
        }
        if (rawText != null) {
            parts.add(Part(text = "Raw study material:\n$rawText"))
        }
        parts.add(Part(text = prompt))

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = parts)),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.4f
            )
        )

        try {
            val response = RetrofitClient.service.generateContent(getApiKey(), request)
            val jsonString = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonString != null) {
                RetrofitClient.scannedNoteAdapter.fromJson(jsonString)
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun generateFlashcards(noteContent: String, noteTopic: String): List<FlashcardParsed> = withContext(Dispatchers.IO) {
        val prompt = """
            Based on the following study note content about "$noteTopic", generate 5 to 8 high-quality study flashcards.
            Each flashcard should have:
            - A concise question that tests a core concept.
            - A clear, descriptive, and accurate answer on the other side.
            
            Format your entire response as a single valid JSON array of objects with the following schema:
            [
              {
                "question": "Question here?",
                "answer": "Answer here"
              }
            ]
            Do not include any wrapping markdown formatting like ```json ... ```. Just return raw JSON.
            Study notes:
            $noteContent
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.5f
            )
        )

        try {
            val response = RetrofitClient.service.generateContent(getApiKey(), request)
            val jsonString = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonString != null) {
                RetrofitClient.flashcardListAdapter.fromJson(jsonString) ?: emptyList()
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun generateQuiz(noteContent: String, noteTopic: String): List<QuizQuestionParsed> = withContext(Dispatchers.IO) {
        val prompt = """
            Based on the following study note content about "$noteTopic", generate an interactive multiple-choice quiz of 5 to 6 questions.
            Each question must have:
            - A clear question testing understanding.
            - Exactly 4 options to choose from.
            - The index of the correct option (0, 1, 2, or 3).
            
            Format your entire response as a single valid JSON array of objects with the following schema:
            [
              {
                "question": "What is ...?",
                "options": ["Option A", "Option B", "Option C", "Option D"],
                "correctIndex": 0
              }
            ]
            Do not include any wrapping markdown formatting like ```json ... ```. Just return raw JSON.
            Study notes:
            $noteContent
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.6f
            )
        )

        try {
            val response = RetrofitClient.service.generateContent(getApiKey(), request)
            val jsonString = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonString != null) {
                RetrofitClient.quizListAdapter.fromJson(jsonString) ?: emptyList()
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun generatePersonalizedRevision(weakTopicsList: List<String>, sampleQuestions: List<String>): List<FlashcardParsed> = withContext(Dispatchers.IO) {
        val topicsString = weakTopicsList.joinToString(", ")
        val questionsString = sampleQuestions.joinToString("\n")
        val prompt = """
            The student is currently struggling or scored low in the following academic topics: $topicsString.
            Here are some example concepts or questions they missed:
            $questionsString
            
            Your job is to generate a personalized revision list of 5 high-impact, conceptual flashcards designed specifically to address these conceptual gaps.
            Each card should target a common misunderstanding and explain the concept in a simple, supportive, and extremely clear way.
            
            Format your entire response as a single valid JSON array of objects with the following schema:
            [
              {
                "question": "Conceptual clarification question?",
                "answer": "Simple, rich, supportive explanation addressing the weakness"
              }
            ]
            Do not include any wrapping markdown formatting like ```json ... ```. Just return raw JSON.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.6f
            )
        )

        try {
            val response = RetrofitClient.service.generateContent(getApiKey(), request)
            val jsonString = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonString != null) {
                RetrofitClient.flashcardListAdapter.fromJson(jsonString) ?: emptyList()
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}
