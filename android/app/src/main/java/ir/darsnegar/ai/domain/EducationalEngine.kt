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
        variation: VariationProfile? = null,
        teacherName: String = "",
    ): ScriptPlan {
        val blocks = selectedBlocks.ifEmpty { lesson.contentBlocks.take(2) }
        val excerpt = blocks.joinToString("\n\n") { it.text }.trim()
        val objective = lesson.objectives.firstOrNull() ?: lesson.summary
        val visuals = mutableListOf<String>()
        val director = variation ?: VariationEngine.build(
            seed = lesson.id.hashCode().toLong(),
            lessonKey = lesson.id,
            lessonTitle = lesson.title,
            teacherName = teacherName,
        )

        val scenes = mutableListOf<Scene>()
        fun appendScene(scene: Scene, sectionKey: String, idea: String) {
            val index = scenes.size
            scenes += scene.copy(
                sceneStyle = director.styleFor(index),
                transition = director.transitionFor(index),
                template = sectionKey,
            )
            visuals += idea
        }

        // 1) Opening hook — always different per variation profile.
        appendScene(
            Scene(
                id = newId(),
                title = "شروع درس",
                narration = director.greeting,
                bullets = listOf(book.title, lesson.title),
                visual = VisualKind.TITLE,
                durationSec = 6.5f,
            ),
            sectionKey = "hook",
            idea = "قلاب شروع متنوع؛ هر ویدیو با جملهٔ آغازین متفاوت باز می‌شود.",
        )

        // 2) Ordered middle sections chosen by the variation director.
        for (section in director.structure) {
            when (section) {
                "source" -> if (excerpt.isNotBlank()) {
                    appendScene(
                        Scene(
                            id = newId(),
                            title = "متن کتاب",
                            narration = "اول متن کتاب را با دقت می‌خوانیم: ${cleanForSpeech(excerpt)}",
                            bullets = blocks.map { it.text.take(72) },
                            visual = VisualKind.CONCEPT,
                            originalText = excerpt,
                            isOriginal = true,
                            durationSec = estimateNarrationSeconds(excerpt).coerceIn(5f, 18f),
                        ),
                        sectionKey = "source",
                        idea = "نمایش متن اصلی کتاب در کارت جداگانه تا از توضیح تولیدشده متمایز بماند.",
                    )
                }

                "concept" -> {
                    val narration = buildConceptNarration(lesson, director)
                    appendScene(
                        Scene(
                            id = newId(),
                            title = "توضیح مفهوم",
                            narration = narration,
                            bullets = lesson.concepts.take(4),
                            visual = VisualKind.STEPS,
                            durationSec = estimateNarrationSeconds(narration),
                        ),
                        sectionKey = "concept",
                        idea = "نمایش گام‌به‌گام مفهوم با کارت‌های متحرک و شماره‌گذاری.",
                    )
                }

                "visual" -> buildVisualScene(lesson)?.let { scene ->
                    appendScene(
                        scene,
                        sectionKey = "visual",
                        idea = "بازنمایی دیداری متناسب با ${lesson.visualHint.name}: استفاده از شکل و حرکت برای درک بهتر.",
                    )
                }

                "example" -> if (lesson.examples.isNotEmpty()) {
                    val examples = lesson.examples.shuffled(kotlin.random.Random(director.seed))
                    val narration = buildString {
                        append(director.analogyLead)
                        append(" ")
                        append(examples.first())
                        examples.drop(1).take(2).forEachIndexed { i, item ->
                            append(if (i == 0) " یک مثال دیگر: " else " و همچنین: ")
                            append(item)
                        }
                        append(" حالا خودت می‌توانی یک مثال مشابه بگویی؟")
                    }
                    appendScene(
                        Scene(
                            id = newId(),
                            title = "مثال روزمره",
                            narration = narration,
                            bullets = examples.take(3),
                            visual = if (lesson.visualHint == VisualKind.EYE) VisualKind.EYE else VisualKind.GENERIC,
                            durationSec = estimateNarrationSeconds(narration),
                        ),
                        sectionKey = "example",
                        idea = "مثال روزمره همراه با تصویرسازی ساده و پرسش تعاملی.",
                    )
                }

                "misconception" -> if (lesson.misconceptions.isNotEmpty()) {
                    val mis = lesson.misconceptions.first()
                    val narration = "یک نکتهٔ مهم: بعضی‌ها فکر می‌کنند $mis اما این درست نیست. " +
                        "بگذارید با یک مثال ساده تفاوت را ببینیم و درست را یاد بگیریم."
                    appendScene(
                        Scene(
                            id = newId(),
                            title = "اشتباه رایج",
                            narration = narration,
                            bullets = listOf("باور نادرست: $mis", "بررسی درست با مثال"),
                            visual = VisualKind.CONCEPT,
                            durationSec = estimateNarrationSeconds(narration),
                        ),
                        sectionKey = "misconception",
                        idea = "تیتر «اشتباه رایج» و اصلاح آن با رنگ متفاوت.",
                    )
                }

                "application" -> {
                    val applicationText = lesson.examples.drop(1).firstOrNull()
                        ?: lesson.concepts.drop(2).firstOrNull()
                        ?: lesson.summary
                    val narration = "حالا ببینیم این درس کجای زندگی ما به کار می‌آید. " +
                        "$applicationText " +
                        "وقتی این مفهوم را در موقعیت واقعی تشخیص بدهی، یادگیری‌ات عمیق‌تر می‌شود."
                    appendScene(
                        Scene(
                            id = newId(),
                            title = "کاربرد در زندگی",
                            narration = narration,
                            bullets = listOf("موقعیت واقعی", applicationText.take(70)),
                            visual = VisualKind.DIAGRAM,
                            durationSec = estimateNarrationSeconds(narration),
                        ),
                        sectionKey = "application",
                        idea = "نمودار ساده از کاربرد مفهوم در موقعیت واقعی.",
                    )
                }

                "question" -> {
                    val quiz = lesson.quiz.firstOrNull()
                    val narration = buildString {
                        append(director.questionLead)
                        append(" ")
                        if (quiz != null) {
                            append(quiz.question)
                            append(" ")
                        } else {
                            append("به نظرت مهم‌ترین نکتهٔ این درس چه بود؟ ")
                        }
                        append("چند ثانیه فکر کن؛ جواب را در ادامه با هم بررسی می‌کنیم.")
                    }
                    appendScene(
                        Scene(
                            id = newId(),
                            title = "ایست فکری",
                            narration = narration,
                            bullets = listOfNotNull(quiz?.question),
                            visual = VisualKind.SUMMARY,
                            durationSec = estimateNarrationSeconds(narration).coerceAtMost(16f),
                        ),
                        sectionKey = "question",
                        idea = "توقف کوتاه برای فکر کردن و مشارکت دانش‌آموز.",
                    )
                }
            }
        }

        // 3) Closing summary with a varied lead and call to action.
        val question = lesson.quiz.lastOrNull()
        val summaryNarration = buildString {
            append(director.summaryLead)
            append(" ")
            append(lesson.objectives.joinToString("، "))
            append(". ")
            if (question != null) {
                append("یک سؤال برای مرور: ${question.question} ")
                append("کمی فکر کن و پاسخ بده. ")
            } else {
                append("حالا تو با زبان خودت توضیح بده که چه یاد گرفتی. ")
            }
            if (teacherNote.isNotBlank()) {
                append("یادداشت معلم: $teacherNote ")
            }
            append(directorClosing(director))
        }
        appendScene(
            Scene(
                id = newId(),
                title = "جمع‌بندی و پرسش",
                narration = summaryNarration,
                bullets = lesson.objectives.take(3) + listOfNotNull(question?.question),
                visual = VisualKind.SUMMARY,
                durationSec = estimateNarrationSeconds(summaryNarration),
            ),
            sectionKey = "summary",
            idea = "جمع‌بندی، سؤال پایانی و دعوت به پاسخ‌گویی.",
        )

        return ScriptPlan(
            objectives = lesson.objectives,
            concepts = lesson.concepts,
            misconceptions = lesson.misconceptions,
            visualIdeas = visuals.distinct(),
            reviewQuestions = lesson.quiz.map { it.question } + "خودت یک مثال از درس امروز بگو.",
            scenes = scenes,
            sourceExcerpt = excerpt,
            engineNote = "تحلیل با موتور آموزشی محلی درس‌نگار انجام شد. امضای تنوع این ویدیو: ${director.signature}. " +
                "هر پروژه با قلاب آغازین، ترتیب بخش‌ها، سبک صحنه و گذار متفاوت ساخته می‌شود تا دو ویدیو شبیه هم نباشند. " +
                "این نسخه بدون کلید یا سرویس ابری کار می‌کند و متن تولیدشده در بخش «متن و سناریو» قابل ویرایش و تأیید معلم است.",
        )
    }

    /**
     * Builds a storyboard directly from text the teacher entered herself.
     * The teacher's words are kept verbatim as scene narration (and marked
     * original); the engine only adds a varied opening, closing, per-scene
     * style/transition/visual rotation and editable chunking.
     */
    fun fromTeacherText(
        rawText: String,
        title: String,
        teacherName: String = "",
        variation: VariationProfile,
    ): ScriptPlan {
        val chunks = splitTeacherText(rawText)
        require(chunks.isNotEmpty()) { "متنی وارد نشده است." }
        val displayTitle = title.trim().ifBlank { chunks.first().take(40) }
        val visualPool = listOf(
            VisualKind.CONCEPT, VisualKind.STEPS, VisualKind.DIAGRAM,
            VisualKind.GENERIC, VisualKind.VOCAB, VisualKind.SUMMARY,
        ).shuffled(kotlin.random.Random(variation.seed))
        val scenes = mutableListOf<Scene>()
        val visuals = mutableListOf<String>()

        fun add(scene: Scene, idea: String) {
            val index = scenes.size
            scenes += scene.copy(
                sceneStyle = variation.styleFor(index),
                transition = variation.transitionFor(index),
            )
            visuals += idea
        }

        add(
            Scene(
                id = newId(), title = "شروع", narration = variation.greeting,
                bullets = listOf(displayTitle), visual = VisualKind.TITLE, durationSec = 6.5f,
            ),
            "قلاب آغازین متفاوت برای هر ساخت",
        )
        chunks.forEachIndexed { i, chunk ->
            val sentences = chunk.split(Regex("(?<=[.؟!?])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
            add(
                Scene(
                    id = newId(),
                    title = "بخش ${i + 1} از ${chunks.size}",
                    narration = chunk,
                    bullets = sentences.take(3).map { it.take(72) },
                    visual = visualPool[i % visualPool.size],
                    originalText = chunk,
                    isOriginal = true,
                    durationSec = estimateNarrationSeconds(chunk).coerceIn(5f, 30f),
                ),
                "متن معلم، کلمه‌به‌کلمه، در صحنهٔ خودش",
            )
        }
        val closing = buildString {
            append(variation.summaryLead)
            append(" متن درس را با هم خواندیم و نکته‌های اصلی را دیدیم. حالا تو با زبان خودت توضیح بده که چه یاد گرفتی. ")
            append(directorClosing(variation))
        }
        add(
            Scene(
                id = newId(), title = "جمع‌بندی", narration = closing,
                bullets = chunks.map { it.take(48) }.take(3),
                visual = VisualKind.SUMMARY, durationSec = estimateNarrationSeconds(closing),
            ),
            "جمع‌بندی و دعوت به بازگوکردن درس",
        )
        return ScriptPlan(
            objectives = listOf(displayTitle),
            concepts = chunks.map { it.take(60) },
            visualIdeas = visuals.distinct(),
            reviewQuestions = listOf("متن درس را با زبان خودت بازگو کن."),
            scenes = scenes,
            sourceExcerpt = rawText.trim(),
            engineNote = "این سناریو از متن واردشده توسط معلم ساخته شده است. امضای تنوع این ویدیو: ${variation.signature}. " +
                "هر بار ساخت، قلاب آغازین، سبک و گذار صحنه‌ها و نوع تصویر متفاوت است. متن معلم دست‌نخورده در صحنه‌ها مانده و همهٔ بخش‌ها در ویرایشگر قابل تغییرند.",
        )
    }

    /** Splits free text into speakable chunks at paragraph/sentence boundaries. */
    fun splitTeacherText(rawText: String): List<String> {
        val paragraphs = rawText.split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }
        val chunks = mutableListOf<String>()
        for (paragraph in paragraphs) {
            if (paragraph.length <= 280) {
                chunks += paragraph.replace(Regex("\\s+"), " ")
                continue
            }
            val sentences = paragraph.split(Regex("(?<=[.؟!?؛])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
            val current = StringBuilder()
            for (sentence in sentences) {
                if (current.isNotEmpty() && current.length + sentence.length > 280) {
                    chunks += current.toString().trim()
                    current.clear()
                }
                current.append(sentence).append(" ")
            }
            if (current.isNotBlank()) chunks += current.toString().trim()
        }
        return chunks.map { it.trim() }.filter { it.isNotEmpty() }
    }

    private fun directorClosing(director: VariationProfile): String = listOf(
        "خداحافظ بچه‌ها! یادتان باشد امروز چه چیزی یاد گرفتید و آن را برای یک نفر تعریف کنید.",
        "کلاس امروز تمام شد. حالا نوبت شماست: درس را با جمله‌های خودتان برای یک دوست توضیح بدهید.",
        "ممنون که همراه بودید. یک کار کوچک برای بعد از کلاس: یک مثال تازه از این درس در خانه پیدا کنید.",
        "پایان درس امروز. اگر جایی برایتان مبهم ماند، برگردید و صحنهٔ مربوط را دوباره ببینید.",
        "خب، امروز چه یاد گرفتیم؟ همین را با صدای بلند برای خودتان تکرار کنید؛ تکرار، یادگیری را محکم می‌کند.",
        "درس امروز را تمام می‌کنیم، اما یادگیری ادامه دارد. فردا با یک مثال تازه برمی‌گردیم.",
    )[director.closingIndex % 6]

    private fun buildConceptNarration(lesson: Lesson, director: VariationProfile? = null): String {
        val concepts = lesson.concepts.take(3)
        val ordinalShift = ((director?.seed ?: 0L) % 3).toInt().coerceAtLeast(0)
        return buildString {
            append(
                listOf(
                    "حالا برویم سراغ اصل مطلب. ",
                    "وقت آن است که نکته‌های اصلی را جدا کنیم. ",
                    "بیایید لایه‌به‌لایه این مفهوم را باز کنیم. ",
                )[(ordinalShift) % 3]
            )
            if (concepts.isNotEmpty()) {
                append("سه نکتهٔ کلیدی این درس را با هم مرور می‌کنیم. ")
                concepts.forEachIndexed { index, concept ->
                    append("نکتهٔ ${persianOrdinal(index + 1)}: $concept. ")
                }
            } else {
                append(lesson.summary)
            }
            append(
                listOf(
                    "حواست باشد که فقط حفظ نکنی؛ سعی کن ارتباط بین نکته‌ها را بفهمی.",
                    "اگر یکی از این نکته‌ها را نفهمیدی، همان را دوباره ببین؛ یادگیری قدم‌به‌قدم است.",
                    "حالا این نکته‌ها را در ذهن به هم وصل کن تا تصویر کامل درس ساخته شود.",
                )[(ordinalShift + concepts.size) % 3]
            )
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
