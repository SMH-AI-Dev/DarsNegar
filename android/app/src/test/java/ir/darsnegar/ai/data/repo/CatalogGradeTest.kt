package ir.darsnegar.ai.data.repo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogGradeTest {

    @Test
    fun gradeWordMapsIntsToPersianWords() {
        assertEquals("پنجم", gradeWord(5))
        assertEquals("اول", gradeWord(1))
        assertEquals("دوازدهم", gradeWord(12))
    }

    @Test
    fun gradeMatchesAcceptsWordNumericAndPrefixedForms() {
        assertTrue(gradeMatches("پنجم", 5))
        assertTrue(gradeMatches("5", 5))
        assertTrue(gradeMatches("پایه پنجم", 5))
        assertFalse(gradeMatches("پنجم", 4))
    }
}
