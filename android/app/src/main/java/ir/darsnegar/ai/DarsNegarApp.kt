package ir.darsnegar.ai

import android.app.Application
import ir.darsnegar.ai.data.local.DarsNegarDatabase
import ir.darsnegar.ai.data.repo.CatalogRepository
import ir.darsnegar.ai.data.repo.DocumentRepository
import ir.darsnegar.ai.data.repo.OverrideRepository
import ir.darsnegar.ai.data.repo.ProjectRepository
import ir.darsnegar.ai.data.repo.RenderRepository
import ir.darsnegar.ai.data.repo.SettingsRepository
import ir.darsnegar.ai.data.repo.VoiceRepository
import ir.darsnegar.ai.domain.EducationalEngine
import ir.darsnegar.ai.domain.LlmPromptRepository
import ir.darsnegar.ai.render.VideoExporter
import ir.darsnegar.ai.voice.TtsEngine

/**
 * Manual dependency container. Everything is created lazily on first use so
 * that app startup stays fast and the TTS engine only initialises when a
 * voice feature is actually used.
 */
class AppContainer(private val app: Application) {

    private val database: DarsNegarDatabase by lazy { DarsNegarDatabase.get(app) }

    val catalog: CatalogRepository by lazy { CatalogRepository(app) }
    val projects: ProjectRepository by lazy { ProjectRepository(database) }
    val voices: VoiceRepository by lazy { VoiceRepository(database) }
    val overrides: OverrideRepository by lazy { OverrideRepository(database) }
    val renders: RenderRepository by lazy { RenderRepository(database) }
    val documents: DocumentRepository by lazy { DocumentRepository(database) }
    val settings: SettingsRepository by lazy { SettingsRepository(app) }
    val engine: EducationalEngine by lazy { EducationalEngine() }
    val llmPrompts: LlmPromptRepository by lazy { LlmPromptRepository(app) }
    val tts: TtsEngine by lazy { TtsEngine(app) }
    val exporter: VideoExporter by lazy { VideoExporter(app, tts) }
}

class DarsNegarApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        instance = this
    }

    companion object {
        lateinit var instance: DarsNegarApp
            private set
    }
}
