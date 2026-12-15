package ir.darsnegar.ai.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import ir.darsnegar.ai.data.model.VoiceInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class TtsEngine(context: Context) {
    private val initialized = CompletableDeferred<Boolean>()
    private val engine = TextToSpeech(context.applicationContext) { status ->
        initialized.complete(status == TextToSpeech.SUCCESS)
    }
    private val initializationMutex = Mutex()
    private val operationMutex = Mutex()
    private val jobs = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()
    @Volatile private var configured = false
    @Volatile private var closed = false
    @Volatile var persianAvailable = false
        private set
    @Volatile var lastError: String? = null
        private set
    @Volatile var systemVoices: List<Voice> = emptyList()
        private set

    init {
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) { finish(utteranceId, true) }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { finish(utteranceId, false) }
            override fun onError(utteranceId: String?, errorCode: Int) {
                lastError = "خطای موتور گفتار: کد $errorCode"
                finish(utteranceId, false)
            }
            override fun onStop(utteranceId: String?, interrupted: Boolean) { finish(utteranceId, false) }
        })
    }

    private fun finish(id: String?, success: Boolean) {
        id?.let { jobs.remove(it)?.complete(success) }
    }

    suspend fun ensureReady(): Boolean = initializationMutex.withLock {
        if (closed || withTimeoutOrNull(12_000) { initialized.await() } != true) return@withLock false
        if (!configured) {
            val result = engine.setLanguage(Locale("fa", "IR"))
            persianAvailable = result >= TextToSpeech.LANG_AVAILABLE
            systemVoices = engine.voices.orEmpty().filter { it.locale.language == "fa" }.sortedBy { it.name }
            configured = true
        }
        true
    }

    fun isReady(): Boolean = configured && !closed

    private fun applyVoice(voice: VoiceInfo?): Boolean {
        if (!persianAvailable || voice?.available != true) {
            lastError = "صدای فارسی انتخاب‌شده در دسترس نیست."
            return false
        }
        // Named system voices are selected explicitly. Teacher-profile voices
        // (and the device-default Persian voice) have no system voice name:
        // they run on the default Persian engine voice with the profile's
        // analysed pitch/rate. Previously these always failed here.
        val named = voice.systemVoiceName
        if (named != null) {
            val match = systemVoices.firstOrNull { it.name == named }
            if (match == null) {
                lastError = "صدای فارسی انتخاب‌شده در دسترس نیست."
                return false
            }
            if (engine.setVoice(match) != TextToSpeech.SUCCESS) {
                lastError = "انتخاب صدای دستگاه ناموفق بود."
                return false
            }
        }
        engine.setSpeechRate(voice.rate.coerceIn(0.5f, 2f))
        engine.setPitch(voice.pitch.coerceIn(0.5f, 2f))
        return true
    }

    private suspend fun utter(text: String, voice: VoiceInfo?, file: File?): Boolean = operationMutex.withLock {
        lastError = null
        if (text.isBlank() || text.length > TextToSpeech.getMaxSpeechInputLength()) {
            lastError = "متن گفتار خالی یا بیش از حد طولانی است."
            return@withLock false
        }
        if (!ensureReady()) {
            lastError = "موتور گفتار دستگاه آماده نیست."
            return@withLock false
        }
        if (!applyVoice(voice)) return@withLock false
        if (file != null) {
            require(!file.exists()) { "فایل گفتار موجود نباید بازنویسی شود." }
            file.parentFile?.mkdirs()
        }
        val id = UUID.randomUUID().toString()
        val deferred = CompletableDeferred<Boolean>()
        jobs[id] = deferred
        try {
            val result = if (file == null) engine.speak(text, TextToSpeech.QUEUE_ADD, Bundle(), id)
                else engine.synthesizeToFile(text, Bundle(), file, id)
            if (result != TextToSpeech.SUCCESS) {
                lastError = "شروع گفتار ناموفق بود (کد $result)."
                return@withLock false
            }
            val completed = withTimeoutOrNull(90_000) { deferred.await() }
            if (completed == null) {
                engine.stop()
                lastError = "مهلت ساخت گفتار به پایان رسید."
            }
            completed == true && (file == null || (file.isFile && file.length() > 0))
        } finally {
            if (!deferred.isCompleted) engine.stop()
            jobs.remove(id)
        }
    }

    suspend fun speak(text: String, voice: VoiceInfo? = null): Boolean = utter(text, voice, null)
    suspend fun synthesizeToFile(text: String, voice: VoiceInfo?, file: File): Boolean = utter(text, voice, file)

    fun stop() {
        runCatching { engine.stop() }
        jobs.values.forEach { it.complete(false) }
        jobs.clear()
    }

    fun shutdown() {
        closed = true
        stop()
        runCatching { engine.shutdown() }
    }
}
