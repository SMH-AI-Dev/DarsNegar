package ir.darsnegar.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import ir.darsnegar.ai.AppContainer
import ir.darsnegar.ai.data.local.OverrideEntity
import ir.darsnegar.ai.data.model.AnimationStyle
import ir.darsnegar.ai.data.model.AspectRatio
import ir.darsnegar.ai.data.model.Project
import ir.darsnegar.ai.data.model.RenderInfo
import ir.darsnegar.ai.data.model.Resolution
import ir.darsnegar.ai.data.model.Scene
import ir.darsnegar.ai.data.model.VisualKind
import ir.darsnegar.ai.data.model.VoiceInfo
import ir.darsnegar.ai.domain.AssessmentItem
import ir.darsnegar.ai.data.model.edited
import ir.darsnegar.ai.data.model.scaledScenes
import ir.darsnegar.ai.domain.TeacherVoices
import ir.darsnegar.ai.domain.VariationEngine
import ir.darsnegar.ai.domain.VoiceCatalog
import ir.darsnegar.ai.render.ExportProgress
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

data class EditorUiState(
    val loading: Boolean = true,
    val project: Project? = null,
    val selectedScene: Int = 0,
    val playing: Boolean = false,
    val saving: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val voices: List<VoiceInfo> = emptyList(),
    val voiceId: String = "",
    val persianAvailable: Boolean = false,
    val overrides: List<OverrideEntity> = emptyList(),
    val assessment: List<AssessmentItem> = emptyList(),
    val renders: List<RenderInfo> = emptyList(),
    val exporting: Boolean = false,
    val exportProgress: ExportProgress? = null,
    val lastExport: RenderInfo? = null,
)

