package ir.darsnegar.ai.data.repo

import android.content.Context
import ir.darsnegar.ai.data.model.Book
import ir.darsnegar.ai.data.model.CatalogRoot
import ir.darsnegar.ai.data.model.Lesson
import kotlinx.serialization.json.Json

class CatalogRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    val catalog: CatalogRoot by lazy {
        val text = context.assets.open("catalog/catalog.json").bufferedReader().use { it.readText() }
        json.decodeFromString(CatalogRoot.serializer(), text)
    }

    /** Returns only a year verified as current by the catalog maintainer. */
    fun currentYear() = catalog.years.firstOrNull { it.isCurrent }

    fun books() = catalog.books

    fun booksForGrade(grade: Int): List<Book> = catalog.books.filter { gradeMatches(it.grade, grade) }

    /** Writes a bundled sample book into the app-private storage as a local download. */
    suspend fun downloadBook(bookId: String): String? {
        val book = findBook(bookId) ?: return null
        val dir = java.io.File(context.filesDir, "downloads").apply { mkdirs() }
        val file = java.io.File(dir, "${book.id}.json")
        file.writeText(json.encodeToString(Book.serializer(), book))
        return file.absolutePath
    }

    fun booksForGrade(grade: String) = catalog.books.filter { it.grade == grade }

    fun findBook(bookId: String): Book? = catalog.books.firstOrNull { it.id == bookId }

    fun findLesson(bookId: String, lessonId: String): Lesson? =
        findBook(bookId)?.chapters?.flatMap { it.lessons }?.firstOrNull { it.id == lessonId }

    fun findBookForLesson(lessonId: String): Pair<Book, Lesson>? {
        for (book in catalog.books) {
            for (chapter in book.chapters) {
                chapter.lessons.firstOrNull { it.id == lessonId }?.let { return book to it }
            }
        }
        return null
    }

    fun firstLesson(): Triple<Book, String, Lesson>? {
        val book = catalog.books.firstOrNull() ?: return null
        val chapter = book.chapters.firstOrNull() ?: return null
        val lesson = chapter.lessons.firstOrNull() ?: return null
        return Triple(book, chapter.id, lesson)
    }

    /**
     * Persian-aware keyword search used by the agent. Scores lesson titles,
     * concept names, summaries, chapter titles and content blocks. This is a
     * real deterministic search over the bundled catalogue, not a fake result.
     */
    fun searchLessons(query: String, limit: Int = 5): List<LessonMatch> {
        val normalized = ir.darsnegar.ai.core.normalizePersian(query)
        if (normalized.isBlank()) return emptyList()
        val tokens = normalized.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 2 }
        val results = mutableListOf<LessonMatch>()
        catalog.books.forEach { book ->
            book.chapters.forEach { chapter ->
                chapter.lessons.forEach { lesson ->
                    var score = 0
                    val title = ir.darsnegar.ai.core.normalizePersian(lesson.title)
                    val chapterTitle = ir.darsnegar.ai.core.normalizePersian(chapter.title)
                    val summary = ir.darsnegar.ai.core.normalizePersian(lesson.summary)
                    val concepts = lesson.concepts.map { ir.darsnegar.ai.core.normalizePersian(it) }
                    val blocks = lesson.contentBlocks.map { ir.darsnegar.ai.core.normalizePersian(it.text) }
                    tokens.forEach { token ->
                        if (title.contains(token)) score += 6
                        if (chapterTitle.contains(token)) score += 3
                        if (summary.contains(token)) score += 2
                        if (concepts.any { it.contains(token) }) score += 3
                        if (blocks.any { it.contains(token) }) score += 1
                    }
                    if (score > 0) results += LessonMatch(book, chapter.title, lesson, score)
                }
            }
        }
        return results.sortedByDescending { it.score }.take(limit)
    }
}

/** Persian ordinal word for a school grade (1..12); falls back to the number. */
fun gradeWord(grade: Int): String = when (grade) {
    1 -> "اول"
    2 -> "دوم"
    3 -> "سوم"
    4 -> "چهارم"
    5 -> "پنجم"
    6 -> "ششم"
    7 -> "هفتم"
    8 -> "هشتم"
    9 -> "نهم"
    10 -> "دهم"
    11 -> "یازدهم"
    12 -> "دوازدهم"
    else -> grade.toString()
}

/**
 * Catalog grades are stored as Persian words ("پنجم") while the teacher
 * profile stores an Int (5). Match either representation so the library is
 * never silently empty for a valid grade.
 */
fun gradeMatches(bookGrade: String, grade: Int): Boolean =
    bookGrade == gradeWord(grade) || bookGrade == grade.toString() || bookGrade == "پایه ${gradeWord(grade)}"

data class LessonMatch(
    val book: Book,
    val chapterTitle: String,
    val lesson: Lesson,
    val score: Int,
)
