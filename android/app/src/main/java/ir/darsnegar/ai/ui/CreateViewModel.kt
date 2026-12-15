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
import ir.darsnegar.ai.domain.TeacherVoices
import ir.darsnegar.ai.domain.VariationEngine
import ir.darsnegar.ai.domain.VoiceCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

data class CreateUiState(
    val step: Int = 0,
    /** "book" = build from a (sample) textbook lesson; "text" = teacher's own entered text. */
    val mode: String = "book",
    val customText: String = "",
    val customTitle: String = "",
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

class CreateViewModel(
    private val container: AppContainer,
    initialBookId: String = "",
    initialLessonId: String = "",
    initialMode: String = "",
) : ViewModel() {

    private val _state = MutableStateFlow(CreateUiState(mode = if (initialMode == "text") "text" else "book"))
    val state: StateFlow<CreateUiState> = _state.asStateFlow()

    val books = container.catalog.books()

    init {
        if (initialBookId.isNotBlank()) {
            container.catalog.findBook(initialBookId)?.let { book ->
                selectBook(book)
                if (initialLessonId.isNotBlank()) {
                    container.catalog.findLesson(initialBookId, initialLessonId)?.let { lesson ->
                        selectLesson(lesson)
                        _state.value = _state.value.copy(step = 2)
                    }
                }
            }
        }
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
        // Teacher voice profiles (sample-tuned pitch/rate) are real selectable
        // voices now: they are synthesised through the device Persian TTS.
        val profiles = runCatching { container.voices.profiles.first() }.getOrDefault(emptyList())
        val all = system + profiles.map { TeacherVoices.voiceFor(it) }
        val chosen = all.firstOrNull { it.id == preferredId } ?: all.firstOrNull()
        _state.value = _state.value.copy(
            voices = all,
            voiceId = chosen?.id ?: "",
            voiceLoading = false,
            persianAvailable = ready && persian,
        )
    }

    fun setMode(mode: String) { _state.value = _state.value.copy(mode = mode, error = null) }
    fun setCustomText(value: String) { _state.value = _state.value.copy(customText = value) }
    fun setCustomTitle(value: String) { _state.value = _state.value.copy(customTitle = value) }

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
        if (s.mode == "text" && s.step == 0) {
            if (s.customText.trim().length < 20) {
                _state.value = s.copy(error = "متن درس را وارد کنید (حداقل چند جملهٔ کامل).")
                return
            }
            _state.value = s.copy(step = 3, error = null)
            return
        }
        val validation = when (s.step) {
            0 -> if (s.book == null) "یک کتاب انتخاب کنید." else null
            1 -> if (s.lesson == null) "یک درس انتخاب کنید." else null
            2 -> if (s.lesson != null && s.selectedBlockIds.isEmpty()) "حداقل یک بخش از متن کتاب را انتخاب کنید." else null
            else -> null
        }
        if (validation != null) {
            _state.value = s.copy(error = validation)
            return
        }
        _state.value = s.copy(step = (s.step + 1).coerceAtMost(3), error = null)
    }

    fun back() {
        val s = _state.value
        val previous = if (s.mode == "text" && s.step == 3) 0 else (s.step - 1).coerceAtLeast(0)
        _state.value = s.copy(step = previous, error = null)
    }

    fun generate() {
        val s = _state.value
        if (s.mode != "text" && (s.book == null || s.lesson == null)) return
        if (s.mode == "text" && s.customText.trim().length < 20) {
            _state.value = s.copy(error = "متن درس را وارد کنید (حداقل چند جملهٔ کامل).")
            return
        }
        if (s.generating) return
        viewModelScope.launch {
            _state.value = s.copy(generating = true, error = null)
            runCatching {
                val teacherName = runCatching { container.settings.teacherProfile.first().name }
                    .getOrDefault("")
                // Fresh seed on every build: the same lesson/text must never
                // produce the identical video twice in a row.
                val seed = container.settings.nextVariationSeed()
                val avoid = runCatching { container.settings.lastVariationSignature.first() }
                    .getOrDefault("")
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
                var project: Project
                if (s.mode == "text") {
                    val title = s.customTitle.trim().ifBlank { "درس من" }
                    val variation = VariationEngine.build(
                        seed = seed, lessonKey = "custom-text-$now", lessonTitle = title,
                        teacherName = teacherName, avoidSignature = avoid.ifBlank { null },
                    )
                    val plan = container.engine.fromTeacherText(s.customText, title, teacherName, variation)
                    container.settings.setLastVariationSignature(variation.signature)
                    project = Project(
                        id = UUID.randomUUID().toString(),
                        title = title,
                        bookId = "custom",
                        bookTitle = "متن معلم",
                        lessonId = "custom-text",
                        lessonTitle = title,
                        grade = runCatching { container.settings.teacherProfile.first().grade }
                            .getOrDefault(5).toString(),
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
                } else {
                    val book = s.book!!
                    val lesson = s.lesson!!
                    val variation = VariationEngine.build(
                        seed = seed, lessonKey = lesson.id, lessonTitle = lesson.title,
                        teacherName = teacherName, avoidSignature = avoid.ifBlank { null },
                    )
                    val blocks = lesson.contentBlocks.filter { it.id in s.selectedBlockIds }
                    val plan = container.engine.analyze(
                        book, lesson, blocks, s.note, s.style,
                        variation = variation, teacherName = teacherName,
                    )
                    container.settings.setLastVariationSignature(variation.signature)
                    project = Project(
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
                }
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
        fun factory(container: AppContainer) = factory(container, "", "", "")
        fun factory(
            container: AppContainer,
            bookId: String,
            lessonId: String,
            mode: String,
        ) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                CreateViewModel(container, bookId, lessonId, mode) as T
        }
    }
}
