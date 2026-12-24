package ir.darsnegar.ai.data.repo

import ir.darsnegar.ai.data.local.DarsNegarDatabase
import ir.darsnegar.ai.data.local.ProjectEntity
import ir.darsnegar.ai.data.model.ExportSettings
import ir.darsnegar.ai.data.model.Project
import ir.darsnegar.ai.data.model.Scene
import ir.darsnegar.ai.data.model.ScriptPlan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

class ProjectRepository(db: DarsNegarDatabase) {
    private val dao = db.projectDao()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; isLenient = true }

    fun observeProjects(): Flow<List<Project>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeRecent(limit: Int = 4): Flow<List<Project>> =
        dao.observeRecent(limit).map { list -> list.map { it.toDomain() } }

    fun observeProject(id: String): Flow<Project?> = dao.observeById(id).map { it?.toDomain() }

    fun observeCount(): Flow<Int> = dao.observeCount()

    suspend fun get(id: String): Project? = dao.getById(id)?.toDomain()

    suspend fun save(project: Project) {
        dao.upsert(project.toEntity(json))
    }

    suspend fun delete(id: String) = dao.delete(id)

    private fun ProjectEntity.toDomain(): Project {
        val plan = runCatching { json.decodeFromString(ScriptPlan.serializer(), scriptJson) }
            .getOrElse { ScriptPlan() }
        val scenes = runCatching { json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(Scene.serializer()), scenesJson) }
            .getOrElse { plan.scenes }
        val mergedPlan = plan.copy(scenes = scenes)
        val settings = runCatching { json.decodeFromString(ExportSettings.serializer(), settingsJson) }
            .getOrElse { ExportSettings() }
        return Project(
            id = id,
            title = title,
            bookId = bookId,
            bookTitle = bookTitle,
            lessonId = lessonId,
            lessonTitle = lessonTitle,
            grade = grade,
            academicYear = academicYear,
            voiceId = voiceId,
            voiceName = voiceName,
            plan = mergedPlan,
            settings = settings,
            approved = approved,
            thumbnailPath = thumbnailPath,
            teacherNote = teacherNote,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    private fun Project.toEntity(json: Json) = ProjectEntity(
        id = id,
        title = title,
        bookId = bookId,
        bookTitle = bookTitle,
        lessonId = lessonId,
        lessonTitle = lessonTitle,
        grade = grade,
        academicYear = academicYear,
        voiceId = voiceId,
        voiceName = voiceName,
        scriptJson = json.encodeToString(ScriptPlan.serializer(), plan.copy(scenes = emptyList())),
        scenesJson = json.encodeToString(kotlinx.serialization.builtins.ListSerializer(Scene.serializer()), plan.scenes),
        settingsJson = json.encodeToString(ExportSettings.serializer(), settings),
        approved = approved,
        thumbnailPath = thumbnailPath,
        teacherNote = teacherNote,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
