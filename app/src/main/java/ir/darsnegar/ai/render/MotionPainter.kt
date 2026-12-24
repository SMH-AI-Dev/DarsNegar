package ir.darsnegar.ai.render

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.*

/** Shared by the preview and video encoder. Motion is evaluated on the narration timeline. */
object MotionPainter {
    fun draw(canvas: Canvas, width: Float, height: Float, id: String, progress: Float, preview: Boolean = false) {
        val seed = if (id == "auto") 173 else id.hashCode()
        val variant = (seed and Int.MAX_VALUE) % 10
        val t = progress.coerceIn(0f, 1f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val unit = min(width, height)
        val saved = canvas.save()
        if (!preview) {
            // Small accents live in the margins, away from the lesson text.
            canvas.clipRect(0f, 0f, width, height)
        }
        val count = 5 + ((seed ushr 5) and 3)
        val colors = intArrayOf(0xff42d9c8.toInt(), 0xffffb75e.toInt(), 0xff819bff.toInt(), 0xffee82ba.toInt())
        for (i in 0 until count) {
            val phase = t * (2f + ((seed ushr 9) and 3)) + i * 0.173f
            val wave = sin(phase * PI * 2).toFloat()
            val x = if (preview) width * (0.12f + 0.76f * i / (count - 1))
                else if (i % 2 == 0) width * (0.018f + i * 0.004f) else width * (0.982f - i * 0.004f)
            val y = if (preview) height * (0.5f + 0.22f * wave)
                else height * (0.27f + 0.60f * i / count + 0.012f * wave)
            val r = unit * (if (preview) 0.035f else 0.009f) * (1.1f + 0.3f * wave)
            p.color = colors[(i + (seed ushr 3 and 3)) % colors.size]
            p.alpha = if (preview) 235 else 155
            p.style = Paint.Style.FILL
            when (variant) {
                0, 5 -> canvas.drawCircle(x, y, r, p)
                1, 6 -> {
                    canvas.save()
                    canvas.rotate(phase * 90f, x, y)
                    canvas.drawRoundRect(x-r, y-r, x+r, y+r, r*0.3f, r*0.3f, p)
                    canvas.restore()
                }
                2, 7 -> {
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = max(1f, r * 0.28f)
                    canvas.drawCircle(x, y, r * (1.4f + wave * 0.4f), p)
                }
                3, 8 -> {
                    val path = android.graphics.Path()
                    path.moveTo(x, y-r*1.4f)
                    path.lineTo(x+r*1.2f, y+r)
                    path.lineTo(x-r*1.2f, y+r)
                    path.close()
                    canvas.drawPath(path, p)
                }
                else -> {
                    p.strokeWidth = max(1f, r * 0.4f)
                    p.strokeCap = Paint.Cap.ROUND
                    canvas.drawLine(x-r, y+wave*r, x+r, y-wave*r, p)
                    canvas.drawCircle(x+r, y-wave*r, r*0.45f, p)
                }
            }
        }
        canvas.restoreToCount(saved)
    }
}

