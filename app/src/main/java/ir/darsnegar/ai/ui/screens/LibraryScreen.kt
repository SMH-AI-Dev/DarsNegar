package ir.darsnegar.ai.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.darsnegar.ai.AppContainer
import ir.darsnegar.ai.core.Amber
import ir.darsnegar.ai.core.Teal
import ir.darsnegar.ai.data.model.Book
import ir.darsnegar.ai.data.model.Lesson
import ir.darsnegar.ai.data.repo.TeacherProfile
import ir.darsnegar.ai.ui.components.ElevatedCardContainer
import ir.darsnegar.ai.ui.components.InfoBanner
import ir.darsnegar.ai.ui.components.Pill
import ir.darsnegar.ai.ui.components.ScreenHeader
import ir.darsnegar.ai.ui.components.SectionHeader
import ir.darsnegar.ai.ui.components.bookIcon
import ir.darsnegar.ai.ui.components.BannerTone

@Composable
fun LibraryScreen(
    container: AppContainer,
    onOpenLesson: (String, String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    var openPdf by rememberSaveable { mutableStateOf<String?>(null) }
    val catalog = remember { container.catalog.catalog }
    val profile by container.settings.teacherProfile.collectAsStateWithLifecycle(initialValue = TeacherProfile())
    val downloaded by container.settings.downloadedBooks.collectAsStateWithLifecycle(initialValue = emptySet())
    val imported by container.catalog.importedBooks.collectAsStateWithLifecycle()
    val books = remember(profile.grade, imported) { container.catalog.booksForGrade(profile.grade) }
    val year = remember { container.catalog.currentYear() }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "کتابخانهٔ درس‌ها",
            subtitle = year?.label ?: "کتاب‌های درسی",
        )
        ImportBookButton(container, profile.grade)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            placeholder = { Text("جست‌وجوی کتاب، فصل یا درس…") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
            shape = RoundedCornerShape(16.dp),
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
        ) {
            item {
                InfoBanner(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    text = "کتاب‌های نمونه همراه برنامه هستند. می‌توانید PDF مجاز کتاب‌های پایهٔ خود را اضافه کنید.",
                    tone = BannerTone.WARN,
                )
            }
            books.forEach { book ->
                val matchingLessons = book.chapters.flatMap { ch -> ch.lessons.map { ch to it } }
                    .filter { (_, lesson) ->
                        query.isBlank() ||
                            lesson.title.contains(query, true) ||
                            lesson.summary.contains(query, true) ||
                            book.title.contains(query, true)
                    }
                val visible = if (query.isBlank()) book.chapters else book.chapters.map { ch ->
                    ch.copy(lessons = ch.lessons.filter { l ->
                        l.title.contains(query, true) || l.summary.contains(query, true)
                    })
                }.filter { it.lessons.isNotEmpty() }
                if (visible.isEmpty() && query.isNotBlank()) return@forEach

                item(key = "book-${book.id}") {
                    BookCard(
                        book = book,
                        expanded = expanded == book.id,
                        lessonCount = matchingLessons.size,
                        downloaded = book.id in downloaded,
                        onToggle = { expanded = if (expanded == book.id) null else book.id },
                    )
                }
                if (expanded == book.id) {
                    if (container.catalog.originalPdf(book.id) != null) {
                        item(key = "pdf-${book.id}") {
                            TextButton(onClick = { openPdf = book.id }) { Text("مشاهدهٔ PDF کامل") }
                        }
                    }
                    visible.forEach { chapter ->
                        item(key = "chapter-${chapter.id}") {
                            Text(
                                chapter.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 12.dp, bottom = 4.dp),
                            )
                        }
                        items(chapter.lessons, key = { it.id }) { lesson ->
                            LessonRow(lesson = lesson, onClick = { onOpenLesson(book.id, lesson.id) })
                        }
                    }
                }
            }
        }
    }
    openPdf?.let { id -> container.catalog.originalPdf(id)?.let { OriginalBookDialog(it) { openPdf = null } } }
}

