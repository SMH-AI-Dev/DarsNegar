package ir.darsnegar.ai.domain

import ir.darsnegar.ai.data.model.AnimationStyle
import kotlin.random.Random

/**
 * Deterministic "never-the-same-twice" director for lesson videos.
 *
 * Every generated project receives a [VariationProfile] built from a seed.
 * The profile changes the opening hook, the pedagogical order of the middle
 * sections, the per-scene visual style rotation, the transitions and the
 * closing call-to-action. When the previous signature is supplied the engine
 * re-rolls until it differs, so two consecutive videos can never share the
 * same rhythm even for the same lesson.
 */
data class VariationProfile(
    val seed: Long,
    val hookIndex: Int,
    val closingIndex: Int,
    val structure: List<String>,
    val styles: List<AnimationStyle>,
    val transitions: List<String>,
    val signature: String,
    val greeting: String,
    val analogyLead: String,
    val questionLead: String,
    val summaryLead: String,
) {
    fun styleFor(sceneIndex: Int): AnimationStyle =
        styles[sceneIndex % styles.size]

    fun transitionFor(sceneIndex: Int): String =
        transitions[sceneIndex % transitions.size]
}

object VariationEngine {

    /** Middle-section keys understood by [EducationalEngine]. */
    val sectionKeys = listOf(
        "source", "concept", "visual", "example", "misconception", "application", "question",
    )

    private val hooks = listOf(
        "سلام بچه‌ها! امروز می‌خواهیم با هم یک سفر کوتاه به دنیای «{lesson}» داشته باشیم.",
        "به درس تازه خوش آمدید! موضوع امروز «{lesson}» است و قرار است چیزهایی را ببینیم که تا حالا فقط در کتاب خوانده‌ایم.",
        "آماده‌اید؟ امروز دربارهٔ «{lesson}» یک کشف کوچک انجام می‌دهیم و با هم به جواب می‌رسیم.",
        "بچه‌ها، یک سؤال: تا حالا فکر کرده‌اید «{lesson}» چطور به زندگی روزمرهٔ ما مربوط می‌شود؟ امروز همین را کشف می‌کنیم.",
        "سلام! امروز می‌خواهیم «{lesson}» را نه با حفظ کردن، بلکه با دیدن، شنیدن و مثال زدن یاد بگیریم.",
        "خوش آمدید به کلاس امروز! قرار است «{lesson}» را مثل یک داستان کوتاه، قدم به قدم بفهمیم.",
        "وقت یادگیری است! امروز «{lesson}» را با هم بررسی می‌کنیم و در پایان، خودتان می‌توانید آن را توضیح بدهید.",
        "یک ماجراجویی تازه شروع می‌شود: امروز به سراغ «{lesson}» می‌رویم و هر نکته را با یک تصویر روشن می‌کنیم.",
    )

    private val closings = listOf(
        "خداحافظ بچه‌ها! یادتان باشد امروز چه چیزی یاد گرفتید و آن را برای یک نفر تعریف کنید.",
        "کلاس امروز تمام شد. حالا نوبت شماست: درس را با جمله‌های خودتان برای یک دوست توضیح بدهید.",
        "ممنون که همراه بودید. یک کار کوچک برای بعد از کلاس: یک مثال تازه از این درس در خانه پیدا کنید.",
        "پایان درس امروز. اگر جایی برایتان مبهم ماند، برگردید و صحنهٔ مربوط را دوباره ببینید.",
        "خب، امروز چه یاد گرفتیم؟ همین را با صدای بلند برای خودتان تکرار کنید؛ تکرار، یادگیری را محکم می‌کند.",
        "درس امروز را تمام می‌کنیم، اما یادگیری ادامه دارد. فردا با یک مثال تازه برمی‌گردیم.",
    )

    private val summaryLeads = listOf(
        "بیایید جمع‌بندی کنیم:",
        "حالا سه نکتهٔ اصلی امروز را مرور می‌کنیم:",
        "قبل از خداحافظی، یک مرور سریع داشته باشیم:",
        "برای اینکه یادگیری تثبیت شود، خلاصهٔ درس را با هم می‌خوانیم:",
        "خلاصهٔ امروز در چند جمله:",
    )

