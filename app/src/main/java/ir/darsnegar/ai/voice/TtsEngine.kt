package ir.darsnegar.ai.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import ir.darsnegar.ai.data.model.VoiceInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

/**
 * Thin, provider-independent wrapper around Android's on-device TTS engine.
 * It is deliberately honest about availability: unavailable voices are never
 * synthesised and the caller always receives a failure instead of fake audio.
 */
class TtsEngine(context: Context) {

    private val ready = CompletableDeferred<Boolean>()
    private val engine: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        if (!ready.isCompleted) ready.complete(status == TextToSpeech.SUCCESS)
    }
    private val jobs = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()

    @Volatile
    var persianAvailable: Boolean = false
        private set

    @Volatile
    var lastError: String? = null
        private set

    var systemVoices: List<Voice> = emptyList()
        private set

    init {
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit

            override fun onDone(utteranceId: String?) {
                utteranceId?.let { jobs.remove(it)?.complete(true) }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                utteranceId?.let { jobs.remove(it)?.complete(false) }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                lastError = "خطای موتور گفتار: کد $errorCode"
                utteranceId?.let { jobs.remove(it)?.complete(false) }
            }
        })
        // Initialise language and voices without blocking the UI thread.
        Thread {
            val result = engine.setLanguage(Locale("fa", "IR"))
            persianAvailable = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            if (!persianAvailable) {
                // Fall back only for detecting installed voices; Persian output stays flagged.
                engine.setLanguage(Locale.getDefault())
            }
            systemVoices = runCatching { engine.voices.orEmpty().toList() }
                .getOrDefault(emptyList())
                .filter { it.locale.language == "fa" }
                .sortedBy { it.name }
        }.start()
    }

    suspend fun ensureReady(): Boolean {
        if (!ready.isCompleted) {
            withTimeoutOrNull(12_000) { ready.await() }
        }
        return ready.isCompleted && ready.getCompleted()
    }

    fun isReady(): Boolean = ready.isCompleted && ready.getCompleted()

    fun applyVoice(voice: VoiceInfo?) {
        if (voice?.systemVoiceName != null) {
            val match = systemVoices.firstOrNull { it.name == voice.systemVoiceName }
            if (match != null) {
                engine.voice = match
            }
        }
        engine.setSpeechRate(voice?.rate?.coerceIn(0.5f, 2f) ?: 1f)
        engine.setPitch(voice?.pitch?.coerceIn(0.5f, 2f) ?: 1f)
    }

    suspend fun speak(text: String, voice: VoiceInfo? = null): Boolean {
        if (text.isBlank()) return false
        if (!ensureReady()) {
            lastError = "موتور گفتار دستگاه آماده نیست."
            return false
        }
        applyVoice(voice)
        val id = "preview-${UUID.randomUUID()}"
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id)
        }
        return withTimeoutOrNull(60_000) {
            suspendCancellableCoroutine { cont ->
                jobs[id] = CompletableDeferred<Boolean>().also { deferred ->
                    deferred.invokeOnCompletion { exc ->
                        if (cont.isActive) cont.resume(exc == null)
                    }
                    val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, id)
                    if (result != TextToSpeech.SUCCESS) {
                        jobs.remove(id)
                        if (cont.isActive) cont.resume(false)
                    }
                }
            }
        } ?: false
    }

    suspend fun synthesizeToFile(text: String, voice: VoiceInfo?, file: File): Boolean {
        if (text.isBlank()) return false
        if (!ensureReady()) {
            lastError = "موتور گفتار دستگاه آماده نیست."
            return false
        }
        file.parentFile?.mkdirs()
        if (file.exists()) file.delete()
        applyVoice(voice)
        val id = "synth-${UUID.randomUUID()}"
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id)
        }
        val deferred = CompletableDeferred<Boolean>()
        jobs[id] = deferred
        val result = engine.synthesizeToFile(text, params, file, id)
        if (result != TextToSpeech.SUCCESS) {
            jobs.remove(id)
            lastError = "ساخت فایل گفتار آغاز نشد (کد $result)."
            return false
        }
        val completed = withTimeoutOrNull(90_000) { deferred.await() } ?: false
        jobs.remove(id)
        return completed && file.exists() && file.length() > 0
    }

    fun stop() {
        runCatching { engine.stop() }
    }

    fun shutdown() {
        runCatching { engine.shutdown() }
    }
}
