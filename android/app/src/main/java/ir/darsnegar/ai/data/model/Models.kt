package ir.darsnegar.ai.data.model

import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------------
// Textbook catalogue (bundled sample content, explicitly marked as sample)
// ---------------------------------------------------------------------------

@Serializable
data class CatalogRoot(
    val years: List<AcademicYear> = emptyList(),
    val books: List<Book> = emptyList(),
)

@Serializable
data class AcademicYear(
    val id: String,
    val label: String,
    val isCurrent: Boolean = false,
    val note: String = "",
)

@Serializable
data class Book(
    val id: String,
    val title: String,
    val subject: String,
    val grade: String,
    val icon: String,
    val color: Long,
    val verified: Boolean = false,
    val sourceNote: String = "",
    val chapters: List<Chapter> = emptyList(),
)

@Serializable
data class Chapter(
    val id: String,
    val title: String,
    val lessons: List<Lesson> = emptyList(),
)

@Serializable
data class Lesson(
    val id: String,
    val title: String,
    val summary: String,
    val pageRange: String = "",
    val objectives: List<String> = emptyList(),
    val concepts: List<String> = emptyList(),
    val misconceptions: List<String> = emptyList(),
    val examples: List<String> = emptyList(),
    val quiz: List<QuizItem> = emptyList(),
    val visualHint: VisualKind = VisualKind.CONCEPT,
    val contentBlocks: List<ContentBlock> = emptyList(),
)

@Serializable
data class ContentBlock(
    val id: String,
    val type: String,
    val text: String,
    val page: Int = 0,
    val isOriginal: Boolean = true,
)

@Serializable
data class QuizItem(
    val question: String,
    val options: List<String> = emptyList(),
    val answerIndex: Int = 0,
    val explanation: String = "",
    val kind: String = "multiple_choice",
)

@Serializable
data class LlmPromptFile(
    val id: String,
    val title: String,
    val description: String,
    val systemPrompt: String,
    val userPromptTemplate: String,
    val outputFormat: String,
    val temperature: Double = 0.2,
    val maxTokens: Int = 512,
)

// ---------------------------------------------------------------------------
// Script and scenes
// ---------------------------------------------------------------------------

@Serializable
enum class VisualKind {
    TITLE, CONCEPT, FRACTION, RATIO, EYE, NUMBER_LINE, STEPS, VOCAB, SUMMARY, DIAGRAM, GENERIC
}

@Serializable
enum class AnimationStyle(val label: String) {
    FLAT("موشن‌گرافیک تخت"),
    CARTOON("انیمیشن کارتونی"),
    PAPER("کاغذ بریده"),
    INFOGRAPHIC("اینفوگرافیک آموزشی"),
    THREE_D("نمای سه‌بعدی"),
    WHITEBOARD("وایت‌بورد"),
    STORY("قصه‌گویی تصویری"),
    DIAGRAM("نمودار متحرک"),
    KINETIC("تایپوگرافی متحرک"),
    MIXED("رسانه ترکیبی"),
}

@Serializable
data class Scene(
    val id: String,
    val title: String,
    val narration: String,
    val bullets: List<String> = emptyList(),
    val visual: VisualKind = VisualKind.GENERIC,
    val originalText: String = "",
    val durationSec: Float = 6f,
    val accent: Int = 0,
    val isOriginal: Boolean = false,
    // --- Variation metadata (added in v1.2, backward compatible) ---
    val sceneStyle: AnimationStyle? = null,
    val transition: String = "fade",
    val template: String = "",
)

@Serializable
data class ScriptPlan(
    val objectives: List<String> = emptyList(),
    val concepts: List<String> = emptyList(),
    val misconceptions: List<String> = emptyList(),
    val visualIdeas: List<String> = emptyList(),
    val reviewQuestions: List<String> = emptyList(),
    val scenes: List<Scene> = emptyList(),
    val sourceExcerpt: String = "",
    val engineNote: String = "",
)

