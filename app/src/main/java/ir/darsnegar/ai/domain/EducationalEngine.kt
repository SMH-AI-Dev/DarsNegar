package ir.darsnegar.ai.domain

import ir.darsnegar.ai.core.estimateNarrationSeconds
import ir.darsnegar.ai.data.model.AnimationStyle
import ir.darsnegar.ai.data.model.Book
import ir.darsnegar.ai.data.model.ContentBlock
import ir.darsnegar.ai.data.model.Lesson
import ir.darsnegar.ai.data.model.QuizItem
import ir.darsnegar.ai.data.model.Scene
import ir.darsnegar.ai.data.model.ScriptPlan
import ir.darsnegar.ai.data.model.VisualKind
import java.util.UUID

/**
 * Offline educational analysis + script engine.
 *
 * The engine uses pedagogically structured lesson metadata (objectives,
 * concepts, misconceptions, examples and a visual hint) to produce an
 * editable storyboard. It is real, deterministic processing - not a mocked
 * network response. Cloud LLMs can later replace it through the same output
 * contract; the UI labels the engine honestly.
 */
class EducationalEngine {

    fun analyze(
        book: Book,
        lesson: Lesson,
        selectedBlocks: List<ContentBlock>,
        teacherNote: String = "",
        style: AnimationStyle = AnimationStyle.FLAT,
    ): ScriptPlan {
        val blocks = selectedBlocks.ifEmpty { lesson.contentBlocks.take(2) }
        val excerpt = blocks.joinToString("\n\n") { it.text }.trim()
        val objective = lesson.objectives.firstOrNull() ?: lesson.summary
        val visuals = mutableListOf<String>()

        val scenes = mutableListOf<Scene>()

        scenes += Scene(
            id = newId(),
            title = "شروع درس",
            narration = "سلام بچه‌ها! امروز در درس «${lesson.title}» از کتاب ${book.title} با هم یاد می‌گیریم که $objective. " +
                "آماده‌اید با یک ویدیوی کوتاه و جذاب شروع کنیم؟",
            bullets = listOf(book.title, lesson.title),
            visual = VisualKind.TITLE,
            durationSec = 6.5f,
        )

        if (excerpt.isNotBlank()) {
            scenes += Scene(
                id = newId(),
                title = "متن کتاب",
                narration = "اول متن کتاب را با دقت می‌خوانیم: ${cleanForSpeech(excerpt)}",
                bullets = blocks.map { it.text.take(72) },
                visual = VisualKind.CONCEPT,
                originalText = excerpt,
                isOriginal = true,
                durationSec = estimateNarrationSeconds(excerpt).coerceIn(5f, 18f),
            )
            visuals += "نمایش متن اصلی کتاب در کارت جداگانه تا از توضیح تولیدشده متمایز بماند."
        }

        val conceptNarration = buildConceptNarration(lesson)
        scenes += Scene(
            id = newId(),
            title = "توضیح مفهوم",
            narration = conceptNarration,
            bullets = lesson.concepts.take(4),
            visual = VisualKind.STEPS,
            durationSec = estimateNarrationSeconds(conceptNarration),
        )
        visuals += "نمایش گام‌به‌گام مفهوم با کارت‌های متحرک و شماره‌گذاری."

        val visualScene = buildVisualScene(lesson)
        if (visualScene != null) {
            scenes += visualScene
            visuals += "بازنمایی دیداری متناسب با ${lesson.visualHint.name}: استفاده از شکل و حرکت برای درک بهتر."
        }

        if (lesson.examples.isNotEmpty()) {
            val exampleNarration = buildString {
                append("بیایید با یک مثال از زندگی روزمره بهتر یاد بگیریم. ")
                append(lesson.examples.first())
                lesson.examples.drop(1).forEach { append(" مثال دیگر: $it") }
                append(" حالا خودت می‌توانی یک مثال مشابه بگویی؟")
            }
            scenes += Scene(
                id = newId(),
                title = "مثال روزمره",
                narration = exampleNarration,
                bullets = lesson.examples.take(3),
                visual = if (lesson.visualHint == VisualKind.EYE) VisualKind.EYE else VisualKind.GENERIC,
                durationSec = estimateNarrationSeconds(exampleNarration),
            )
            visuals += "مثال روزمره همراه با تصویرسازی ساده و پرسش تعاملی."
        }

        if (lesson.misconceptions.isNotEmpty()) {
            val mis = lesson.misconceptions.first()
            val narration = "یک نکتهٔ مهم: بعضی‌ها فکر می‌کنند $mis اما این درست نیست. " +
                "بگذارید با یک مثال ساده تفاوت را ببینیم و درست را یاد بگیریم."
            scenes += Scene(
                id = newId(),
                title = "اشتباه رایج",
                narration = narration,
                bullets = listOf("باور نادرست: $mis", "بررسی درست با مثال"),
                visual = VisualKind.CONCEPT,
                durationSec = estimateNarrationSeconds(narration),
            )
            visuals += "تیتر «اشتباه رایج» و اصلاح آن با رنگ متفاوت."
        }

        val question = lesson.quiz.firstOrNull()
        val summaryNarration = buildString {
            append("خلاصهٔ امروز: ")
            append(lesson.objectives.joinToString("، "))
            append(". ")
            if (question != null) {
                append("حالا یک سؤال: ${question.question} ")
                append("کمی فکر کن و پاسخ بده.")
            } else {
                append("حالا تو با زبان خودت توضیح بده که چه یاد گرفتی.")
            }
            if (teacherNote.isNotBlank()) {
                append(" یادداشت معلم: $teacherNote")
            }
            append(" خداحافظ بچه‌ها!")
        }
        scenes += Scene(
            id = newId(),
            title = "جمع‌بندی و پرسش",
            narration = summaryNarration,
            bullets = lesson.objectives.take(3) + listOfNotNull(question?.question),
            visual = VisualKind.SUMMARY,
            durationSec = estimateNarrationSeconds(summaryNarration),
        )
        visuals += "جمع‌بندی، سؤال پایانی و دعوت به پاسخ‌گویی."

        return ScriptPlan(
            objectives = lesson.objectives,
            concepts = lesson.concepts,
            misconceptions = lesson.misconceptions,
            visualIdeas = visuals.distinct(),
            reviewQuestions = lesson.quiz.map { it.question } + "خودت یک مثال از درس امروز بگو.",
            scenes = scenes,
            sourceExcerpt = excerpt,
            engineNote = "تحلیل با موتور آموزشی محلی درس‌نگار انجام شد. این نسخه بدون کلید یا سرویس ابری کار می‌کند و " +
                "متن تولیدشده در بخش «متن و سناریو» قابل ویرایش و تأیید معلم است.",
        )
    }

