package ir.darsnegar.ai.data.repo

import android.content.Context
import android.net.Uri
import ir.darsnegar.ai.data.model.Book
import ir.darsnegar.ai.data.model.CatalogRoot
import ir.darsnegar.ai.data.model.Chapter
import ir.darsnegar.ai.data.model.ContentBlock
import ir.darsnegar.ai.data.model.Lesson
import ir.darsnegar.ai.data.pdf.PdfProcessor
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class CatalogRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val importedDir = File(context.filesDir, "imported_books").apply { mkdirs() }
    private val imported = MutableStateFlow(loadImportedBooks())
    val importedBooks = imported.asStateFlow()

    val catalog: CatalogRoot by lazy {
        val text = context.assets.open("catalog/catalog.json").bufferedReader().use { it.readText() }
        json.decodeFromString(CatalogRoot.serializer(), text)
    }

    private fun loadImportedBooks(): List<Book> = importedDir.listFiles { file ->
        file.extension == "json"
    }.orEmpty().mapNotNull { file ->
        runCatching { json.decodeFromString(Book.serializer(), file.readText()) }.getOrNull()
    }.sortedBy { it.title }

    fun currentYear() = catalog.years.firstOrNull { it.isCurrent } ?: catalog.years.firstOrNull()
    fun books() = imported.value + catalog.books
    fun booksForGrade(grade: Int) = books().filter { it.grade == grade.toString() }
    fun booksForGrade(grade: String) = books().filter { it.grade == grade }
    fun findBook(bookId: String) = books().firstOrNull { it.id == bookId }
    fun originalPdf(bookId: String): File? = if (bookId.startsWith("import-")) {
        File(importedDir, "$bookId.pdf").takeIf { it.isFile }
    } else null

    suspend fun importBook(uri: Uri, grade: Int, title: String): Result<Book> = withContext(Dispatchers.IO) {
        val id = "import-" + UUID.randomUUID().toString()
        val pdf = File(importedDir, "$id.pdf")
        val metadata = File(importedDir, "$id.json")
        val pending = File(importedDir, "$id.tmp")
        runCatching {
            require(grade in 1..12 && title.isNotBlank()) { "نام کتاب و پایه را وارد کنید." }
            val input = context.contentResolver.openInputStream(uri)
                ?: error("امکان خواندن فایل وجود ندارد.")
            input.use { source -> pdf.outputStream().use { source.copyTo(it) } }
            val result = PdfProcessor.extractTextFromPdf(pdf.absolutePath, context)
            require(result.success && result.totalPages > 0) { "فایل PDF قابل خواندن نیست." }
            val blocks = result.pages.filter { it.text.isNotBlank() }.map { page ->
                ContentBlock(id = "$id-p${page.pageNumber}", type = "صفحه", text = page.text, page = page.pageNumber)
            }
            require(blocks.isNotEmpty()) { "این PDF متن قابل استخراج ندارد. نسخه متنی کتاب را انتخاب کنید." }
            val lesson = Lesson(
                id = "$id-lesson",
                title = "صفحه‌های کتاب",
                summary = "انتخاب صفحه‌های کتاب برای روایت",
                pageRange = "1–${result.totalPages}",
                contentBlocks = blocks,
            )
            val book = Book(
                id = id, title = title.trim(), subject = title.trim(), grade = grade.toString(),
                icon = "book", color = 0xFF397A76, sourceNote = "PDF واردشده توسط کاربر",
                chapters = listOf(Chapter("$id-chapter", "کتاب کامل", listOf(lesson))),
            )
            pending.writeText(json.encodeToString(Book.serializer(), book))
            check(pending.renameTo(metadata)) { "ذخیره کتاب انجام نشد." }
            imported.value = loadImportedBooks()
            book
        }.onFailure { pdf.delete(); pending.delete(); metadata.delete() }
    }

    suspend fun downloadBook(bookId: String): String? {
        val book = findBook(bookId) ?: return null
        val dir = File(context.filesDir, "downloads").apply { mkdirs() }
        val file = File(dir, "${book.id}.json")
        file.writeText(json.encodeToString(Book.serializer(), book))
        return file.absolutePath
    }

    fun findLesson(bookId: String, lessonId: String): Lesson? =
        findBook(bookId)?.chapters?.flatMap { it.lessons }?.firstOrNull { it.id == lessonId }

    fun findBookForLesson(lessonId: String): Pair<Book, Lesson>? {
        for (book in books()) for (chapter in book.chapters) {
            chapter.lessons.firstOrNull { it.id == lessonId }?.let { return book to it }
        }
        return null
    }

    fun firstLesson(): Triple<Book, String, Lesson>? {
        val book = books().firstOrNull() ?: return null
        val chapter = book.chapters.firstOrNull() ?: return null
        val lesson = chapter.lessons.firstOrNull() ?: return null
        return Triple(book, chapter.id, lesson)
    }
}