// ---------------------------------------------------------------------------
// Voice
// ---------------------------------------------------------------------------

enum class VoiceGender(val label: String) {
    FEMALE("زن"),
    MALE("مرد"),
    UNSPECIFIED("نامشخص")
}

data class VoiceInfo(
    val id: String,
    val name: String,
    val gender: VoiceGender,
    val style: String,
    val provider: String,
    val model: String,
    val available: Boolean,
    val isSystem: Boolean = false,
    val description: String = "",
    val pitch: Float = 1f,
    val rate: Float = 1f,
    val systemVoiceName: String? = null,
)

@Serializable
data class VoiceQualityReport(
    val durationMs: Long = 0,
    val peak: Float = 0f,
    val rms: Float = 0f,
    val clippingPercent: Float = 0f,
    val noiseFloorDb: Float = -60f,
    val score: Int = 0,
    val notes: List<String> = emptyList(),
)

// ---------------------------------------------------------------------------
// Export
// ---------------------------------------------------------------------------

@Serializable
enum class AspectRatio(val label: String, val width: Int, val height: Int) {
    LANDSCAPE("۱۶:۹ افقی", 16, 9),
    PORTRAIT("۹:۱۶ عمودی", 9, 16),
    SQUARE("۱:۱ مربع", 1, 1);

    fun pixels(resolution: Resolution): Pair<Int, Int> = when (this) {
        LANDSCAPE -> if (resolution == Resolution.HD) 1280 to 720 else 1920 to 1080
        PORTRAIT -> if (resolution == Resolution.HD) 720 to 1280 else 1080 to 1920
        SQUARE -> if (resolution == Resolution.HD) 720 to 720 else 1080 to 1080
    }
}

@Serializable
enum class Resolution(val label: String) {
    HD("۷۲۰p"),
    FHD("۱۰۸۰p")
}

@Serializable
data class ExportSettings(
    val aspect: AspectRatio = AspectRatio.LANDSCAPE,
    val resolution: Resolution = Resolution.HD,
    val captions: Boolean = true,
    val music: Boolean = true,
    val style: AnimationStyle = AnimationStyle.FLAT,
    val intro: Boolean = true,
    val outro: Boolean = true,
    val watermark: Boolean = true,
    val durationSec: Int = 60,
    // When true, every scene uses its own rotation style/transition so that
    // consecutive videos never share the same visual rhythm.
    val variation: Boolean = true,
)

@Serializable
data class Project(
    val id: String,
    val title: String,
    val bookId: String,
    val bookTitle: String,
    val lessonId: String,
    val lessonTitle: String,
    val grade: String,
    val academicYear: String,
    val voiceId: String,
    val voiceName: String,
    val plan: ScriptPlan,
    val settings: ExportSettings,
    val approved: Boolean,
    val thumbnailPath: String? = null,
    val teacherNote: String = "",
    val createdAt: Long,
    val updatedAt: Long,
)

data class RenderInfo(
    val id: String,
    val projectId: String,
    val path: String,
    val uri: String,
    val aspect: String,
    val resolution: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val createdAt: Long,
    val hasAudio: Boolean,
    val note: String = "",
)

fun Project.edited(plan: ScriptPlan = this.plan, settings: ExportSettings = this.settings): Project {
    if (plan == this.plan && settings == this.settings) return this
    return copy(plan = plan, settings = settings, approved = false, updatedAt = System.currentTimeMillis())
}

fun Project.scaledScenes(): List<Scene> {
    val scenes = plan.scenes
    require(scenes.isNotEmpty()) { "سناریو خالی است." }
    require(scenes.all { it.durationSec.isFinite() && it.durationSec > 0f }) { "مدت صحنه نامعتبر است." }
    val total = scenes.sumOf { it.durationSec.toDouble() }
    val target = settings.durationSec.coerceIn(60, 3600).toDouble()
    return scenes.map { scene -> scene.copy(durationSec = (scene.durationSec / total * target).toFloat()) }
}