    private fun buildConceptNarration(lesson: Lesson): String {
        val concepts = lesson.concepts.take(3)
        return buildString {
            append("حالا برویم سراغ اصل مطلب. ")
            if (concepts.isNotEmpty()) {
                append("سه نکتهٔ کلیدی این درس را با هم مرور می‌کنیم. ")
                concepts.forEachIndexed { index, concept ->
                    append("نکتهٔ ${persianOrdinal(index + 1)}: $concept. ")
                }
            } else {
                append(lesson.summary)
            }
            append("حواست باشد که فقط حفظ نکنی؛ سعی کن ارتباط بین نکته‌ها را بفهمی.")
        }
    }

    private fun buildVisualScene(lesson: Lesson): Scene? {
        val hint = lesson.visualHint
        val (title, narration, visual) = when (hint) {
            VisualKind.FRACTION -> Triple(
                "کسر را ببین",
                "وقتی یک شکل کامل را به قسمت‌های مساوی تقسیم می‌کنیم، هر قسمت یک کسر از کل است. " +
                    "مثلاً اگر یک دایره را به چهار قسمت مساوی تقسیم کنیم و یکی را رنگ کنیم، یک‌چهارم را نشان داده‌ایم. " +
                    "صورت کسر تعداد قسمت‌های انتخاب‌شده و مخرج تعداد کل قسمت‌های مساوی است.",
                VisualKind.FRACTION,
            )
            VisualKind.RATIO -> Triple(
                "نسبت و کسر چه تفاوتی دارند؟",
                "نسبت دو کمیت را با هم مقایسه می‌کند، در حالی که کسر بخشی از یک کل را نشان می‌دهد. " +
                    "برای نسبت دو عدد را جدا از هم می‌نویسیم و واحد نداریم؛ اما کسر به یک کل واحد اشاره می‌کند. " +
                    "مثلاً در یک بازی، ده پرتاب موفق در برابر پنج پرتاب موفق یعنی نسبت دو به یک.",
                VisualKind.RATIO,
            )
            VisualKind.EYE -> Triple(
                "بخش‌های اصلی چشم",
                "نور از قرنیه و مردمک وارد چشم می‌شود، از عدسی می‌گذرد و روی شبکیه می‌افتد. " +
                    "سلول‌های شبکیه نور را به پیام عصبی تبدیل می‌کنند و این پیام از طریق عصب بینایی به مغز می‌رسد. " +
                    "مغز ما این پیام را به تصویری که می‌بینیم تبدیل می‌کند.",
                VisualKind.EYE,
            )
            VisualKind.NUMBER_LINE -> Triple(
                "روی محور اعداد",
                "محور اعداد به ما کمک می‌کند بزرگی و ترتیب عددها را ببینیم. " +
                    "هرچه به سمت راست برویم عددها بزرگ‌تر می‌شوند و هرچه به سمت چپ برویم کوچک‌تر. " +
                    "می‌توانیم کسرها و عددهای اعشاری را هم روی همین محور نشان دهیم.",
                VisualKind.NUMBER_LINE,
            )
            VisualKind.VOCAB -> Triple(
                "واژه‌های کلیدی",
                "چند واژهٔ مهم این درس را با معنی ساده کنار هم می‌بینیم. " +
                    "واژه‌ها را بلند بخوان و برای هرکدام یک جملهٔ کوتاه بساز؛ این کار یادگیری را ماندگارتر می‌کند.",
                VisualKind.VOCAB,
            )
            VisualKind.SUMMARY, VisualKind.TITLE -> null
            else -> Triple(
                "تصویر ذهنی درس",
                "برای اینکه مفهوم بهتر در ذهن بماند، آن را به یک تصویر ساده تبدیل می‌کنیم. " +
                    "به اجزای تصویر نگاه کن و بگو هر بخش چه ارتباطی با موضوع درس دارد.",
                VisualKind.CONCEPT,
            )
        } ?: return null
        return Scene(
            id = newId(),
            title = title,
            narration = narration,
            bullets = lesson.concepts.take(3).ifEmpty { listOf(lesson.summary) },
            visual = visual,
            durationSec = estimateNarrationSeconds(narration),
        )
    }

