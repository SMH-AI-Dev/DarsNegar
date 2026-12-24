package ir.darsnegar.ai.voice.provider

import ir.darsnegar.ai.data.model.VoiceInfo
import java.io.File

/**
 * Provider-independent voice synthesis interface.
 * Supports multiple TTS backends: Azure, Google Cloud, ElevenLabs, Coqui, Android system.
 */
interface VoiceProvider {
    suspend fun listVoices(): List<VoiceInfo>
    suspend fun previewVoice(voiceId: String, sampleText: String): File?
    suspend fun synthesizeSpeech(text: String, voiceId: String, outputFile: File): Boolean
    suspend fun cloneVoice(sampleFiles: List<File>, voiceName: String, consent: VoiceConsent): CloneVoiceResult
    suspend fun verifyVoiceOwnership(voiceId: String): Boolean
    suspend fun getVoiceCapabilities(voiceId: String): VoiceCapabilities
    suspend fun getJobStatus(jobId: String): JobStatus
    suspend fun deleteVoice(voiceId: String): Boolean
    suspend fun estimateUsage(text: String): UsageEstimate
    
    fun isAvailable(): Boolean
    fun getProviderName(): String
    fun requiresBackend(): Boolean
}

data class VoiceConsent(
    val teacherId: String,
    val teacherName: String,
    val consentGiven: Boolean,
    val consentTimestamp: Long,
    val ipAddress: String = "",
    val signature: String = "",
)

sealed class CloneVoiceResult {
    data class Success(val voiceId: String, val jobId: String, val estimatedTimeSec: Int) : CloneVoiceResult()
    data class Failure(val error: String, val reason: FailureReason) : CloneVoiceResult()
}

enum class FailureReason {
    INSUFFICIENT_SAMPLES,
    POOR_AUDIO_QUALITY,
    CONSENT_MISSING,
    PROVIDER_ERROR,
    NETWORK_ERROR,
    QUOTA_EXCEEDED,
}

data class VoiceCapabilities(
    val supportsPitch: Boolean,
    val supportsRate: Boolean,
    val supportsEmotion: Boolean,
    val supportsCloning: Boolean,
    val supportedLanguages: List<String>,
    val maxTextLength: Int,
    val outputFormats: List<String>,
)

sealed class JobStatus {
    data class Pending(val progress: Float = 0f) : JobStatus()
    data class Processing(val progress: Float, val stage: String) : JobStatus()
    data class Completed(val resultUrl: String) : JobStatus()
    data class Failed(val error: String) : JobStatus()
}

data class UsageEstimate(
    val characters: Int,
    val estimatedCost: Double,
    val currency: String = "USD",
    val estimatedDurationSec: Float,
)
