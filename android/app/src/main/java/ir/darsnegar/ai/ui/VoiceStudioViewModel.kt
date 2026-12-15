package ir.darsnegar.ai.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import ir.darsnegar.ai.AppContainer
import ir.darsnegar.ai.data.model.VoiceInfo
import ir.darsnegar.ai.data.repo.SavedVoiceProfile
import ir.darsnegar.ai.domain.TeacherVoices
import ir.darsnegar.ai.domain.VoiceCatalog
import ir.darsnegar.ai.voice.PcmAudio
import ir.darsnegar.ai.voice.QualityMetrics
import ir.darsnegar.ai.voice.VoiceRecorder
import ir.darsnegar.ai.voice.WavUtil
import ir.darsnegar.ai.voice.toReport
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class VoiceStudioUiState(
    val loading: Boolean = true,
    val persianAvailable: Boolean = false,
    val ttsReady: Boolean = false,
    val systemVoices: List<VoiceInfo> = emptyList(),
    val selectedVoiceId: String = "",
    val previewText: String = "سلام بچه‌ها! امروز می‌خواهیم با هم نسبت و کسر را یاد بگیریم.",
    val speaking: Boolean = false,
    val message: String? = null,
    val recording: Boolean = false,
    val recordLevel: Float = 0f,
    val recordSeconds: Int = 0,
    val recordedFile: String? = null,
    val recordedMetrics: QualityMetrics? = null,
    val profileName: String = "",
    val profileGender: String = "زن",
    val profileStyle: String = "معلم مهربان",
    val consent: Boolean = false,
    val profiles: List<SavedVoiceProfile> = emptyList(),
)

