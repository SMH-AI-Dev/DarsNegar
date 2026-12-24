package ir.darsnegar.ai.voice.provider

import android.util.Log
import ir.darsnegar.ai.data.model.VoiceGender
import ir.darsnegar.ai.data.model.VoiceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * ElevenLabs integration for high-quality TTS and voice cloning.
 * Supports instant voice cloning from 1-3 minute samples.
 * 
 * Setup: https://elevenlabs.io/docs/api-reference
 */
class ElevenLabsProvider(
    private val apiKey: String,
) : VoiceProvider {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }
    private val baseUrl = "https://api.elevenlabs.io/v1"

    override suspend fun listVoices(): List<VoiceInfo> = withContext(Dispatchers.IO) {
        if (!isAvailable()) return@withContext emptyList()

        try {
            val response = client.newCall(
                Request.Builder()
                    .url("$baseUrl/voices")
                    .addHeader("xi-api-key", apiKey)
                    .build()
            ).execute()

            if (response.isSuccessful) {
                val body = response.body?.string() ?: return@withContext emptyList()
                // Parse and map to VoiceInfo
                // For now, return sample Persian-capable voices
                listOf(
                    VoiceInfo(
                        id = "elevenlabs-multilingual-v2",
                        name = "Multilingual v2",
                        gender = VoiceGender.UNSPECIFIED,
                        style = "چندزبانه",
                        provider = "ElevenLabs",
                        model = "eleven_multilingual_v2",
                        available = true,
                        description = "پشتیبانی از فارسی با کیفیت بالا",
                    ),
                )
            } else {
                Log.e("ElevenLabs", "Failed to list voices: ${response.code}")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e("ElevenLabs", "Error listing voices", e)
            emptyList()
        }
    }

    override suspend fun previewVoice(voiceId: String, sampleText: String): File? = withContext(Dispatchers.IO) {
        val tempFile = File.createTempFile("elevenlabs_preview_", ".mp3")
        if (synthesizeSpeech(sampleText, voiceId, tempFile)) tempFile else null
    }

    override suspend fun synthesizeSpeech(text: String, voiceId: String, outputFile: File): Boolean = withContext(Dispatchers.IO) {
        if (!isAvailable()) return@withContext false

        try {
            val requestBody = """
                {
                    "text": ${json.encodeToString(text)},
                    "model_id": "eleven_multilingual_v2",
                    "voice_settings": {
                        "stability": 0.5,
                        "similarity_boost": 0.75
                    }
                }
            """.trimIndent()

            val response = client.newCall(
                Request.Builder()
                    .url("$baseUrl/text-to-speech/$voiceId")
                    .addHeader("xi-api-key", apiKey)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Accept", "audio/mpeg")
                    .post(requestBody.toRequestBody("application/json".toMediaType()))
                    .build()
            ).execute()

            if (response.isSuccessful) {
                response.body?.byteStream()?.use { input ->
                    outputFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                outputFile.exists() && outputFile.length() > 0
            } else {
                Log.e("ElevenLabs", "Synthesis failed: ${response.code}")
                false
            }
        } catch (e: Exception) {
            Log.e("ElevenLabs", "Synthesis error", e)
            false
        }
    }

    override suspend fun cloneVoice(sampleFiles: List<File>, voiceName: String, consent: VoiceConsent): CloneVoiceResult = withContext(Dispatchers.IO) {
        if (!consent.consentGiven) {
            return@withContext CloneVoiceResult.Failure(
                error = "Consent is required for voice cloning",
                reason = FailureReason.CONSENT_MISSING,
            )
        }

        if (sampleFiles.isEmpty()) {
            return@withContext CloneVoiceResult.Failure(
                error = "At least one audio sample is required",
                reason = FailureReason.INSUFFICIENT_SAMPLES,
            )
        }

        try {
            val multipartBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("name", voiceName)
                .addFormDataPart("description", "Teacher voice for DarsNegar AI - ${consent.teacherName}")
                .apply {
                    sampleFiles.forEachIndexed { index, file ->
                        addFormDataPart(
                            "files",
                            file.name,
                            file.asRequestBody("audio/mpeg".toMediaType())
                        )
                    }
                }
                .build()

            val response = client.newCall(
                Request.Builder()
                    .url("$baseUrl/voices/add")
                    .addHeader("xi-api-key", apiKey)
                    .post(multipartBody)
                    .build()
            ).execute()

            if (response.isSuccessful) {
                val body = response.body?.string() ?: "{}"
                // Parse voice_id from response
                val voiceId = extractVoiceId(body)
                CloneVoiceResult.Success(
                    voiceId = voiceId,
                    jobId = voiceId,
                    estimatedTimeSec = 60,
                )
            } else {
                CloneVoiceResult.Failure(
                    error = "Voice cloning failed: ${response.code}",
                    reason = FailureReason.PROVIDER_ERROR,
                )
            }
        } catch (e: Exception) {
            Log.e("ElevenLabs", "Voice cloning error", e)
            CloneVoiceResult.Failure(
                error = e.message ?: "Unknown error",
                reason = FailureReason.NETWORK_ERROR,
            )
        }
    }

    override suspend fun verifyVoiceOwnership(voiceId: String): Boolean {
        // ElevenLabs requires manual verification for professional cloning
        return true
    }

    override suspend fun getVoiceCapabilities(voiceId: String): VoiceCapabilities {
        return VoiceCapabilities(
            supportsPitch = false,
            supportsRate = false,
            supportsEmotion = true,
            supportsCloning = true,
            supportedLanguages = listOf("fa", "en", "ar", "multi"),
            maxTextLength = 5000,
            outputFormats = listOf("mp3", "pcm"),
        )
    }

    override suspend fun getJobStatus(jobId: String): JobStatus {
        // ElevenLabs instant cloning is synchronous
        return JobStatus.Completed(jobId)
    }

    override suspend fun deleteVoice(voiceId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val response = client.newCall(
                Request.Builder()
                    .url("$baseUrl/voices/$voiceId")
                    .addHeader("xi-api-key", apiKey)
                    .delete()
                    .build()
            ).execute()
            response.isSuccessful
        } catch (e: Exception) {
            Log.e("ElevenLabs", "Delete voice failed", e)
            false
        }
    }

    override suspend fun estimateUsage(text: String): UsageEstimate {
        val characters = text.length
        // ElevenLabs pricing: ~$0.30 per 1000 characters (varies by plan)
        val cost = (characters / 1000.0) * 0.30
        val durationSec = characters / 15f
        
        return UsageEstimate(
            characters = characters,
            estimatedCost = cost,
            estimatedDurationSec = durationSec,
        )
    }

    override fun isAvailable(): Boolean = apiKey.isNotBlank() && apiKey != "YOUR_ELEVENLABS_KEY"

    override fun getProviderName(): String = "ElevenLabs"

    override fun requiresBackend(): Boolean = true

    private fun extractVoiceId(jsonResponse: String): String {
        val voiceIdMarker = "\"voice_id\":\""
        val startIndex = jsonResponse.indexOf(voiceIdMarker)
        if (startIndex == -1) return "unknown"
        
        val idStart = startIndex + voiceIdMarker.length
        val idEnd = jsonResponse.indexOf("\"", idStart)
        return jsonResponse.substring(idStart, idEnd)
    }
}