class EditorViewModel(
    private val container: AppContainer,
    private val projectId: String,
) : ViewModel() {

    private val _state = MutableStateFlow(EditorUiState())
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    private var exportJob: Job? = null
    private val cancelFlag = AtomicBoolean(false)
    private val saveMutex = Mutex()

    init {
        load()
        viewModelScope.launch {
            container.overrides.observe(projectId).collect { list ->
                _state.value = _state.value.copy(overrides = list)
            }
        }
        viewModelScope.launch {
            container.renders.observeFor(projectId).collect { list ->
                _state.value = _state.value.copy(renders = list)
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            val project = try {
                container.projects.get(projectId)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _state.value = _state.value.copy(loading = false, error = e.message ?: "خواندن پروژه ناموفق بود.")
                return@launch
            }
            if (project == null) {
                _state.value = _state.value.copy(loading = false, error = "پروژه پیدا نشد.")
                return@launch
            }
            _state.value = _state.value.copy(project = project, loading = false, voiceId = project.voiceId)
            loadVoices(project.voiceId)
        }
    }

    private fun loadVoices(preferred: String) {
        viewModelScope.launch {
            val ready = container.tts.ensureReady()
            val persian = ready && container.tts.persianAvailable
            val system = if (persian) VoiceCatalog.systemVoices(container.tts.systemVoices, true) else emptyList()
            val profiles = runCatching { container.voices.profiles.first() }
                .getOrDefault(emptyList())
            val all = system + profiles.map { TeacherVoices.voiceFor(it) }
            val chosen = all.firstOrNull { it.id == preferred }
            _state.value = _state.value.copy(
                voices = all,
                voiceId = chosen?.id ?: "",
                persianAvailable = persian,
            )
        }
    }

    /**
     * Re-rolls the motion/variation for this project with a fresh seed while
     * preserving the teacher's edited scene texts. Per-scene style, transition
     * and (for generic visuals) the visual kind all change, and the opening
     * hook is regenerated — so rebuilding never yields the identical video.
     */
    fun regenerateVariation() {
        val project = _state.value.project ?: return
        if (_state.value.exporting || _state.value.saving) return
        viewModelScope.launch {
            try {
                val seed = container.settings.nextVariationSeed()
                val avoid = runCatching { container.settings.lastVariationSignature.first() }
                    .getOrDefault("")
                val teacherName = runCatching { container.settings.teacherProfile.first().name }
                    .getOrDefault("")
                val variation = VariationEngine.build(
                    seed = seed, lessonKey = project.lessonId, lessonTitle = project.lessonTitle,
                    teacherName = teacherName, avoidSignature = avoid.ifBlank { null },
                )
                val visualPool = listOf(
                    VisualKind.CONCEPT, VisualKind.STEPS, VisualKind.DIAGRAM,
                    VisualKind.GENERIC, VisualKind.VOCAB, VisualKind.SUMMARY,
                ).shuffled(kotlin.random.Random(seed))
                var genericIndex = 0
                val newScenes = project.plan.scenes.mapIndexed { index, scene ->
                    val visual = if (scene.visual == VisualKind.CONCEPT || scene.visual == VisualKind.GENERIC) {
                        visualPool[genericIndex++ % visualPool.size]
                    } else scene.visual
                    scene.copy(
                        sceneStyle = variation.styleFor(index),
                        transition = variation.transitionFor(index),
                        visual = visual,
                        narration = if (index == 0 && scene.visual == VisualKind.TITLE) variation.greeting
                        else scene.narration,
                    )
                }
                container.settings.setLastVariationSignature(variation.signature)
                _state.value = _state.value.copy(
                    project = project.edited(
                        plan = project.plan.copy(
                            scenes = newScenes,
                            engineNote = project.plan.engineNote +
                                "\nتنوع تازه (موشن‌گرافی جدید): ${variation.signature}",
                        ),
                    ),
                    message = "ترکیب تازه‌ای از موشن‌گرافی و سبک ساخته شد. متن صحنه‌ها حفظ شده است؛ پیش‌نمایش را ببینید و دوباره تأیید کنید.",
                    error = null,
                )
                save(false)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _state.value = _state.value.copy(error = e.message ?: "ساخت تنوع تازه ناموفق بود.")
            }
        }
    }

    fun selectScene(index: Int) {
        _state.value = _state.value.copy(selectedScene = index.coerceAtLeast(0), playing = false)
    }

    fun togglePlay() { _state.value = _state.value.copy(playing = !_state.value.playing) }

    fun updateScene(index: Int, transform: (Scene) -> Scene) {
        val project = _state.value.project ?: return
        val scenes = project.plan.scenes.toMutableList()
        val scene = scenes.getOrNull(index) ?: return
        scenes[index] = transform(scene)
        _state.value = _state.value.copy(
            project = project.edited(plan = project.plan.copy(scenes = scenes)),
        )
        save(false)
    }

    fun addScene() {
        val project = _state.value.project ?: return
        val scenes = project.plan.scenes.toMutableList()
        scenes += Scene(
            id = UUID.randomUUID().toString(),
            title = "صحنهٔ جدید",
            narration = "متن روایت این صحنه را اینجا بنویسید.",
            bullets = listOf("نکتهٔ اول"),
            visual = VisualKind.CONCEPT,
            durationSec = 7f,
        )
        _state.value = _state.value.copy(
            project = project.edited(plan = project.plan.copy(scenes = scenes)),
            selectedScene = scenes.lastIndex,
        )
        save(false)
    }

    fun deleteScene(index: Int) {
        val project = _state.value.project ?: return
        val scenes = project.plan.scenes.toMutableList()
        if (scenes.size <= 1) {
            _state.value = _state.value.copy(message = "حداقل یک صحنه لازم است.")
            return
        }
        if (index !in scenes.indices) return
        scenes.removeAt(index)
        _state.value = _state.value.copy(
            project = project.edited(plan = project.plan.copy(scenes = scenes)),
            selectedScene = (index - 1).coerceAtLeast(0),
        )
        save(false)
    }

    fun moveScene(index: Int, delta: Int) {
        val project = _state.value.project ?: return
        val scenes = project.plan.scenes.toMutableList()
        val target = index + delta
        if (index !in scenes.indices || target !in scenes.indices || delta == 0) return
        val item = scenes.removeAt(index)
        scenes.add(target, item)
        _state.value = _state.value.copy(
            project = project.edited(plan = project.plan.copy(scenes = scenes)),
            selectedScene = target,
        )
        save(false)
    }

    fun setVoice(id: String) {
        val project = _state.value.project ?: return
        val voice = _state.value.voices.firstOrNull { it.id == id } ?: return
        _state.value = _state.value.copy(
            voiceId = id,
            project = project.copy(voiceId = id, voiceName = voice.name, approved = false, updatedAt = System.currentTimeMillis()),
        )
        save(false)
    }

    fun previewSceneAudio(index: Int) {
        val project = _state.value.project ?: return
        val scene = project.plan.scenes.getOrNull(index) ?: return
        val voice = _state.value.voices.firstOrNull { it.id == _state.value.voiceId }
        if (voice == null) {
            _state.value = _state.value.copy(message = "هیچ صدای فارسی فعالی روی دستگاه پیدا نشد.")
            return
        }
        viewModelScope.launch {
            val ok = container.tts.speak(effectiveNarration(scene), voice)
            if (!ok) _state.value = _state.value.copy(message = container.tts.lastError ?: "پخش صدا ناموفق بود.")
        }
    }

    fun stopAudio() = container.tts.stop()

    fun updateSettings(
        aspect: AspectRatio? = null,
        resolution: Resolution? = null,
        style: AnimationStyle? = null,
        captions: Boolean? = null,
        music: Boolean? = null,
        watermark: Boolean? = null,
        durationSec: Int? = null,
    ) {
        val project = _state.value.project ?: return
        val s = project.settings
        _state.value = _state.value.copy(
            project = project.edited(
                settings = s.copy(
                    aspect = aspect ?: s.aspect,
                    resolution = resolution ?: s.resolution,
                    style = style ?: s.style,
                    captions = captions ?: s.captions,
                    music = music ?: s.music,
                    watermark = watermark ?: s.watermark,
                    durationSec = durationSec?.coerceIn(60, 3600) ?: s.durationSec,
                )
            )
        )
        save(false)
    }

    fun save(showMessage: Boolean = true) {
        viewModelScope.launch {
            try {
                persist(showMessage)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _state.value = _state.value.copy(
                    error = e.message ?: "ذخیره ناموفق بود.",
                )
            }
        }
    }

    private suspend fun persist(showMessage: Boolean = false): Project? = saveMutex.withLock {
        val project = _state.value.project ?: return@withLock null
        _state.value = _state.value.copy(saving = true)
        try {
            container.projects.save(project)
            if (showMessage) _state.value = _state.value.copy(message = "پروژه ذخیره شد.", error = null)
            project
        } finally {
            _state.value = _state.value.copy(saving = false)
        }
    }

    fun approve() {
        if (_state.value.saving || _state.value.exporting) return
        val project = _state.value.project ?: return
        if (project.plan.scenes.isEmpty()) {
            _state.value = _state.value.copy(error = "سناریو خالی است.")
            return
        }
        val updated = project.copy(approved = !project.approved, updatedAt = System.currentTimeMillis())
        _state.value = _state.value.copy(project = updated, saving = true)
        viewModelScope.launch {
            try {
                val saved = persist() ?: return@launch
                _state.value = _state.value.copy(
                    message = if (saved.approved)
                        "پروژه تأیید شد. حالا به زبانهٔ «خروجی» بروید و «ساخت MP4» را بزنید."
                    else "تأیید پروژه برداشته شد.",
                    error = null,
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (_state.value.project == updated) _state.value = _state.value.copy(project = project)
                _state.value = _state.value.copy(error = e.message ?: "ذخیرهٔ تأیید ناموفق بود.")
            }
        }
    }

    fun addOverride(
        sceneIndex: Int,
        wrong: String,
        correct: String,
        scope: String,
        audioPath: String? = null,
    ) {
        if (wrong.isBlank() || correct.isBlank()) {
            _state.value = _state.value.copy(error = "هر دو عبارت اشتباه و درست را وارد کنید.")
            return
        }
        val project = _state.value.project ?: return
        val scene = project.plan.scenes.getOrNull(sceneIndex) ?: return
        viewModelScope.launch {
            container.overrides.save(
                OverrideEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = project.id,
                    sceneId = if (scope == "global") "" else scene.id,
                    originalText = wrong,
                    replacementText = correct,
                    scope = scope,
                    audioPath = audioPath,
                    approved = true,
                    createdAt = System.currentTimeMillis(),
                )
            )
            val current = _state.value.project ?: return@launch
            _state.value = _state.value.copy(project = current.copy(approved = false, updatedAt = System.currentTimeMillis()))
            save(false)
            _state.value = _state.value.copy(
                message = if (audioPath != null)
                    "تلفظ ضبط‌شده ثبت شد؛ در ساخت ویدیو، صدای همین صحنه با ضبط شما جایگزین می‌شود."
                else "اصلاح تلفظ ثبت شد و در ساخت ویدیو اعمال می‌شود.",
            )
        }
    }

    fun deleteOverride(id: String) = viewModelScope.launch {
        val entity = _state.value.overrides.firstOrNull { it.id == id }
        container.overrides.delete(id)
        entity?.audioPath?.let { path -> runCatching { java.io.File(path).delete() } }
    }

    fun generateAssessment() {
        val project = _state.value.project ?: return
        val pair = container.catalog.findBookForLesson(project.lessonId)
        if (pair == null) {
            _state.value = _state.value.copy(error = "درس مرجع برای تولید ارزشیابی پیدا نشد.")
            return
        }
        val items = container.engine.buildAssessment(pair.second, project.plan)
        _state.value = _state.value.copy(assessment = items, message = "${items.size} سؤال و کارت مرور ساخته شد.")
    }

    fun toggleAssessmentApproved(id: String) {
        _state.value = _state.value.copy(
            assessment = _state.value.assessment.map { if (it.id == id) it.copy(approved = !it.approved) else it }
        )
    }

    fun export() {
        val project = _state.value.project ?: return
        if (_state.value.exporting) return
        val scenes = project.plan.scenes
        if (scenes.isEmpty()) {
            _state.value = _state.value.copy(error = "سناریو خالی است.")
            return
        }
        cancelFlag.set(false)
        // The teacher picks the final video duration (1..60 min); scene timings scale to fit.
        if (!project.approved) {
            _state.value = _state.value.copy(error = "پیش از ساخت ویدیو، سناریوی فعلی را تأیید کنید.")
            return
        }
        _state.value = _state.value.copy(exporting = true, error = null, lastExport = null)
        exportJob = viewModelScope.launch {
            runCatching {
                val saved = persist() ?: error("پروژه پیدا نشد.")
                check(saved == project && saved.approved) { "سناریو تغییر کرده است؛ دوباره آن را تأیید کنید." }
                val renderScenes = project.scaledScenes().map { it.copy(narration = effectiveNarration(it)) }
                val voice = _state.value.voices.firstOrNull { it.id == _state.value.voiceId }
                val effective = project.copy(
                    plan = project.plan.copy(scenes = renderScenes),
                    voiceId = voice?.id ?: "",
                    voiceName = voice?.name ?: "بدون گوینده",
                )
                // Teacher-recorded pronunciation for a scene replaces that
                // scene's synthesised narration in the render (scene scope only).
                val sceneAudioOverrides = _state.value.overrides
                    .filter { it.approved && !it.audioPath.isNullOrBlank() && it.scope != "global" }
                    .associate { it.sceneId to java.io.File(it.audioPath!!) }
                    .filterValues { it.exists() && it.length() > 0 }
                val result = container.exporter.export(
                    project = effective,
                    voice = voice,
                    onProgress = { progress ->
                        _state.value = _state.value.copy(exportProgress = progress)
                    },
                    isCancelled = { cancelFlag.get() },
                    sceneAudioOverrides = sceneAudioOverrides,
                )
                val info = RenderInfo(
                    id = UUID.randomUUID().toString(),
                    projectId = project.id,
                    path = result.file.absolutePath,
                    uri = result.uri.toString(),
                    aspect = project.settings.aspect.label,
                    resolution = project.settings.resolution.label,
                    durationMs = result.durationMs,
                    sizeBytes = result.file.length(),
                    createdAt = System.currentTimeMillis(),
                    hasAudio = result.hasAudio,
                    note = if (result.warnings.isEmpty()) "" else result.warnings.joinToString(" | "),
                )
                container.renders.save(info)
                _state.value = _state.value.copy(
                    exporting = false,
                    exportProgress = null,
                    lastExport = info,
                    message = "ویدیو ساخته شد: ${result.file.name}",
                )
            }.onFailure { e ->
                val cancelled = e is kotlinx.coroutines.CancellationException
                _state.value = _state.value.copy(
                    exporting = false,
                    exportProgress = null,
                    error = if (cancelled) null else (e.message ?: "ساخت ویدیو ناموفق بود."),
                    message = if (cancelled) "ساخت ویدیو لغو شد." else null,
                )
                if (cancelled) throw e
            }
        }
    }

    fun cancelExport() {
        cancelFlag.set(true)
        exportJob?.cancel()
        container.tts.stop()
    }

    fun deleteRender(id: String) = viewModelScope.launch { container.renders.delete(id) }

    fun clearMessage() { _state.value = _state.value.copy(message = null, error = null) }

    private fun effectiveNarration(scene: Scene): String {
        var text = scene.narration
        _state.value.overrides
            .filter { it.approved && it.originalText.isNotBlank() && (it.scope == "global" || it.sceneId == scene.id) }
            .forEach { o -> text = text.replace(o.originalText, o.replacementText) }
        return text
    }
    override fun onCleared() {
        cancelFlag.set(true)
        container.tts.stop()
        super.onCleared()
    }


    companion object {
        fun factory(container: AppContainer, projectId: String) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                EditorViewModel(container, projectId) as T
        }
    }
}
