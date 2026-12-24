package ir.darsnegar.ai.domain.llm

import kotlinx.serialization.Serializable

/**
 * Provider-independent LLM interface for educational content generation.
 * Supports multiple backends: OpenAI, Anthropic, local Ollama, etc.
 */
interface LlmProvider {
    suspend fun generateScript(request: ScriptRequest): LlmResponse
    suspend fun analyzePronunciation(request: PronunciationRequest): PronunciationResponse
    suspend fun generateAssessment(request: AssessmentRequest): AssessmentResponse
    fun isAvailable(): Boolean
    fun getProviderName(): String
}

@Serializable
data class ScriptRequest(
    val lessonTitle: String,
    val subject: String,
    val grade: String,
    val originalText: String,
    val objectives: List<String>,
    val concepts: List<String>,
    val teacherNote: String = "",
    val targetDurationSec: Int = 60,
    val style: String = "friendly_teacher",
)

@Serializable
data class LlmResponse(
    val scenes: List<GeneratedScene>,
    val visualSuggestions: List<String>,
    val reviewQuestions: List<String>,
    val engineNote: String,
    val success: Boolean = true,
    val error: String? = null,
)

@Serializable
data class GeneratedScene(
    val title: String,
    val narration: String,
    val bullets: List<String>,
    val visualKind: String,
    val durationSec: Float,
)

@Serializable
data class PronunciationRequest(
    val text: String,
    val audioPath: String,
    val language: String = "fa-IR",
)

@Serializable
data class PronunciationResponse(
    val score: Float,
    val issues: List<PronunciationIssue>,
    val suggestions: List<String>,
)

@Serializable
data class PronunciationIssue(
    val word: String,
    val startMs: Long,
    val endMs: Long,
    val issue: String,
    val suggestion: String,
)

@Serializable
data class AssessmentRequest(
    val lessonContent: String,
    val objectives: List<String>,
    val questionCount: Int = 5,
    val difficulty: String = "medium",
)

@Serializable
data class AssessmentResponse(
    val questions: List<GeneratedQuestion>,
    val success: Boolean = true,
)

@Serializable
data class GeneratedQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val kind: String = "multiple_choice",
)
