package ir.darsnegar.ai.voice.provider

import android.util.Log
import ir.darsnegar.ai.data.model.VoiceGender
import ir.darsnegar.ai.data.model.VoiceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Azure Cognitive Services Speech integration.
 * Provides high-quality Persian voices: fa-IR-DilaraNeural (female), fa-IR-FaridNeural (male).
 * 
 * Setup: https://learn.microsoft.com/azure/cognitive-services/speech-service/
 */
class AzureVoiceProvider(
    private val subscriptionKey: String,
    private val region: String = "eastus",
) : VoiceProvider {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }
    private val baseUrl = "https://$region.tts.speech.microsoft.com/cognitiveservices/v1"

    private val persianVoices = listOf(
        VoiceInfo(
            id = "azure-fa-ir-dilara",
            name = "دیلارا",
            gender = VoiceGender.FEMALE,
            style = "معلم مهربان",
            provider = "Azure Speech",
            model = "fa-IR-DilaraNeural",
            available = true,
            description = "صدای زنانه طبیعی و گرم، مناسب آموزش دبستان",
        ),
        VoiceInfo(
            id = "azure-fa-ir-farid",
            name = "فرید",
            gender = VoiceGender.MALE,
            style = "معلم باتجربه",
            provider = "Azure Speech",
            model = "fa-IR-FaridNeural",
            available = true,
            description = "صدای مردانه واضح و رسا، مناسب علوم و ریاضی",
        ),
    )

    override suspend fun listVoices(): List<VoiceInfo> = withContext(Dispatchers.IO) {
        if (!isAvailable()) return@withContext emptyList()
        
        try {
            val response = client.newCall(
                Request.Builder()
                    .url("https://$region.tts.speech.microsoft.com/cognitiveservices/voices/list")
                    .addHeader("Ocp-Apim-Subscription-Key", subscriptionKey)
                    .build()
            ).execute()

            if (response.isSuccessful) {
                // Parse Azure voice list and filter Persian voices
                // For now, return hardcoded Persian voices
                persianVoices
            } else {
                Log.e("AzureVoice", "Failed to list voices: ${response.code}")
                persianVoices // Fallback to known voices
            }
        } catch (e: Exception) {
            Log.e("AzureVoice", "Error listing voices", e)
            persianVoices
        }
    }

    override suspend fun previewVoice(voiceId: String, sampleText: String): File? = withContext(Dispatchers.IO) {
        val tempFile = File.createTempFile("azure_preview_", ".wav")
        if (synthesizeSpeech(sampleText, voiceId, tempFile)) tempFile else null
    }

    override suspend fun synthesizeSpeech(text: String, voiceId: String, outputFile: File): Boolean = withContext(Dispatchers.IO) {
        if (!isAvailable()) return@withContext false

        val voice = persianVoices.firstOrNull { it.id == voiceId } ?: return@withContext false
        
        try {
            // Get access token
            val token = getAccessToken() ?: return@withContext false

            // Build SSML
            val ssml = buildSsml(text, voice.model)

            // Synthesize
            val response = client.newCall(
                Request.Builder()
                    .url(baseUrl)
                    .addHeader("Authorization", "Bearer $token")
                    .addHeader("Content-Type", "application/ssml+xml")
                    .addHeader("X-Microsoft-OutputFormat", "riff-24khz-16bit-mono-pcm")
                    .addHeader("User-Agent", "DarsNegarAI")
                    .post(ssml.toRequestBody("application/ssml+xml".toMediaType()))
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
                Log.e("AzureVoice", "Synthesis failed: ${response.code} ${response.body?.string()}")
                false
            }
        } catch (e: Exception) {
            Log.e("AzureVoice", "Synthesis error", e)
            false
        }
    }

    override suspend fun cloneVoice(sampleFiles: List<File>, voiceName: String, consent: VoiceConsent): CloneVoiceResult {
        // Azure Custom Neural Voice requires enterprise approval
        return CloneVoiceResult.Failure(
            error = "Azure Custom Neural Voice requires enterprise subscription and approval",
            reason = FailureReason.PROVIDER_ERROR,
        )
    }

    override suspend fun verifyVoiceOwnership(voiceId: String): Boolean {
        // Azure handles verification through their portal
        return true
    }

    override suspend fun getVoiceCapabilities(voiceId: String): VoiceCapabilities {
        return VoiceCapabilities(
            supportsPitch = true,
            supportsRate = true,
            supportsEmotion = false,
            supportsCloning = false, // Requires enterprise
            supportedLanguages = listOf("fa-IR"),
            maxTextLength = 5000,
            outputFormats = listOf("wav", "mp3"),
        )
    }

    override suspend fun getJobStatus(jobId: String): JobStatus {
        return JobStatus.Completed("N/A") // Azure TTS is synchronous
    }

    override suspend fun deleteVoice(voiceId: String): Boolean {
        // Built-in voices cannot be deleted
        return false
    }

    override suspend fun estimateUsage(text: String): UsageEstimate {
        val characters = text.length
        // Azure pricing: ~$4 per 1M characters for neural voices
        val cost = (characters / 1_000_000.0) * 4.0
        val durationSec = characters / 15f // Rough estimate: 15 chars/sec for Persian
        
        return UsageEstimate(
            characters = characters,
            estimatedCost = cost,
            estimatedDurationSec = durationSec,
        )
    }

    override fun isAvailable(): Boolean = subscriptionKey.isNotBlank() && subscriptionKey != "YOUR_AZURE_KEY"

    override fun getProviderName(): String = "Azure Speech ($region)"

    override fun requiresBackend(): Boolean = true // API key should be on backend

    private suspend fun getAccessToken(): String? = withContext(Dispatchers.IO) {
        try {
            val response = client.newCall(
                Request.Builder()
                    .url("https://$region.api.cognitive.microsoft.com/sts/v1.0/issueToken")
                    .addHeader("Ocp-Apim-Subscription-Key", subscriptionKey)
                    .post("".toRequestBody())
                    .build()
            ).execute()

            if (response.isSuccessful) response.body?.string() else null
        } catch (e: Exception) {
            Log.e("AzureVoice", "Token request failed", e)
            null
        }
    }

    private fun buildSsml(text: String, voiceName: String): String {
        return """
            <speak version='1.0' xml:lang='fa-IR'>
                <voice xml:lang='fa-IR' name='$voiceName'>
                    <prosody rate='1.0' pitch='0%'>
                        ${text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")}
                    </prosody>
                </voice>
            </speak>
        """.trimIndent()
    }
}