class VoiceStudioViewModel(private val container: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(VoiceStudioUiState())
    val state: StateFlow<VoiceStudioUiState> = _state.asStateFlow()

    private val recorder = VoiceRecorder()
    private var recordJob: Job? = null
    private var baseSystemVoices: List<VoiceInfo> = emptyList()

    init {
        viewModelScope.launch {
            container.voices.profiles.collect { list ->
                // Teacher profiles become selectable voices alongside device
                // voices (pitch/rate tuned from their recorded sample).
                val all = baseSystemVoices + list.map { TeacherVoices.voiceFor(it) }
                val selected = _state.value.selectedVoiceId
                _state.value = _state.value.copy(
                    profiles = list,
                    systemVoices = all,
                    selectedVoiceId = all.firstOrNull { it.id == selected }?.id
                        ?: all.firstOrNull()?.id ?: selected,
                )
            }
        }
        viewModelScope.launch {
            val ready = container.tts.ensureReady()
            val persian = ready && container.tts.persianAvailable
            val system = if (persian) VoiceCatalog.systemVoices(container.tts.systemVoices, true) else emptyList()
            baseSystemVoices = system
            val profilesNow = runCatching { container.voices.profiles.first() }.getOrDefault(emptyList())
            val all = system + profilesNow.map { TeacherVoices.voiceFor(it) }
            _state.value = _state.value.copy(
                loading = false,
                ttsReady = ready,
                persianAvailable = persian,
                systemVoices = all,
                selectedVoiceId = all.firstOrNull()?.id ?: "",
            )
        }
    }

    fun previewProfile(profileId: String) {
        selectVoice(TeacherVoices.voiceId(profileId))
        speakPreview()
    }

    fun useAsDefaultVoice(voiceId: String) {
        viewModelScope.launch {
            container.settings.setLastVoice(voiceId)
            _state.value = _state.value.copy(
                message = "این صدا به‌عنوان صدای پیش‌فرض ساخت ویدیو انتخاب شد.",
            )
        }
    }

    fun selectVoice(id: String) { _state.value = _state.value.copy(selectedVoiceId = id) }
    fun setPreviewText(text: String) { _state.value = _state.value.copy(previewText = text) }
    fun setProfileName(text: String) { _state.value = _state.value.copy(profileName = text) }
    fun setGender(text: String) { _state.value = _state.value.copy(profileGender = text) }
    fun setStyle(text: String) { _state.value = _state.value.copy(profileStyle = text) }
    fun setConsent(value: Boolean) { _state.value = _state.value.copy(consent = value) }

    fun speakPreview() {
        val text = _state.value.previewText
        if (text.isBlank()) return
        val voice = _state.value.systemVoices.firstOrNull { it.id == _state.value.selectedVoiceId }
        viewModelScope.launch {
            _state.value = _state.value.copy(speaking = true)
            val ok = container.tts.speak(text, voice)
            _state.value = _state.value.copy(
                speaking = false,
                message = if (ok) null else (container.tts.lastError ?: "پخش صدا ناموفق بود."),
            )
        }
    }

    fun stopSpeaking() {
        container.tts.stop()
        _state.value = _state.value.copy(speaking = false)
    }

    fun startRecording(context: Context) {
        if (_state.value.recording) return
        val file = File(context.filesDir, "voice-samples/sample-${System.currentTimeMillis()}.wav")
        file.parentFile?.mkdirs()
        _state.value = _state.value.copy(
            recording = true,
            recordLevel = 0f,
            recordSeconds = 0,
            recordedFile = null,
            recordedMetrics = null,
            message = null,
        )
        recordJob = viewModelScope.launch {
            val result = recorder.record(
                output = file,
                maxSeconds = 45,
                onLevel = { level -> _state.value = _state.value.copy(recordLevel = level) },
                onTick = { ms -> _state.value = _state.value.copy(recordSeconds = (ms / 1000).toInt()) },
            )
            if (result == null) {
                _state.value = _state.value.copy(
                    recording = false,
                    message = "ضبط صدا ممکن نشد. دسترسی میکروفون و آزاد بودن آن را بررسی کنید.",
                )
                if (file.exists()) file.delete()
                return@launch
            }
            finishRecording(file, result)
        }
    }

    private fun finishRecording(file: File, audio: PcmAudio) {
        val metrics = WavUtil.analyse(audio.samples, audio.sampleRate, audio.channels)
        _state.value = _state.value.copy(
            recording = false,
            recordLevel = 0f,
            recordedFile = file.absolutePath,
            recordedMetrics = metrics,
            message = "نمونه ضبط شد. کیفیت را بررسی و سپس پروفایل را ثبت کنید.",
        )
    }

    fun stopRecording() {
        recorder.stop()
        // The record coroutine finalises the file and analysis.
    }

    fun saveProfile() {
        val s = _state.value
        val path = s.recordedFile ?: return
        val metrics = s.recordedMetrics ?: return
        if (s.profileName.trim().length < 2) {
            _state.value = s.copy(message = "نام پروفایل را وارد کنید.")
            return
        }
        if (!s.consent) {
            _state.value = s.copy(message = "برای ثبت پروفایل، تأیید رضایت صاحب صدا لازم است.")
            return
        }
        viewModelScope.launch {
            container.voices.save(
                SavedVoiceProfile(
                    id = UUID.randomUUID().toString(),
                    name = s.profileName.trim(),
                    gender = s.profileGender,
                    style = s.profileStyle,
                    provider = "ضبط محلی معلم",
                    samplePath = path,
                    quality = metrics.toReport(),
                    consent = true,
                    durationMs = metrics.durationMs,
                    createdAt = System.currentTimeMillis(),
                )
            )
            _state.value = _state.value.copy(
                message = "پروفایل صدا ذخیره شد و حالا در فهرست صداهای «ساخت ویدیو» و ویرایشگر قابل انتخاب است. " +
                    "خوانش با زیروبمی و سرعت نمونهٔ ضبط‌شدهٔ شما تنظیم می‌شود (تطبیق لحن، نه کلون کامل صدا).",
                profileName = "",
                consent = false,
                recordedFile = null,
                recordedMetrics = null,
            )
        }
    }

    fun deleteProfile(id: String) = viewModelScope.launch { container.voices.delete(id) }

    override fun onCleared() {
        recorder.release()
        container.tts.stop()
        super.onCleared()
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = VoiceStudioViewModel(container) as T
        }
    }
}