    private val analogyLeads = listOf(
        "برای اینکه این مفهوم را بهتر بفهمیم، یک مثال از زندگی روزمره کمک می‌گیریم.",
        "بیایید این مفهوم را به یک چیز آشنا در خانه یا مدرسه تشبیه کنیم.",
        "گاهی یک تصویر ساده بهتر از ده جمله توضیح می‌دهد؛ پس با یک مثال شروع می‌کنیم.",
        "حالا این مفهوم را روی یک موقعیت واقعی امتحان می‌کنیم.",
        "بگذارید با یک مقایسهٔ ساده روشن کنیم که این مفهوم در عمل چه معنایی دارد.",
    )

    private val questionLeads = listOf(
        "قبل از شروع، یک سؤال کوتاه:",
        "یک لحظه فکر کنید:",
        "به نظر شما چه اتفاقی می‌افتد اگر…",
        "حدس بزنید:",
        "یک چالش کوچک برای شروع:",
    )

    private val allStyles = AnimationStyle.entries.toList()

    private val transitionPool = listOf("fade", "slide", "zoom", "wipe", "rotate", "blur")

    /**
     * Builds a fresh profile. [avoidSignature] is the previous project's
     * signature; the engine retries up to 24 times to guarantee a different
     * result. [teacherName] is optional and is woven into the greeting.
     */
    fun build(
        seed: Long,
        lessonKey: String,
        lessonTitle: String = "",
        teacherName: String = "",
        avoidSignature: String? = null,
    ): VariationProfile {
        var profile: VariationProfile? = null
        for (attempt in 0 until 24) {
            val mixed = seed + attempt * 7_919L + lessonKey.hashCode().toLong() * 31L
            val candidate = buildOnce(mixed, lessonTitle, teacherName)
            profile = candidate
            if (avoidSignature == null || candidate.signature != avoidSignature) break
        }
        return profile ?: buildOnce(seed, lessonTitle, teacherName)
    }

    private fun buildOnce(seed: Long, lessonTitle: String, teacherName: String): VariationProfile {
        val rng = Random(seed)
        val lessonLabel = lessonTitle.ifBlank { "درس امروز" }
        val hookIndex = rng.nextInt(hooks.size)
        val closingIndex = rng.nextInt(closings.size)
        val summaryIndex = rng.nextInt(summaryLeads.size)
        val analogyIndex = rng.nextInt(analogyLeads.size)
        val questionIndex = rng.nextInt(questionLeads.size)

        val family = rng.nextInt(3)
        val rest = listOf("example", "misconception", "application", "question").shuffled(rng)
        val structure = when (family) {
            0 -> listOf("source", "concept", "visual") + rest
            1 -> listOf("source", "example", "concept", "visual") + rest.filter { it != "example" }
            else -> listOf("source") + rest.take(1) + listOf("concept", "visual") + rest.drop(1)
        }.distinct()

        val styles = allStyles.shuffled(rng).take(3)
        val transitions = transitionPool.shuffled(rng).take(4)

        val greeting = buildString {
            append(hooks[hookIndex].replace("{lesson}", lessonLabel))
            if (teacherName.isNotBlank()) {
                append(" ")
                append(listOf(
                    "$teacherName خانم امروز همراه ماست.",
                    "معلم شما، $teacherName، این درس را برایتان آماده کرده است.",
                    "این کلاس را با راهنمایی $teacherName پیش می‌بریم.",
                )[rng.nextInt(3)])
            }
            append(" ")
            append(
                listOf(
                    "با هم شروع می‌کنیم!",
                    "بریم که یاد بگیریم!",
                    "آماده‌اید؟ پس شروع!",
                    "پس با دقت همراه باشید.",
                )[rng.nextInt(4)]
            )
        }

        val signature = listOf(
            hookIndex, closingIndex, summaryIndex, analogyIndex, questionIndex, family,
            structure.joinToString("-"),
            styles.joinToString("-") { it.name },
            transitions.joinToString("-"),
        ).joinToString("|")

        return VariationProfile(
            seed = seed,
            hookIndex = hookIndex,
            closingIndex = closingIndex,
            structure = structure,
            styles = styles,
            transitions = transitions,
            signature = signature,
            greeting = greeting,
            analogyLead = analogyLeads[analogyIndex],
            questionLead = questionLeads[questionIndex],
            summaryLead = summaryLeads[summaryIndex],
        )
    }

    fun hookCount(): Int = hooks.size
    fun closingCount(): Int = closings.size
}
