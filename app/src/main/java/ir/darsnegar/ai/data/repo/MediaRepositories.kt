package ir.darsnegar.ai.data.repo

import ir.darsnegar.ai.data.local.DarsNegarDatabase
import ir.darsnegar.ai.data.local.DocumentEntity
import ir.darsnegar.ai.data.local.RenderEntity
import ir.darsnegar.ai.data.model.RenderInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RenderRepository(db: DarsNegarDatabase) {
    private val dao = db.renderDao()

    fun observeAll(): Flow<List<RenderInfo>> = dao.observeAll().map { list -> list.map { it.toDomain() } }
    fun observeFor(projectId: String): Flow<List<RenderInfo>> =
        dao.observeByProject(projectId).map { list -> list.map { it.toDomain() } }
    val count: Flow<Int> = dao.observeCount()

    suspend fun save(info: RenderInfo) {
        dao.insert(
            RenderEntity(
                id = info.id,
                projectId = info.projectId,
                path = info.path,
                uri = info.uri,
                aspect = info.aspect,
                resolution = info.resolution,
                durationMs = info.durationMs,
                sizeBytes = info.sizeBytes,
                hasAudio = info.hasAudio,
                note = info.note,
                createdAt = info.createdAt,
            )
        )
    }

    suspend fun delete(id: String) = dao.delete(id)

    private fun RenderEntity.toDomain() = RenderInfo(
        id = id,
        projectId = projectId,
        path = path,
        uri = uri,
        aspect = aspect,
        resolution = resolution,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        createdAt = createdAt,
        hasAudio = hasAudio,
        note = note,
    )
}

class DocumentRepository(db: DarsNegarDatabase) {
    private val dao = db.documentDao()
    val documents: Flow<List<DocumentEntity>> = dao.observeAll()
    suspend fun save(entity: DocumentEntity) = dao.insert(entity)
    suspend fun delete(id: String) = dao.delete(id)
}
