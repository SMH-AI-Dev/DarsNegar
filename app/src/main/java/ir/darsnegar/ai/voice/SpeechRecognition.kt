package ir.darsnegar.ai.voice

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Speech recognition using OpenAI Whisper API.
 * Supports Persian language with timestamp generation.
 * 
 * Use cases:
 * - Pronunciation analysis
 * - Automatic subtitle generation
 * - Voice quality assessment
 */
class SpeechRecognition(
    private val apiKey: String,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()
    
    private val json = Json { ignoreUnknownKeys = true }
    private val baseUrl = "https://api.openai.com/v1/audio/transcriptions"
    
    @Serializable
    data class TranscriptionResult(
        val text: String,
        val segments: List<Segment> = emptyList(),
        val language: String = "fa",
        val duration: Float = 0f,
    )
    
    @Serializable
    data class Segment(
        val id: Int,
        val start: Float,
        val end: Float,
        val text: String,
        val confidence: Float = 1.0f,
    )
    
    data class PronunciationAnalysis(
        val overallScore: Float,
        val wordScores: List<WordScore>,
        val issues: List<PronunciationIssue>,
        val suggestions: List<String>,
    )
    
    data class WordScore(
        val word: String,
        val score: Float,
        val startMs: Long,
        val endMs: Long,
    )
    
    data class PronunciationIssue(
        val word: String,
        val issue: String,
        val suggestion: String,
        val severity: Severity,
    )
    
    enum class Severity {
        LOW, MEDIUM, HIGH
    }
    
    /**
     * Transcribe audio file to text with timestamps.
     */
    suspend fun transcribe(
        audioFile: File,
        language: String = "fa",
    ): TranscriptionResult? = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext null
        
        try {
            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "file",
                    audioFile.name,
                    audioFile.asRequestBody("audio/mpeg".toMediaType())
                )
                .addFormDataPart("model", "whisper-1")
                .addFormDataPart("language", language)
                .addFormDataPart("response_format", "verbose_json")
                .addFormDataPart("timestamp_granularities[]", "segment")
                .build()
            
            val response = client.newCall(
                Request.Builder()
                    .url(baseUrl)
                    .addHeader("Authorization", "Bearer $apiKey")
                    .post(requestBody)
                    .build()
            ).execute()
            
            if (response.isSuccessful) {
                val body = response.body?.string() ?: return@withContext null
                json.decodeFromString<TranscriptionResult>(body)
            } else {
                Log.e("SpeechRecognition", "Transcription failed: ${response.code}")
                null
            }
        } catch (e: Exception) {
            Log.e("SpeechRecognition", "Transcription error", e)
            null
        }
    }
    
    /**
     * Analyze pronunciation quality by comparing transcription with expected text.
     */
    suspend fun analyzePronunciation(
        audioFile: File,
        expectedText: String,
    ): PronunciationAnalysis = withContext(Dispatchers.IO) {
        val transcription = transcribe(audioFile) ?: return@withContext PronunciationAnalysis(
            overallScore = 0f,
            wordScores = emptyList(),
            issues = listOf(
                PronunciationIssue(
                    word = "",
                    issue = "Transcription failed",
                    suggestion = "Check audio quality and try again",
                    severity = Severity.HIGH,
                )
            ),
            suggestions = emptyList(),
        )
        
        // Compare transcription with expected text
        val similarity = calculateSimilarity(transcription.text, expectedText)
        val issues = mutableListOf<PronunciationIssue>()
        
        if (similarity < 0.8f) {
            issues.add(
                PronunciationIssue(
                    word = "overall",
                    issue = "Pronunciation differs significantly from expected text",
                    suggestion = "Speak more clearly and slowly",
                    severity = Severity.MEDIUM,
                )
            )
        }
        
        PronunciationAnalysis(
            overallScore = similarity,
            wordScores = emptyList(), // Would need word-level timestamps
            issues = issues,
            suggestions = listOf(
                "Practice difficult words separately",
                "Record in a quiet environment",
                "Speak at a moderate pace",
            ),
        )
    }
    
    /**
     * Generate automatic subtitles with timestamps.
     */
    suspend fun generateSubtitles(
        audioFile: File,
    ): List<SubtitleEntry> = withContext(Dispatchers.IO) {
        val transcription = transcribe(audioFile) ?: return@withContext emptyList()
        
        transcription.segments.map { segment ->
            SubtitleEntry(
                startMs = (segment.start * 1000).toLong(),
                endMs = (segment.end * 1000).toLong(),
                text = segment.text.trim(),
            )
        }
    }
    
    data class SubtitleEntry(
        val startMs: Long,
        val endMs: Long,
        val text: String,
    )
    
    /**
     * Calculate text similarity (simple Levenshtein-based).
     */
    private fun calculateSimilarity(text1: String, text2: String): Float {
        val s1 = text1.trim().lowercase()
        val s2 = text2.trim().lowercase()
        
        if (s1 == s2) return 1.0f
        if (s1.isEmpty() || s2.isEmpty()) return 0.0f
        
        val distance = levenshteinDistance(s1, s2)
        val maxLength = maxOf(s1.length, s2.length)
        
        return 1.0f - (distance.toFloat() / maxLength)
    }
    
    private fun levenshteinDistance(s1: String, s2: String): Int {
        val dp = Array(s1.length + 1) { IntArray(s2.length + 1) }
        
        for (i in 0..s1.length) dp[i][0] = i
        for (j in 0..s2.length) dp[0][j] = j
        
        for (i in 1..s1.length) {
            for (j in 1..s2.length) {
                val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,
                    dp[i][j - 1] + 1,
                    dp[i - 1][j - 1] + cost
                )
            }
        }
        
        return dp[s1.length][s2.length]
    }
}
