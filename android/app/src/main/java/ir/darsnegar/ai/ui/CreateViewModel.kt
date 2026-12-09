package ir.darsnegar.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import ir.darsnegar.ai.AppContainer
import ir.darsnegar.ai.data.model.AnimationStyle
import ir.darsnegar.ai.data.model.AspectRatio
import ir.darsnegar.ai.data.model.Book
import ir.darsnegar.ai.data.model.ContentBlock
import ir.darsnegar.ai.data.model.ExportSettings
import ir.darsnegar.ai.data.model.Lesson
import ir.darsnegar.ai.data.model.Project
import ir.darsnegar.ai.data.model.Resolution
import ir.darsnegar.ai.data.model.VoiceInfo
import ir.darsnegar.ai.domain.VoiceCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

data class CreateUiState(
    val step: Int = 0,
    val book: Book? = null,
    val lesson: Lesson? = null,
    val selectedBlockIds: Set<String> = emptySet(),
    val note: String = "",
    val style: AnimationStyle = AnimationStyle.FLAT,
    val aspect: AspectRatio = AspectRatio.LANDSCAPE,
    val resolution: Resolution = Resolution.HD,
    val captions: Boolean = true,
    val music: Boolean = true,
    val watermark: Boolean = true,
    val voiceId: String = "",
    val voices: List<VoiceInfo> = emptyList(),
    val voiceLoading: Boolean = true,
    val persianAvailable: Boolean = false,
    val generating: Boolean = false,
    val error: String? = null,
    val createdId: String? = null,
)

class CreateViewModel(private val container: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(CreateUiState())
    val state: StateFlow<CreateUiState> = _state.asStateFlow()

    val books = container.catalog.books()

    init {
        viewModelScope.launch {
            val defaults = container.settings.defaultSettings.first()
            val lastVoice = container.settings.lastVoiceId.first()
            _state.value = _state.value.copy(
                style = defaults.style,
                aspect = defaults.aspect,
                resolution = defaults.resolution,
                captions = defaults.captions,
                music = defaults.music,
            )
            loadVoices(lastVoice)
        }
    }

    private suspend fun loadVoices(preferredId: String) {
        val ready = container.tts.ensureReady()
        val persian = container.tts.persianAvailable
        val system = if (ready && persian) {
            VoiceCatalog.systemVoices(container.tts.systemVoices, true)
        } else emptyList()
        val chosen = system.firstOrNull { it.id == preferredId } ?: system.firstOrNull()
        _state.value = _state.value.copy(
            voices = system,
            voiceId = chosen?.id ?: "",
            voiceLoading = false,
            persianAvailable = ready && persian,
        )
    }

    fun selectBook(book: Book) {
        _state.value = _state.value.copy(book = book, lesson = null, selectedBlockIds = emptySet())
    }

    fun selectLesson(lesson: Lesson) {
        _state.value = _state.value.copy(
            lesson = lesson,
            selectedBlockIds = lesson.contentBlocks.take(2).map { it.id }.toSet(),
        )
    }

    fun toggleBlock(block: ContentBlock) {
        val current = _state.value.selectedBlockIds.toMutableSet()
        if (!current.add(block.id)) current.remove(block.id)
        _state.value = _state.value.copy(selectedBlockIds = current)
    }

    fun setNote(value: String) { _state.value = _state.value.copy(note = value) }
    fun setStyle(value: AnimationStyle) { _state.value = _state.value.copy(style = value) }
    fun setAspect(value: AspectRatio) { _state.value = _state.value.copy(aspect = value) }
    fun setResolution(value: Resolution) { _state.value = _state.value.copy(resolution = value) }
    fun setCaptions(value: Boolean) { _state.value = _state.value.copy(captions = value) }
    fun setMusic(value: Boolean) { _state.value = _state.value.copy(music = value) }
    fun setWatermark(value: Boolean) { _state.value = _state.value.copy(watermark = value) }
    fun setVoice(id: String) { _state.value = _state.value.copy(voiceId = id) }

    fun next() {
        val s = _state.value
        val validation = when (s.step) {
            0 -> if (s.book == null) "یک کتاب انتخاب کنید." else null
            1 -> if (s.lesson == null) "یک درس انتخاب کنید." else null
            else -> null
        }
        if (validation != null) {
            _state.value = s.copy(error = validation)
            return
        }
        _state.value = s.copy(step = (s.step + 1).coerceAtMost(3), error = null)
    }

    fun back() {
        _state.value = _state.value.copy(step = (_state.value.step - 1).coerceAtLeast(0), error = null)
    }

    fun generate() {
        val s = _state.value
        val book = s.book ?: return
        val lesson = s.lesson ?: return
        if (s.generating) return
        viewModelScope.launch {
            _state.value = s.copy(generating = true, error = null)
            runCatching {
                val blocks = lesson.contentBlocks.filter { it.id in s.selectedBlockIds }
                val plan = container.engine.analyze(book, lesson, blocks, s.note, s.style)
                val voice = s.voices.firstOrNull { it.id == s.voiceId }
                val settings = ExportSettings(
                    aspect = s.aspect,
                    resolution = s.resolution,
                    captions = s.captions,
                    music = s.music,
                    style = s.style,
                    intro = true,
                    outro = true,
                    watermark = s.watermark,
                )
                val now = System.currentTimeMillis()
                var project = Project(
                    id = UUID.randomUUID().toString(),
                    title = "درس ${lesson.title}",
                    bookId = book.id,
                    bookTitle = book.title,
                    lessonId = lesson.id,
                    lessonTitle = lesson.title,
                    grade = book.grade,
                    academicYear = container.catalog.currentYear()?.label ?: "",
                    voiceId = voice?.id ?: "",
                    voiceName = voice?.name ?: "بدون گوینده",
                    plan = plan,
                    settings = settings,
                    approved = false,
                    thumbnailPath = null,
                    teacherNote = s.note,
                    createdAt = now,
                    updatedAt = now,
                )
                val thumb = container.exporter.generateThumbnail(project, settings.aspect)
                project = project.copy(thumbnailPath = thumb)
                container.projects.save(project)
                if (voice != null) container.settings.setLastVoice(voice.id)
                container.settings.incrementProjectsCreated()
                _state.value = _state.value.copy(generating = false, createdId = project.id)
            }.onFailure { e ->
                _state.value = _state.value.copy(
                    generating = false,
                    error = e.message ?: "ساخت پروژه ناموفق بود.",
                )
            }
        }
    }

    fun consumeCreated() {
        _state.value = _state.value.copy(createdId = null)
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = CreateViewModel(container) as T
        }
    }
}
