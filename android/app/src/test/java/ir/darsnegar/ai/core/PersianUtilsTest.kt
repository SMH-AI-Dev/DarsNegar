package ir.darsnegar.ai.core

import org.junit.Assert.assertEquals
import org.junit.Test

class PersianUtilsTest {
    @Test
    fun normalizesArabicLettersMarksAndDigitsForSearch() {
        assertEquals("کتاب 12", normalizePersian("كِتاب ١٢"))
        assertEquals("لا", normalizePersian("ﻻ"))
    }
}
