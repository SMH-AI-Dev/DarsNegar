package ir.darsnegar.ai.domain.llm

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * OpenAI GPT integration for educational script generation.
 * Requires API key to be provided via secure backend or BuildConfig.
 */
class OpenAiProvider(
    private val apiKey: String,
    private val model: String = "gpt-4o-mini",
) : LlmProvider {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val baseUrl = "https://api.openai.com/v1/chat/completions"

    override suspend fun generateScript(request: ScriptRequest): LlmResponse = withContext(Dispatchers.IO) {
        try {
            val systemPrompt = buildSystemPrompt()
            val userPrompt = buildUserPrompt(request)
            
            val requestBody = """
                {
                    "model": "$model",
                    "messages": [
                        {"role": "system", "content": ${json.encodeToString(systemPrompt)}},
                        {"role": "user", "content": ${json.encodeToString(userPrompt)}}
                    ],
                    "temperature": 0.7,
                    "max_tokens": 2000,
                    "response_format": {"type": "json_object"}
                }
            """.trimIndent()

            val response = client.newCall(
                Request.Builder()
                    .url(baseUrl)
                    .addHeader("Authorization", "Bearer $apiKey")
                    .addHeader("Content-Type", "application/json")
                    .post(requestBody.toRequestBody("application/json".toMediaType()))
                    .build()
            ).execute()

            if (!response.isSuccessful) {
                return@withContext LlmResponse(
                    scenes = emptyList(),
                    visualSuggestions = emptyList(),
                    reviewQuestions = emptyList(),
                    engineNote = "OpenAI API error: ${response.code}",
                    success = false,
                    error = response.body?.string(),
                )
            }

            val responseBody = response.body?.string() ?: return@withContext createErrorResponse("Empty response")
            parseScriptResponse(responseBody)
        } catch (e: Exception) {
            Log.e("OpenAiProvider", "Script generation failed", e)
            createErrorResponse(e.message ?: "Unknown error")
        }
    }

    override suspend fun analyzePronunciation(request: PronunciationRequest): PronunciationResponse {
        // Whisper API integration would go here
        return PronunciationResponse(
            score = 0f,
            issues = emptyList(),
            suggestions = listOf("Pronunciation analysis requires Whisper API integration"),
        )
    }

    override suspend fun generateAssessment(request: AssessmentRequest): AssessmentResponse = withContext(Dispatchers.IO) {
        try {
            val prompt = """
                Generate ${request.questionCount} multiple-choice questions in Persian for this lesson:
                ${request.lessonContent}
                
                Objectives: ${request.objectives.joinToString(", ")}
                Difficulty: ${request.difficulty}
                
                Return JSON with format:
                {
                    "questions": [
                        {
                            "question": "...",
                            "options": ["...", "...", "...", "..."],
                            "correctIndex": 0,
                            "explanation": "..."
                        }
                    ]
                }
            """.trimIndent()

            val requestBody = """
                {
                    "model": "$model",
                    "messages": [{"role": "user", "content": ${json.encodeToString(prompt)}}],
                    "temperature": 0.5,
                    "response_format": {"type": "json_object"}
                }
            """.trimIndent()

            val response = client.newCall(
                Request.Builder()
                    .url(baseUrl)
                    .addHeader("Authorization", "Bearer $apiKey")
                    .post(requestBody.toRequestBody("application/json".toMediaType()))
                    .build()
            ).execute()

            if (response.isSuccessful) {
                val body = response.body?.string() ?: "{}"
                parseAssessmentResponse(body)
            } else {
                AssessmentResponse(questions = emptyList(), success = false)
            }
        } catch (e: Exception) {
            Log.e("OpenAiProvider", "Assessment generation failed", e)
            AssessmentResponse(questions = emptyList(), success = false)
        }
    }

    override fun isAvailable(): Boolean = apiKey.isNotBlank() && apiKey != "YOUR_API_KEY"

    override fun getProviderName(): String = "OpenAI $model"

    private fun buildSystemPrompt(): String = """
        You are an expert Persian educational content creator for Iranian elementary school teachers.
        Create engaging video scripts that:
        1. Use simple, age-appropriate Persian language
        2. Include real-life examples students can relate to
        3. Break down complex concepts into steps
        4. Suggest visual representations for each concept
        5. End with review questions
        
        Output must be valid JSON with this structure:
        {
            "scenes": [
                {
                    "title": "صحنه عنوان",
                    "narration": "متن روایت به فارسی",
                    "bullets": ["نکته ۱", "نکته ۲"],
                    "visualKind": "CONCEPT|STEPS|EXAMPLE|SUMMARY",
                    "durationSec": 8.0
                }
            ],
            "visualSuggestions": ["پیشنهاد تصویری ۱", "پیشنهاد ۲"],
            "reviewQuestions": ["سوال ۱", "سوال ۲"]
        }
    """.trimIndent()

    private fun buildUserPrompt(request: ScriptRequest): String = """
        درس: ${request.lessonTitle}
        موضوع: ${request.subject}
        پایه: ${request.grade}
        
        متن اصلی کتاب:
        ${request.originalText}
        
        اهداف یادگیری:
        ${request.objectives.joinToString("\n") { "- $it" }}
        
        مفاهیم کلیدی:
        ${request.concepts.joinToString("\n") { "- $it" }}
        
        ${if (request.teacherNote.isNotBlank()) "یادداشت معلم: ${request.teacherNote}" else ""}
        
        مدت زمان هدف: ${request.targetDurationSec} ثانیه
        سبک: ${request.style}
        
        لطفاً یک سناریوی ویدیویی آموزشی جذاب به زبان فارسی بساز.
    """.trimIndent()

    private fun parseScriptResponse(responseBody: String): LlmResponse {
        return try {
            // Parse OpenAI response structure
            val content = extractContentFromOpenAiResponse(responseBody)
            // Parse the JSON content into LlmResponse
            json.decodeFromString<LlmResponse>(content)
        } catch (e: Exception) {
            Log.e("OpenAiProvider", "Failed to parse response", e)
            createErrorResponse("Parse error: ${e.message}")
        }
    }

    private fun parseAssessmentResponse(responseBody: String): AssessmentResponse {
        return try {
            val content = extractContentFromOpenAiResponse(responseBody)
            json.decodeFromString<AssessmentResponse>(content)
        } catch (e: Exception) {
            AssessmentResponse(questions = emptyList(), success = false)
        }
    }

    private fun extractContentFromOpenAiResponse(responseBody: String): String {
        // Extract the "content" field from OpenAI's response structure
        val contentMarker = "\"content\":"
        val startIndex = responseBody.indexOf(contentMarker)
        if (startIndex == -1) return responseBody
        
        val contentStart = responseBody.indexOf("\"", startIndex + contentMarker.length) + 1
        val contentEnd = responseBody.indexOf("\"", contentStart)
        return responseBody.substring(contentStart, contentEnd)
            .replace("\\n", "\n")
            .replace("\\\"", "\"")
    }

    private fun createErrorResponse(error: String) = LlmResponse(
        scenes = emptyList(),
        visualSuggestions = emptyList(),
        reviewQuestions = emptyList(),
        engineNote = "Error: $error",
        success = false,
        error = error,
    )
}
