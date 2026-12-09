package ir.darsnegar.ai.core

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max

private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
private val persianMonths = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
)

fun String.toPersianDigits(): String {
    val sb = StringBuilder(length)
    for (c in this) {
        sb.append(if (c in '0'..'9') persianDigits[c - '0'] else c)
    }
    return sb.toString()
}

fun Int.fa(): String = toString().toPersianDigits()
fun Long.fa(): String = toString().toPersianDigits()

/** Converts a Gregorian date to the Jalali calendar (no external dependency). */
fun toJalaliDate(date: LocalDate = LocalDate.now(ZoneId.systemDefault())): Triple<Int, Int, Int> {
    val gy = date.year
    val gm = date.monthValue
    val gd = date.dayOfMonth
    val gDaysInMonth = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    val gy2 = if (gm > 2) gy + 1 else gy
    var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
        ((gy2 + 399) / 400) + gd + gDaysInMonth[gm - 1]

    var jy = -1595 + (33 * (days / 12053))
    days %= 12053
    jy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
        jy += (days - 1) / 365
        days = (days - 1) % 365
    }
    val jm = if (days < 186) 1 + days / 31 else 7 + (days - 186) / 30
    val jd = 1 + if (days < 186) days % 31 else (days - 186) % 30
    return Triple(jy, jm, jd)
}

fun todayJalaliLabel(): String {
    val (y, m, d) = toJalaliDate()
    return "${d.fa()} ${persianMonths[m - 1]} ${y.fa()}"
}

fun currentAcademicYearLabel(): String {
    val (y, m, _) = toJalaliDate()
    val start = if (m >= 7) y else y - 1
    return "${start.fa()}-${(start + 1).fa()}"
}

fun formatDuration(seconds: Float): String {
    val total = max(0, seconds.toInt())
    val m = total / 60
    val s = total % 60
    return if (m > 0) "${m.fa()}:${s.toString().padStart(2, '0').toPersianDigits()}"
    else "${s.fa()} ثانیه"
}

fun formatDurationMs(ms: Long): String = formatDuration(ms / 1000f)

fun estimateNarrationSeconds(text: String): Float {
    val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    if (words == 0) return 3f
    return max(3.5f, words / 2.35f + 1.4f)
}

fun formatFileSize(bytes: Long): String = when {
    bytes > 1024L * 1024L * 1024L -> "${"%.1f".format(bytes / 1024.0 / 1024.0 / 1024.0).toPersianDigits()} گیگابایت"
    bytes > 1024L * 1024L -> "${"%.1f".format(bytes / 1024.0 / 1024.0).toPersianDigits()} مگابایت"
    bytes > 1024L -> "${"%.0f".format(bytes / 1024.0).toPersianDigits()} کیلوبایت"
    else -> "${bytes.fa()} بایت"
}

fun truncate(text: String, max: Int): String =
    if (text.length <= max) text else text.take(max).trimEnd() + "…"

private val arabicToPersian = mapOf(
    'ي' to "ی", 'ك' to "ک", 'ﻻ' to "لا", 'ۀ' to "ه", 'ة' to "ه",
)

/** Normalises Persian/Arabic variants so keyword matching works reliably. */
fun normalizePersian(text: String): String {
    val sb = StringBuilder(text.length)
    for (c in text) {
        val mapped = arabicToPersian[c] ?: c.toString()
        sb.append(
            when {
                c in '\u064B'..'\u065F' -> "" // diacritics
                c == '\u200c' || c == '\u200f' || c == '\u200e' -> " "
                c in '۰'..'۹' -> ('0' + (c - '۰')).toString()
                c in '٠'..'٩' -> ('0' + (c - '٠')).toString()
                else -> mapped
            }
        )
    }
    return sb.toString()
        .replace(Regex("[\\u0640]"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
        .lowercase()
}
