package ir.darsnegar.ai.domain

import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VariationEngineTest {
    @Test
    fun changesProductionStructureWhenRepeatingTheSameLesson() {
        val first = VariationEngine.build(1234L, "math-5-l2", "نسبت و کسر", "مینا")
        val second = VariationEngine.build(
            5678L,
            "math-5-l2",
            "نسبت و کسر",
            "مینا",
            avoidSignature = first.signature,
        )

        assertNotEquals(first.signature, second.signature)
        assertTrue(first.structure.isNotEmpty())
        assertTrue(second.transitions.isNotEmpty())
        assertTrue(first.styles.zipWithNext().any { (a, b) -> a != b })
    }
}
