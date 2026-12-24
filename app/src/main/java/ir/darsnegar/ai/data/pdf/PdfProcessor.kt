package ir.darsnegar.ai.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object PdfProcessor {
    data class PdfPageText(
        val pageNumber: Int,
        val text: String,
        val extractionQuality: ExtractionQuality,
        val hasTables: Boolean,
        val hasDiagrams: Boolean,
    )

    enum class ExtractionQuality { EXCELLENT, GOOD, FAIR, POOR }

    data class PdfExtractionResult(
        val totalPages: Int,
        val pages: List<PdfPageText>,
        val overallQuality: ExtractionQuality,
        val warnings: List<String>,
        val success: Boolean,
    )

    suspend fun extractTextFromPdf(pdfPath: String, context: Context): PdfExtractionResult =
        withContext(Dispatchers.IO) {
            runCatching {
                PDFBoxResourceLoader.init(context.applicationContext)
                PDDocument.load(File(pdfPath)).use { document ->
                    val pages = (1..document.numberOfPages).map { number ->
                        val stripper = PDFTextStripper().apply {
                            startPage = number
                            endPage = number
                            sortByPosition = true
                        }
                        val text = stripper.getText(document).trim()
                        PdfPageText(number, text, assessExtractionQuality(text), false, false)
                    }
                    val quality = if (pages.isEmpty()) ExtractionQuality.POOR
                        else assessExtractionQuality(pages.joinToString(" ") { it.text })
                    PdfExtractionResult(document.numberOfPages, pages, quality,
                        if (pages.any { it.text.isBlank() }) listOf("برخی صفحه‌ها متن قابل استخراج ندارند") else emptyList(), true)
                }
            }.getOrElse {
                PdfExtractionResult(0, emptyList(), ExtractionQuality.POOR,
                    listOf(it.message ?: "خطا در خواندن کتاب"), false)
            }
        }

    suspend fun extractImagesFromPdf(pdfPath: String, context: Context): List<Bitmap> =
        withContext(Dispatchers.IO) {
            runCatching {
                ParcelFileDescriptor.open(File(pdfPath), ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                    PdfRenderer(fd).use { renderer ->
                        (0 until renderer.pageCount).map { index ->
                            renderer.openPage(index).use { page ->
                                val width = 800
                                val height = (width * page.height.toFloat() / page.width).toInt().coerceAtLeast(1)
                                Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
                                    bitmap.eraseColor(android.graphics.Color.WHITE)
                                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                }
                            }
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }

    private fun assessExtractionQuality(text: String): ExtractionQuality = when {
        text.count { it.isLetter() } > 300 -> ExtractionQuality.EXCELLENT
        text.count { it.isLetter() } > 100 -> ExtractionQuality.GOOD
        text.any { it.isLetter() } -> ExtractionQuality.FAIR
        else -> ExtractionQuality.POOR
    }

    data class OcrResult(val text: String, val confidence: Float, val boundingBox: RectF, val pageNumber: Int)

    suspend fun ocrPersianText(bitmap: Bitmap, pageNumber: Int, context: Context): OcrResult =
        OcrResult("", 0f, RectF(), pageNumber)
}
