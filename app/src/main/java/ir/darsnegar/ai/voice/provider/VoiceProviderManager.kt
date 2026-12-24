package ir.darsnegar.ai.voice.provider

import android.content.Context
import ir.darsnegar.ai.data.model.VoiceInfo
import ir.darsnegar.ai.voice.TtsEngine
import java.io.File

/**
 * Unified voice provider manager that coordinates multiple TTS backends.
 * Handles fallback logic, provider selection, and voice catalog aggregation.
 */
class VoiceProviderManager(private val context: Context) {
    
    private val providers = mutableListOf<VoiceProvider>()
    private var systemTts: TtsEngine? = null
    
    init {
        // System TTS is always available as fallback
        systemTts = TtsEngine(context)
    }
    
    fun registerProvider(provider: VoiceProvider) {
        if (provider.isAvailable()) {
            providers.add(provider)
        }
    }
    
    fun unregisterProvider(providerName: String) {
        providers.removeAll { it.getProviderName() == providerName }
    }
    
    suspend fun getAllVoices(): List<VoiceInfo> {
        val cloudVoices = providers.flatMap { provider ->
            runCatching { provider.listVoices() }.getOrDefault(emptyList())
        }
        
        val systemVoices = systemTts?.let { tts ->
            if (tts.ensureReady() && tts.persianAvailable) {
                ir.darsnegar.ai.domain.VoiceCatalog.systemVoices(
                    tts.systemVoices,
                    tts.persianAvailable,
                )
            } else emptyList()
        } ?: emptyList()
        
        return cloudVoices + systemVoices
    }
    
    suspend fun synthesize(
        text: String,
        voiceId: String,
        outputFile: File,
    ): SynthesisResult {
        // Try cloud providers first
        for (provider in providers) {
            val voices = runCatching { provider.listVoices() }.getOrDefault(emptyList())
            if (voices.any { it.id == voiceId }) {
                val success = provider.synthesizeSpeech(text, voiceId, outputFile)
                return if (success) {
                    SynthesisResult.Success(outputFile, provider.getProviderName())
                } else {
                    SynthesisResult.Failure("Synthesis failed with ${provider.getProviderName()}")
                }
            }
        }
        
        // Fallback to system TTS
        if (voiceId.startsWith("device:")) {
            val systemVoice = systemTts?.let { tts ->
                ir.darsnegar.ai.domain.VoiceCatalog.systemVoices(
                    tts.systemVoices,
                    tts.persianAvailable,
                ).firstOrNull { it.id == voiceId }
            }
            
            val success = systemTts?.synthesizeToFile(text, systemVoice, outputFile) ?: false
            return if (success) {
                SynthesisResult.Success(outputFile, "Android System TTS")
            } else {
                SynthesisResult.Failure("System TTS failed")
            }
        }
        
        return SynthesisResult.Failure("Voice not found: $voiceId")
    }
    
    suspend fun cloneVoice(
        sampleFiles: List<File>,
        voiceName: String,
        consent: VoiceConsent,
        preferredProvider: String? = null,
    ): CloneVoiceResult {
        val cloningProviders = providers.filter { provider ->
            val capabilities = runCatching { 
                provider.getVoiceCapabilities("any") 
            }.getOrNull()
            capabilities?.supportsCloning == true
        }
        
        if (cloningProviders.isEmpty()) {
            return CloneVoiceResult.Failure(
                error = "No voice cloning providers available",
                reason = FailureReason.PROVIDER_ERROR,
            )
        }
        
        val provider = if (preferredProvider != null) {
            cloningProviders.firstOrNull { it.getProviderName() == preferredProvider }
                ?: cloningProviders.first()
        } else {
            cloningProviders.first()
        }
        
        return provider.cloneVoice(sampleFiles, voiceName, consent)
    }
    
    suspend fun estimateCost(text: String, voiceId: String): UsageEstimate? {
        for (provider in providers) {
            val voices = runCatching { provider.listVoices() }.getOrDefault(emptyList())
            if (voices.any { it.id == voiceId }) {
                return provider.estimateUsage(text)
            }
        }
        return null
    }
    
    fun getAvailableProviders(): List<String> {
        return providers.map { it.getProviderName() } + "Android System TTS"
    }
    
    fun shutdown() {
        systemTts?.shutdown()
    }
}

sealed class SynthesisResult {
    data class Success(val file: File, val provider: String) : SynthesisResult()
    data class Failure(val error: String) : SynthesisResult()
}
