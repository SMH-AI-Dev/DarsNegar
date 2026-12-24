package ir.darsnegar.ai.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects ORDER BY updatedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    fun observeById(id: String): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getById(id: String): ProjectEntity?

    @Query("SELECT COUNT(*) FROM projects")
    fun observeCount(): Flow<Int>

    @Upsert
    suspend fun upsert(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface OverrideDao {
    @Query("SELECT * FROM pronunciation_overrides WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeByProject(projectId: String): Flow<List<OverrideEntity>>

    @Query("SELECT * FROM pronunciation_overrides WHERE projectId = :projectId ORDER BY createdAt DESC")
    suspend fun getByProject(projectId: String): List<OverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: OverrideEntity)

    @Query("DELETE FROM pronunciation_overrides WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface VoiceProfileDao {
    @Query("SELECT * FROM voice_profiles ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<VoiceProfileEntity>>

    @Query("SELECT COUNT(*) FROM voice_profiles")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: VoiceProfileEntity)

    @Query("DELETE FROM voice_profiles WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface RenderDao {
    @Query("SELECT * FROM renders WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeByProject(projectId: String): Flow<List<RenderEntity>>

    @Query("SELECT * FROM renders ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<RenderEntity>>

    @Query("SELECT COUNT(*) FROM renders")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RenderEntity)

    @Query("DELETE FROM renders WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM imported_documents ORDER BY importedAt DESC")
    fun observeAll(): Flow<List<DocumentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DocumentEntity)

    @Query("DELETE FROM imported_documents WHERE id = :id")
    suspend fun delete(id: String)
}
