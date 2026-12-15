package ir.darsnegar.ai.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {

    private fun project(scenes: List<Scene>, durationSec: Int = 60, approved: Boolean = true) = Project(
        id = "p1",
        title = "t",
        bookId = "b1",
        bookTitle = "book",
        lessonId = "l1",
        lessonTitle = "lesson",
        grade = "5",
        academicYear = "1404-1405",
        voiceId = "",
        voiceName = "",
        plan = ScriptPlan(scenes = scenes),
        settings = ExportSettings(durationSec = durationSec),
        approved = approved,
        createdAt = 1L,
        updatedAt = 2L,
    )

    private fun scene(id: String, durationSec: Float) =
        Scene(id = id, title = id, narration = "n$id", durationSec = durationSec)

    @Test
    fun scaledScenesSumToTargetDuration() {
        val p = project(listOf(scene("a", 10f), scene("b", 30f)), durationSec = 120)
        assertEquals(listOf(30f, 90f), p.scaledScenes().map { it.durationSec })
    }

    @Test
    fun scaledScenesClampsTargetToSupportedRange() {
        val p = project(listOf(scene("a", 5f)), durationSec = 99999)
        assertEquals(3600f, p.scaledScenes().single().durationSec)
    }

    @Test(expected = IllegalArgumentException::class)
    fun scaledScenesRejectsEmptyPlan() {
        project(emptyList()).scaledScenes()
    }

    @Test(expected = IllegalArgumentException::class)
    fun scaledScenesRejectsNonPositiveDuration() {
        project(listOf(scene("a", 0f))).scaledScenes()
    }

    @Test
    fun editedReturnsSameInstanceWhenNothingChanged() {
        val p = project(listOf(scene("a", 5f)))
        assertSame(p, p.edited())
    }

    @Test
    fun editedClearsApprovalWhenPlanChanges() {
        val p = project(listOf(scene("a", 5f)), approved = true)
        val edited = p.edited(plan = p.plan.copy(scenes = listOf(scene("b", 5f))))
        assertFalse(edited.approved)
        assertTrue(edited.updatedAt >= p.updatedAt)
    }
}
