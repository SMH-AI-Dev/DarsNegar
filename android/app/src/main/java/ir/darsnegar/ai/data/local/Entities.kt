package ir.darsnegar.ai.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val bookId: String,
    val bookTitle: String,
    val lessonId: String,
    val lessonTitle: String,
    val grade: String,
    val academicYear: String,
    val voiceId: String,
    val voiceName: String,
    val scriptJson: String,
    val scenesJson: String,
    val settingsJson: String,
    val approved: Boolean,
    val thumbnailPath: String?,
    val teacherNote: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "pronunciation_overrides")
data class OverrideEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val sceneId: String,
    val originalText: String,
    val replacementText: String,
    val scope: String,
    val audioPath: String?,
    val approved: Boolean,
    val createdAt: Long,
)

@Entity(tableName = "voice_profiles")
data class VoiceProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val gender: String,
    val style: String,
    val provider: String,
    val samplePath: String,
    val qualityJson: String,
    val consent: Boolean,
    val durationMs: Long,
    val createdAt: Long,
)

@Entity(tableName = "renders")
data class RenderEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val path: String,
    val uri: String,
    val aspect: String,
    val resolution: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val hasAudio: Boolean,
    val note: String,
    val createdAt: Long,
)

@Entity(tableName = "imported_documents")
data class DocumentEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val localPath: String,
    val pageCount: Int,
    val importedAt: Long,
    val note: String,
)