@Composable
private fun BookCard(
    book: Book,
    expanded: Boolean,
    lessonCount: Int,
    downloaded: Boolean,
    onToggle: () -> Unit,
) {
    val accent = Color(book.color.toInt())
    ElevatedCardContainer(modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp), onClick = onToggle) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(bookIcon(book.icon), contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(book.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pill(book.subject, color = accent, filled = true)
                    Pill("پایهٔ ${book.grade}", color = Teal)
                    if (!book.verified) Pill("نمونه", color = Amber, filled = true)
                    if (downloaded) Pill("دانلود‌شده", color = Teal, filled = true)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "${lessonCount} درس",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LessonRow(lesson: Lesson, onClick: () -> Unit) {
    ElevatedCardContainer(modifier = Modifier.padding(start = 36.dp, end = 20.dp, top = 3.dp, bottom = 3.dp), onClick = onClick) {
        Row(modifier = Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Teal.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = Teal, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(lesson.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text(
                    lesson.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun LessonDetailScreen(
    container: AppContainer,
    bookId: String,
    lessonId: String,
    onBack: () -> Unit,
    onCreateVideo: () -> Unit,
) {
    val book = remember(bookId) { container.catalog.findBook(bookId) }
    val lesson = remember(bookId, lessonId) { container.catalog.findLesson(bookId, lessonId) }

    if (book == null || lesson == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader("درس پیدا نشد", onBack = onBack)
            InfoBanner(
                modifier = Modifier.padding(20.dp),
                text = "این درس در فهرست نمونه وجود ندارد.",
                tone = BannerTone.WARN,
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 26.dp),
    ) {
        ScreenHeader(
            title = lesson.title,
            subtitle = "${book.title} • ${lesson.pageRange}",
            onBack = onBack,
        )

        SampleArt(lesson = lesson)

        SectionHeader("چکیدهٔ درس")
        Text(
            lesson.summary,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        SectionHeader("هدف‌های یادگیری")
        lesson.objectives.forEachIndexed { index, item ->
            NumberedItem(index + 1, item, Teal)
        }

        SectionHeader("مفهوم‌های کلیدی")
        lesson.concepts.forEach { concept ->
            CheckItem(concept, Teal)
        }

        if (lesson.misconceptions.isNotEmpty()) {
            SectionHeader("اشتباه‌های رایج")
            lesson.misconceptions.forEach { item ->
                CheckItem(item, Amber, negative = true)
            }
        }

        if (lesson.examples.isNotEmpty()) {
            SectionHeader("مثال‌های پیشنهادی")
            lesson.examples.forEachIndexed { index, item ->
                NumberedItem(index + 1, item, Amber)
            }
        }

        if (lesson.contentBlocks.isNotEmpty()) {
            SectionHeader("متن نمونهٔ درس", subtitle = "برچسب «نمونه» دارد؛ متن رسمی کتاب نیست")
            lesson.contentBlocks.forEach { block ->
                ElevatedCardContainer(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Pill(block.type, color = Teal, filled = true)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "صفحهٔ ${block.page}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(block.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        if (lesson.quiz.isNotEmpty()) {
            SectionHeader("سؤال‌های ارزشیابی نمونه")
            lesson.quiz.forEachIndexed { index, quiz ->
                ElevatedCardContainer(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "${index + 1}. ${quiz.question}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(6.dp))
                        quiz.options.forEachIndexed { optionIndex, option ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (optionIndex == quiz.answerIndex) Icons.Filled.Check else Icons.Filled.Close,
                                    contentDescription = null,
                                    tint = if (optionIndex == quiz.answerIndex) Teal else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(option, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (quiz.explanation.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "پاسخ: ${quiz.explanation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onCreateVideo,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(52.dp),
        ) {
            Icon(Icons.Filled.Create, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("ساخت ویدیو از این درس", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SampleArt(lesson: Lesson) {
    val res = when (lesson.visualHint.name) {
        "RATIO", "FRACTION" -> ir.darsnegar.ai.R.drawable.sample_math_ratio
        "EYE" -> ir.darsnegar.ai.R.drawable.sample_eye
        else -> null
    } ?: return
    Image(
        painter = painterResource(res),
        contentDescription = null,
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp)),
        contentScale = ContentScale.Crop,
    )
    Text(
        "قاب نمونه از ویدیوی الهام‌بخش پروژه • طراح: خانم رواجی اصل",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp),
    )
}

@Composable
private fun NumberedItem(number: Int, text: String, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier.size(26.dp).clip(RoundedCornerShape(9.dp)).background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Text("$number", style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun CheckItem(text: String, accent: Color, negative: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            if (negative) Icons.Filled.Close else Icons.Filled.Check,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(19.dp).padding(top = 1.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}