    private fun cleanForSpeech(text: String): String = text
        .replace(Regex("\\s+"), " ")
        .replace("‌", " ")
        .trim()

    private fun persianOrdinal(n: Int): String = when (n) {
        1 -> "اول"
        2 -> "دوم"
        3 -> "سوم"
        4 -> "چهارم"
        else -> n.toString()
    }

    fun newId(): String = UUID.randomUUID().toString()

    fun buildAssessment(lesson: Lesson, plan: ScriptPlan): List<AssessmentItem> {
        val items = mutableListOf<AssessmentItem>()
        lesson.quiz.forEach { q ->
            items += generateQuestion(lesson, q)
        }
        if (items.none { it.kind == "short_answer" }) {
            plan.objectives.take(2).forEach { objective ->
                items += AssessmentItem(
                    id = newId(),
                    kind = "short_answer",
                    question = "با زبان خودت توضیح بده: $objective",
                    options = emptyList(),
                    answerIndex = 0,
                    explanation = "پاسخ باید مفهوم درس را با جمله‌های خود دانش‌آموز بیان کند.",
                    approved = false,
                )
            }
        }
        plan.concepts.take(3).forEach { concept ->
            items += AssessmentItem(
                id = newId(),
                kind = "flashcard",
                question = concept,
                options = emptyList(),
                answerIndex = 0,
                explanation = "کارت مرور سریع برای تثبیت مفهوم",
                approved = false,
            )
        }
        return items
    }

    private fun generateQuestion(lesson: Lesson, q: QuizItem): AssessmentItem = AssessmentItem(
        id = newId(),
        kind = q.kind,
        question = q.question,
        options = q.options,
        answerIndex = q.answerIndex,
        explanation = q.explanation,
        approved = false,
    )
}

data class AssessmentItem(
    val id: String,
    val kind: String,
    val question: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanation: String,
    val approved: Boolean,
)
