package ir.darsnegar.ai.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EducationalEngineTest {

    private val engine = EducationalEngine()

    @Test
    fun teacherTextIsKeptVerbatimAndChunkedByParagraph() {
        val text = "کسر یعنی قسمت مساوی از یک کل.\n\nوقتی یک شکل را به چهار قسمت مساوی تقسیم می‌کنیم و یکی را رنگ می‌کنیم، یک‌چهارم ساخته‌ایم."
        val variation = VariationEngine.build(seed = 42L, lessonKey = "custom", lessonTitle = "کسرها")
        val plan = engine.fromTeacherText(text, "کسرها", variation = variation)

        // Hook + one scene per paragraph + closing.
        assertEquals(4, plan.scenes.size)
        assertTrue(plan.scenes[1].narration.contains("قسمت مساوی"))
        assertTrue(plan.scenes[2].isOriginal)
        assertEquals(text, plan.sourceExcerpt)
        assertTrue(plan.scenes.all { it.sceneStyle != null && it.transition.isNotBlank() })
    }

    @Test
    fun differentSeedsProduceDifferentSignatures() {
        val a = VariationEngine.build(seed = 1L, lessonKey = "l1", lessonTitle = "درس")
        val b = VariationEngine.build(seed = 987654L, lessonKey = "l1", lessonTitle = "درس", avoidSignature = a.signature)
        assertTrue(a.signature != b.signature)
    }

    @Test
    fun longParagraphIsSplitAtSentenceBoundaries() {
        val sentence = "این یک جملهٔ آموزشی نمونه است که برای تقسیم‌بندی متن به صحنه‌های کوتاه استفاده می‌شود. "
        val chunks = engine.splitTeacherText(sentence.repeat(20))
        assertTrue(chunks.size > 1)
        assertTrue(chunks.all { it.length <= 320 })
    }
}
