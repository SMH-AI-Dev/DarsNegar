package ir.darsnegar.ai.data.repo

import ir.darsnegar.ai.data.local.DarsNegarDatabase
import ir.darsnegar.ai.data.local.OverrideEntity
import ir.darsnegar.ai.data.local.VoiceProfileEntity
import ir.darsnegar.ai.data.model.VoiceQualityReport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

data class SavedVoiceProfile(
    val id: String,
    val name: String,
    val gender: String,
    val style: String,
    val provider: String,
    val samplePath: String,
    val quality: VoiceQualityReport,
    val consent: Boolean,
    val durationMs: Long,
    val createdAt: Long,
)

class VoiceRepository(db: DarsNegarDatabase) {
    private val dao = db.voiceProfileDao()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val profiles: Flow<List<SavedVoiceProfile>> = dao.observeAll().map { list -> list.map { it.toDomain() } }
    val count: Flow<Int> = dao.observeCount()

    suspend fun save(profile: SavedVoiceProfile) {
        dao.insert(
            VoiceProfileEntity(
                id = profile.id,
                name = profile.name,
                gender = profile.gender,
                style = profile.style,
                provider = profile.provider,
                samplePath = profile.samplePath,
                qualityJson = json.encodeToString(VoiceQualityReport.serializer(), profile.quality),
                consent = profile.consent,
                durationMs = profile.durationMs,
                createdAt = profile.createdAt,
            )
        )
    }

    suspend fun delete(id: String) = dao.delete(id)

    private fun VoiceProfileEntity.toDomain() = SavedVoiceProfile(
        id = id,
        name = name,
        gender = gender,
        style = style,
        provider = provider,
        samplePath = samplePath,
        quality = runCatching { json.decodeFromString(VoiceQualityReport.serializer(), qualityJson) }
            .getOrDefault(VoiceQualityReport()),
        consent = consent,
        durationMs = durationMs,
        createdAt = createdAt,
    )
}

class OverrideRepository(db: DarsNegarDatabase) {
    private val dao = db.overrideDao()

    fun observe(projectId: String): Flow<List<OverrideEntity>> = dao.observeByProject(projectId)
    suspend fun all(projectId: String): List<OverrideEntity> = dao.getByProject(projectId)
    suspend fun save(entity: OverrideEntity) = dao.insert(entity)
    suspend fun delete(id: String) = dao.delete(id)
}
