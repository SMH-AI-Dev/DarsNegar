package ir.darsnegar.ai.render

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathEffect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.DashPathEffect
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import ir.darsnegar.ai.R
import ir.darsnegar.ai.data.model.AnimationStyle
import ir.darsnegar.ai.data.model.AspectRatio
import ir.darsnegar.ai.data.model.Scene
import ir.darsnegar.ai.data.model.VisualKind
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Deterministic canvas renderer shared by the Compose preview and the MP4
 * exporter. Every scene is drawn from its structured Scene data; no video is
 * faked or downloaded.
 */
class SceneRenderer(context: Context) {
    private val regular: Typeface = ResourcesCompat.getFont(context, R.font.vazirmatn_regular) ?: Typeface.SANS_SERIF
    private val bold: Typeface = ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: Typeface.DEFAULT_BOLD

    private data class Palette(
        val bg1: Int,
        val bg2: Int,
        val accent: Int,
        val accent2: Int,
        val text: Int,
        val subText: Int,
        val card: Int,
        val light: Boolean,
    )

    private fun palette(style: AnimationStyle): Palette = when (style) {
        AnimationStyle.FLAT -> Palette(0xFF102442.toInt(), 0xFF173D55.toInt(), 0xFF23C7B4.toInt(), 0xFFF4B95C.toInt(), 0xFFFFFFFF.toInt(), 0xFFCFE1EA.toInt(), 0xFF1C3B55.toInt(), false)
        AnimationStyle.CARTOON -> Palette(0xFFFFF3DF.toInt(), 0xFFFFD9A0.toInt(), 0xFFFF7A59.toInt(), 0xFF28A8A0.toInt(), 0xFF3A2A1F.toInt(), 0xFF6B5646.toInt(), 0xFFFFE9C9.toInt(), true)
        AnimationStyle.PAPER -> Palette(0xFFF4EAD5.toInt(), 0xFFE5D2B0.toInt(), 0xFFB45A3C.toInt(), 0xFF527A64.toInt(), 0xFF3C3125.toInt(), 0xFF6D5B47.toInt(), 0xFFF9F1E1.toInt(), true)
        AnimationStyle.INFOGRAPHIC -> Palette(0xFF0A1C3E.toInt(), 0xFF103F66.toInt(), 0xFF39D3FF.toInt(), 0xFFFFC857.toInt(), 0xFFFFFFFF.toInt(), 0xFFBAD6EA.toInt(), 0xFF123C5E.toInt(), false)
        AnimationStyle.THREE_D -> Palette(0xFF21143D.toInt(), 0xFF3A2263.toInt(), 0xFFA78BFA.toInt(), 0xFFFFB86B.toInt(), 0xFFFFFFFF.toInt(), 0xFFD8CCF4.toInt(), 0xFF352457.toInt(), false)
        AnimationStyle.WHITEBOARD -> Palette(0xFFF8F8F4.toInt(), 0xFFECECE5.toInt(), 0xFF2B2B2B.toInt(), 0xFF4C8C7A.toInt(), 0xFF202020.toInt(), 0xFF5D5D5D.toInt(), 0xFFFFFFFF.toInt(), true)
        AnimationStyle.STORY -> Palette(0xFF2B1B2F.toInt(), 0xFF6A3B4B.toInt(), 0xFFFFB07A.toInt(), 0xFF8AD0C6.toInt(), 0xFFFFF6EE.toInt(), 0xFFE8CEC5.toInt(), 0xFF4A2B3C.toInt(), false)
        AnimationStyle.DIAGRAM -> Palette(0xFF0E2A24.toInt(), 0xFF17483D.toInt(), 0xFF6EE7B7.toInt(), 0xFFFFD166.toInt(), 0xFFF4FFF9.toInt(), 0xFFBFE3D5.toInt(), 0xFF1D4A3F.toInt(), false)
        AnimationStyle.KINETIC -> Palette(0xFF101010.toInt(), 0xFF1C1C1C.toInt(), 0xFFFFC400.toInt(), 0xFFFF5A36.toInt(), 0xFFFFFFFF.toInt(), 0xFFC9C9C9.toInt(), 0xFF262626.toInt(), false)
        AnimationStyle.MIXED -> Palette(0xFF1B1235.toInt(), 0xFF3B1F5C.toInt(), 0xFFFF6FAE.toInt(), 0xFF4DE1D0.toInt(), 0xFFFFFFFF.toInt(), 0xFFE0CEE8.toInt(), 0xFF33204D.toInt(), false)
    }

    fun draw(
        canvas: Canvas,
        width: Float,
        height: Float,
        scene: Scene,
        style: AnimationStyle,
        progress: Float,
        aspect: AspectRatio,
        captions: Boolean,
        watermark: Boolean,
        contextTitle: String = "",
    ) {
        val p = palette(style)
        val portrait = aspect == AspectRatio.PORTRAIT
        val virtualW = if (portrait) 720f else 1280f
        val virtualH = when (aspect) {
            AspectRatio.LANDSCAPE -> 720f
            AspectRatio.PORTRAIT -> 1280f
            AspectRatio.SQUARE -> 900f
        }
        val previous = canvas.save()
        canvas.scale(width / virtualW, height / virtualH)
        val t = progress.coerceIn(0f, 1f)

        // Entry transition (per-scene, assigned by the variation director):
        // the first ~18% of the scene animates in; fade/wipe finish as overlays.
        val entry = (t / 0.18f).coerceIn(0f, 1f)
        val ease = 1f - (1f - entry) * (1f - entry)
        when (scene.transition) {
            "slide" -> canvas.translate((1f - ease) * 160f, 0f)
            "zoom" -> {
                val s = 1.18f - 0.18f * ease
                canvas.translate(virtualW / 2f, virtualH / 2f)
                canvas.scale(s, s)
                canvas.translate(-virtualW / 2f, -virtualH / 2f)
            }
            "rotate" -> {
                val s = 1.08f - 0.08f * ease
                canvas.translate(virtualW / 2f, virtualH / 2f)
                canvas.rotate((1f - ease) * 5f)
                canvas.scale(s, s)
                canvas.translate(-virtualW / 2f, -virtualH / 2f)
            }
            "blur" -> {
                val s = 1.05f - 0.05f * ease
                canvas.translate(virtualW / 2f, virtualH / 2f)
                canvas.scale(s, s)
                canvas.translate(-virtualW / 2f, -virtualH / 2f)
            }
        }

        drawBackground(canvas, virtualW, virtualH, p, style, t)
        drawHeader(canvas, virtualW, virtualH, p, watermark, contextTitle, style)
        drawTitle(canvas, virtualW, virtualH, p, scene, t, portrait, style)

        val areaTop = if (portrait) 330f else 250f
        val areaBottom = if (captions) virtualH - 250f else virtualH - 90f
        when (scene.visual) {
            VisualKind.TITLE -> drawTitleScene(canvas, virtualW, areaTop, areaBottom, p, scene, t, portrait)
            VisualKind.FRACTION -> drawFraction(canvas, virtualW, areaTop, areaBottom, p, t, portrait)
            VisualKind.RATIO -> drawRatio(canvas, virtualW, areaTop, areaBottom, p, t, portrait)
            VisualKind.EYE -> drawEye(canvas, virtualW, areaTop, areaBottom, p, t, portrait)
            VisualKind.NUMBER_LINE -> drawNumberLine(canvas, virtualW, areaTop, areaBottom, p, t, portrait)
            VisualKind.VOCAB -> drawVocab(canvas, virtualW, areaTop, areaBottom, p, scene, t, portrait)
            VisualKind.SUMMARY -> drawSummary(canvas, virtualW, areaTop, areaBottom, p, scene, t, portrait)
            VisualKind.STEPS -> drawSteps(canvas, virtualW, areaTop, areaBottom, p, scene, t, portrait)
            VisualKind.CONCEPT -> drawConcepts(canvas, virtualW, areaTop, areaBottom, p, scene, t, portrait)
            VisualKind.DIAGRAM -> drawDiagram(canvas, virtualW, areaTop, areaBottom, p, scene, t, portrait)
            VisualKind.GENERIC -> drawGeneric(canvas, virtualW, areaTop, areaBottom, p, scene, t, portrait)
        }

        if (captions) drawCaption(canvas, virtualW, virtualH, p, scene, t, portrait)
        drawProgress(canvas, virtualW, virtualH, p, t)

        if (entry < 1f) {
            when (scene.transition) {
                "fade", "blur" -> {
                    val fade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.argb(((1f - ease) * 255f).toInt().coerceIn(0, 255), 0, 0, 0)
                    }
                    canvas.drawRect(-260f, -260f, virtualW + 260f, virtualH + 260f, fade)
                }
                "wipe" -> {
                    val wipe = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.bg1 }
                    canvas.drawRect(ease * virtualW, -40f, virtualW + 40f, virtualH + 40f, wipe)
                }
            }
        }
        canvas.restoreToCount(previous)
    }

    private fun drawBackground(canvas: Canvas, w: Float, h: Float, p: Palette, style: AnimationStyle, t: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w, h, p.bg1, p.bg2, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w, h, paint)
        // Soft moving light blobs.
        val blob = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(p.accent, 26)
        }
        canvas.drawCircle(w * 0.15f + sin(t * 6.28f) * 22f, h * 0.18f, h * 0.34f, blob)
        blob.color = withAlpha(p.accent2, 18)
        canvas.drawCircle(w * 0.86f, h * 0.55f + cos(t * 6.28f) * 26f, h * 0.38f, blob)
        // Grid / paper lines for selected styles.
        if (style == AnimationStyle.INFOGRAPHIC || style == AnimationStyle.DIAGRAM) {
            val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(p.text, 12)
                strokeWidth = 1.4f
            }
            var x = 40f
            while (x < w) {
                canvas.drawLine(x, 0f, x, h, grid)
                x += 64f
            }
            var y = 40f
            while (y < h) {
                canvas.drawLine(0f, y, w, y, grid)
                y += 64f
            }
        }
        // Style-specific decoration so the ten styles are not just palettes.
        fun stroke(color: Int, widthPx: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; strokeWidth = widthPx; setStyle(Paint.Style.STROKE)
        }
        when (style) {
            AnimationStyle.PAPER -> {
                val lines = stroke(withAlpha(p.text, 26), 2f)
                var y = 90f
                while (y < h - 40f) { canvas.drawLine(30f, y, w - 30f, y, lines); y += 56f }
            }
            AnimationStyle.WHITEBOARD -> {
                canvas.drawRect(18f, 18f, w - 18f, h - 18f, stroke(withAlpha(p.accent, 90), 3f))
            }
            AnimationStyle.KINETIC -> {
                val stripes = stroke(withAlpha(p.accent, 30), 10f)
                var x = -h
                while (x < w) {
                    canvas.drawLine(x, h, x + h * 0.45f, 0f, stripes)
                    x += 90f
                }
            }
            AnimationStyle.STORY -> {
                val dots = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.accent2, 70) }
                var gx = 60f
                while (gx < w) {
                    var gy = 70f
                    while (gy < h) { canvas.drawCircle(gx, gy, 4f, dots); gy += 92f }
                    gx += 110f
                }
            }
            AnimationStyle.THREE_D -> {
                val rings = stroke(withAlpha(p.accent, 55), 3f)
                var r = 60f
                while (r < h * 0.75f) {
                    canvas.drawCircle(w * 0.86f, h * 0.82f, r, rings)
                    r += 52f
                }
            }
            AnimationStyle.CARTOON -> {
                val clouds = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(0xFFFFFFFF.toInt(), 110) }
                canvas.drawCircle(w * 0.18f, h * 0.16f, 34f, clouds)
                canvas.drawCircle(w * 0.18f + 36f, h * 0.17f, 26f, clouds)
                canvas.drawCircle(w * 0.82f, h * 0.20f, 28f, clouds)
                canvas.drawCircle(w * 0.82f + 30f, h * 0.21f, 21f, clouds)
            }
            else -> Unit
        }
    }

    private fun drawHeader(
        canvas: Canvas,
        w: Float,
        h: Float,
        p: Palette,
        watermark: Boolean,
        contextTitle: String,
        style: AnimationStyle,
    ) {
        if (watermark) {
            val logo = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent }
            val cx = 58f
            val cy = 52f
            canvas.drawCircle(cx, cy, 20f, logo)
            val tri = Path().apply {
                moveTo(cx - 5f, cy - 9f)
                lineTo(cx + 10f, cy)
                lineTo(cx - 5f, cy + 9f)
                close()
            }
            canvas.drawPath(tri, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.bg1 })
            drawText(canvas, "درس‌نگار", 90f, 60f, 22f, p.text, bold, align = Paint.Align.LEFT)
        }
        if (contextTitle.isNotBlank()) {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.subText
                textSize = 21f
                typeface = regular
                textAlign = Paint.Align.RIGHT
            }
            val maxWidth = w * 0.52f
            val layout = staticLayout(contextTitle.take(60), paint, maxWidth.toInt(), Layout.Alignment.ALIGN_NORMAL)
            canvas.save()
            canvas.translate(w - 56f, 34f)
            layout.draw(canvas)
            canvas.restore()
        }
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(p.text, 18)
            strokeWidth = 1.5f
        }
        canvas.drawLine(52f, 92f, w - 52f, 92f, line)
    }

    private fun drawTitle(
        canvas: Canvas,
        w: Float,
        h: Float,
        p: Palette,
        scene: Scene,
        t: Float,
        portrait: Boolean,
        style: AnimationStyle,
    ) {
        val big = scene.visual == VisualKind.TITLE
        val size = when {
            big && !portrait -> 62f
            big && portrait -> 56f
            portrait -> 46f
            else -> 48f
        }
        val appear = easeOut((t / 0.22f).coerceIn(0f, 1f))
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.text
            textSize = size
            typeface = bold
            textAlign = Paint.Align.RIGHT
            alpha = (255 * appear).toInt()
        }
        val maxWidth = w - 140f
        val layout = staticLayout(
            scene.title,
            paint,
            maxWidth.toInt(),
            if (portrait) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL,
        )
        val titleY = if (portrait) 170f else 158f
        val x = if (portrait) (w - maxWidth) / 2f else w - 70f
        canvas.save()
        canvas.translate(x, titleY)
        layout.draw(canvas)
        canvas.restore()

        // Accent underline.
        val barW = min(maxWidth, if (portrait) 320f else 380f) * appear
        val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent }
        val by = titleY + layout.height + 14f
        if (portrait) {
            canvas.drawRoundRect(RectF((w - barW) / 2f, by, (w + barW) / 2f, by + 7f), 4f, 4f, bar)
        } else {
            canvas.drawRoundRect(RectF(w - 70f - barW, by, w - 70f, by + 7f), 4f, 4f, bar)
        }
    }

    private fun drawTitleScene(canvas: Canvas, w: Float, top: Float, bottom: Float, p: Palette, scene: Scene, t: Float, portrait: Boolean) {
        val cx = w / 2f
        val cy = (top + bottom) / 2f
        // Animated rings.
        for (i in 0..2) {
            val phase = ((t * 2.4f) + i * 0.33f) % 1f
            val radius = 90f + phase * (if (portrait) 180f else 220f)
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
                color = withAlpha(p.accent, ((1f - phase) * 120).toInt())
            }
            canvas.drawCircle(cx, cy, radius, ring)
        }
        // Central play button.
        val appear = easeOut((t / 0.35f).coerceIn(0f, 1f))
        val r = 72f * appear
        val card = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.accent, 230) }
        canvas.drawCircle(cx, cy, r, card)
        val tri = Path().apply {
            moveTo(cx - 18f, cy - 30f)
            lineTo(cx + 32f, cy)
            lineTo(cx - 18f, cy + 30f)
            close()
        }
        canvas.drawPath(tri, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.bg1 })
        // Bullet chips around.
        scene.bullets.take(2).forEachIndexed { i, text ->
            val a = easeOut(((t - 0.2f - i * 0.15f) / 0.4f).coerceIn(0f, 1f))
            if (a <= 0f) return@forEachIndexed
            val chipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.card, (235 * a).toInt()) }
            if (portrait) {
                val y = cy + 120f + i * 72f
                val tw = w - 160f
                canvas.drawRoundRect(RectF((w - tw) / 2f, y - 24f, (w + tw) / 2f, y + 24f), 24f, 24f, chipPaint)
                drawText(canvas, text.take(48), w / 2f, y + 8f, 21f, withAlpha(p.text, (255 * a).toInt()), regular, Paint.Align.CENTER)
            } else {
                val tw = 300f
                val cxChip = if (i == 0) w * 0.22f else w * 0.78f
                val y = cy
                canvas.drawRoundRect(RectF(cxChip - tw / 2f, y - 24f, cxChip + tw / 2f, y + 24f), 24f, 24f, chipPaint)
                drawText(canvas, text.take(32), cxChip, y + 8f, 20f, withAlpha(p.text, (255 * a).toInt()), regular, Paint.Align.CENTER)
            }
        }
    }

    private fun drawConcepts(canvas: Canvas, w: Float, top: Float, bottom: Float, p: Palette, scene: Scene, t: Float, portrait: Boolean) {
        val items = scene.bullets.ifEmpty { listOf(scene.narration.take(90)) }.take(if (portrait) 3 else 4)
        val cx = w / 2f
        val startY = top + 14f
        val cardH = if (portrait) 118f else 84f
        val gap = 18f
        val cardW = if (portrait) w - 120f else min(w - 200f, 860f)
        items.forEachIndexed { index, text ->
            val a = easeOut(((t - index * 0.11f) / 0.36f).coerceIn(0f, 1f))
            if (a <= 0f) return@forEachIndexed
            val y = startY + index * (cardH + gap)
            val slide = (1f - a) * 60f
            val rect = RectF(cx - cardW / 2f + slide, y, cx + cardW / 2f + slide, y + cardH)
            canvas.drawRoundRect(rect, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.card, (245 * a).toInt()) })
            val badge = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(if (index % 2 == 0) p.accent else p.accent2, (255 * a).toInt()) }
            canvas.drawCircle(rect.right - 42f, y + cardH / 2f, 19f, badge)
            drawText(canvas, "${index + 1}", rect.right - 42f, y + cardH / 2f + 8f, 20f, p.bg1, bold, Paint.Align.CENTER)
            drawWrapped(
                canvas,
                text,
                rect.left + 26f,
                y + (if (cardH > 100f) 30f else 26f),
                cardW - 110f,
                if (portrait) 24f else 22f,
                withAlpha(p.text, (255 * a).toInt()),
                regular,
                Layout.Alignment.ALIGN_NORMAL,
                maxLines = 3,
            )
        }
    }

    private fun drawSteps(canvas: Canvas, w: Float, top: Float, bottom: Float, p: Palette, scene: Scene, t: Float, portrait: Boolean) {
        val items = scene.bullets.ifEmpty { listOf("مفهوم را بشناس", "با مثال بررسی کن", "خودت تمرین کن") }.take(4)
        val stepH = ((bottom - top) / items.size).coerceAtMost(if (portrait) 135f else 105f)
        val xLine = if (portrait) w - 130f else w - 210f
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(p.accent, 80)
            strokeWidth = 5f
            style = Paint.Style.STROKE
        }
        canvas.drawLine(xLine, top + stepH / 2f, xLine, top + stepH * (items.size - 0.5f), linePaint)
        items.forEachIndexed { index, text ->
            val a = easeOut(((t - index * 0.14f) / 0.4f).coerceIn(0f, 1f))
            if (a <= 0f) return@forEachIndexed
            val y = top + index * stepH + stepH / 2f
            val badge = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(if (index % 2 == 0) p.accent else p.accent2, (255 * a).toInt()) }
            canvas.drawCircle(xLine, y, 30f * a, badge)
            drawText(canvas, "${index + 1}", xLine, y + 10f, 26f * a.coerceAtLeast(0.6f), p.bg1, bold, Paint.Align.CENTER)
            val cardW = if (portrait) w - 210f else 650f
            val rect = RectF(xLine - 46f - cardW, y - 34f, xLine - 46f, y + 34f)
            canvas.drawRoundRect(rect, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.card, (225 * a).toInt()) })
            drawWrapped(
                canvas,
                text,
                rect.left + 20f,
                y - 22f,
                cardW - 40f,
                if (portrait) 22f else 21f,
                withAlpha(p.text, (255 * a).toInt()),
                regular,
                Layout.Alignment.ALIGN_NORMAL,
                maxLines = 2,
            )
        }
    }

    private fun drawFraction(canvas: Canvas, w: Float, top: Float, bottom: Float, p: Palette, t: Float, portrait: Boolean) {
        val cx = w / 2f
        val cy = (top + bottom) / 2f - 30f
        val radius = if (portrait) 120f else 118f
        val total = 4
        val highlighted = (t * 1.6f * total).toInt().coerceIn(1, total)
        val base = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.text, 40) }
        canvas.drawCircle(cx, cy, radius, base)
        val rect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        for (i in 0 until total) {
            val start = -90f + i * (360f / total)
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (i < highlighted) (if (i % 2 == 0) p.accent else p.accent2) else withAlpha(p.card, 180)
                style = Paint.Style.FILL
            }
            canvas.drawArc(rect, start, 360f / total - 1.2f, true, fill)
        }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.bg1
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawCircle(cx, cy, radius, border)
        canvas.drawCircle(cx, cy, radius / 2.6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.bg1, 200) })

        // Fraction notation with a real fraction bar.
        val fx = if (portrait) cx else w - 250f
        val fy = if (portrait) cy + radius + 95f else cy + 20f
        drawText(canvas, "$highlighted", fx, fy - 12f, 54f, p.text, bold, Paint.Align.CENTER)
        canvas.drawRect(fx - 34f, fy, fx + 34f, fy + 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent })
        drawText(canvas, "$total", fx, fy + 56f, 54f, p.text, bold, Paint.Align.CENTER)
        if (!portrait) {
            drawText(canvas, "صورت", fx + 90f, fy - 8f, 21f, p.subText, regular, Paint.Align.RIGHT)
            drawText(canvas, "مخرج", fx + 90f, fy + 62f, 21f, p.subText, regular, Paint.Align.RIGHT)
        }
        // Bar model.
        val barW = if (portrait) w - 140f else 480f
        val bx = if (portrait) (w - barW) / 2f else 110f
        val by = if (portrait) fy + 100f else cy + 80f
        for (i in 0 until total) {
            val left = bx + i * barW / total
            val color = if (i < highlighted) (if (i % 2 == 0) p.accent else p.accent2) else withAlpha(p.card, 220)
            canvas.drawRoundRect(
                RectF(left + 4f, by, left + barW / total - 4f, by + 54f),
                8f, 8f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color },
            )
            drawText(canvas, "۱/${total}", left + barW / total / 2f, by + 36f, 17f, p.bg1, bold, Paint.Align.CENTER)
        }
    }

    private fun drawRatio(canvas: Canvas, w: Float, top: Float, bottom: Float, p: Palette, t: Float, portrait: Boolean) {
        val teamA = 10
        val teamB = 5
        val aCount = (t * 1.7f * teamA).toInt().coerceIn(1, teamA)
        val bCount = (t * 1.7f * teamB).toInt().coerceIn(1, teamB)
        if (portrait) {
            drawScoreCard(canvas, w - 70f, top + 10f, w - 140f, 230f, "تیم ما", teamA, aCount, p.accent, p)
            drawScoreCard(canvas, w - 70f, top + 265f, w - 140f, 230f, "تیم حریف", teamB, bCount, p.accent2, p)
            val y = top + 545f
            drawRatioBadge(canvas, w / 2f, y, "نسبت ۱۰ به ۵ = ۲ به ۱", p, t)
        } else {
            drawScoreCard(canvas, w - 70f, top + 15f, (w - 160f) / 2f, 230f, "تیم ما", teamA, aCount, p.accent, p)
            drawScoreCard(canvas, w / 2f - 20f, top + 15f, (w - 160f) / 2f, 230f, "تیم حریف", teamB, bCount, p.accent2, p)
            drawRatioBadge(canvas, w / 2f, top + 290f, "نسبت ۱۰ به ۵ = ۲ به ۱", p, t)
        }
    }

    private fun drawScoreCard(
        canvas: Canvas,
        right: Float,
        top: Float,
        cardW: Float,
        cardH: Float,
        title: String,
        total: Int,
        count: Int,
        accent: Int,
        p: Palette,
    ) {
        val x = right
        val y = top
        // x is the right edge in RTL coordinates; draw from x-cardW to x.
        canvas.drawRoundRect(
            RectF(x - cardW, y, x, y + cardH),
            24f, 24f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.card, 235) },
        )
        drawText(canvas, title, x - 26f, y + 44f, 25f, p.text, bold, Paint.Align.RIGHT)
        drawText(canvas, "${count} / ${total}".toPersian(), x - 26f, y + 82f, 22f, p.subText, regular, Paint.Align.RIGHT)
        val cols = 5
        val ballR = 13f
        val startX = x - 34f
        for (i in 0 until total) {
            val row = i / cols
            val col = i % cols
            val bx = startX - col * 38f
            val by = y + 120f + row * 38f
            val on = i < count
            canvas.drawCircle(
                bx, by, ballR,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (on) accent else withAlpha(p.text, 35) },
            )
        }
    }

    private fun drawRatioBadge(canvas: Canvas, cx: Float, y: Float, text: String, p: Palette, t: Float) {
        val a = easeOut(((t - 0.35f) / 0.5f).coerceIn(0f, 1f))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.accent2, (255 * a).toInt()) }
        canvas.drawRoundRect(RectF(cx - 260f, y, cx + 260f, y + 70f), 35f, 35f, paint)
        drawText(canvas, text, cx, y + 46f, 27f, p.bg1, bold, Paint.Align.CENTER)
    }

    private fun drawEye(canvas: Canvas, w: Float, top: Float, bottom: Float, p: Palette, t: Float, portrait: Boolean) {
        val cx = w / 2f
        val cy = (top + bottom) / 2f - 20f
        val scale = if (portrait) 0.88f else 1.12f
        val eyeW = 220f * scale
        val eyeH = 105f * scale
        val path = Path().apply {
            moveTo(cx - eyeW, cy)
            cubicTo(cx - eyeW * 0.52f, cy - eyeH, cx + eyeW * 0.52f, cy - eyeH, cx + eyeW, cy)
            cubicTo(cx + eyeW * 0.52f, cy + eyeH, cx - eyeW * 0.52f, cy + eyeH, cx - eyeW, cy)
            close()
        }
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.text, 235) })
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = p.accent
        })
        // Iris.
        val irisR = 54f * scale
        canvas.drawCircle(cx, cy, irisR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent2 })
        canvas.drawCircle(cx, cy, irisR * 0.45f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.bg1 })
        canvas.drawCircle(cx - irisR * 0.25f, cy - irisR * 0.25f, irisR * 0.13f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCCFFFFFF.toInt() })
        // Lens.
        val lens = RectF(cx - 70f * scale, cy - 38f * scale, cx + 14f * scale, cy + 38f * scale)
        canvas.drawOval(lens, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = p.accent
        })
        // Retina arc.
        canvas.drawArc(
            RectF(cx + 72f * scale, cy - 82f * scale, cx + 210f * scale, cy + 82f * scale),
            -68f, 136f, false,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 7f
                color = p.accent2
            },
        )
        // Optic nerve.
        val nerve = Path().apply {
            moveTo(cx + 190f * scale, cy + 10f * scale)
            cubicTo(cx + 260f * scale, cy + 60f * scale, cx + 300f * scale, cy + 90f * scale, cx + 340f * scale, cy + 118f * scale)
        }
        canvas.drawPath(nerve, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 14f
            strokeCap = Paint.Cap.ROUND
            color = withAlpha(p.accent2, 190)
        })
        // Animated light rays.
        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(if (p.light) 0xFFF4B400.toInt() else 0xFFFFE082.toInt(), 220)
            strokeWidth = 3.5f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(12f, 9f), -t * 80f)
        }
        for (i in -1..1) {
            val startY = cy + i * 26f * scale
            val ray = Path().apply {
                moveTo(cx - eyeW - 130f, startY - 20f)
                lineTo(cx - 42f * scale, cy)
                lineTo(cx + 150f * scale, cy + i * 22f)
            }
            canvas.drawPath(ray, rayPaint)
        }
        // Labels with leader lines.
        label(canvas, "قرنیه", cx - eyeW - 40f, cy - eyeH - 25f, cx - eyeW * 0.72f, cy - 14f, p)
        label(canvas, "عدسی", cx - 20f, cy - eyeH - 55f, cx - 20f, cy - 30f, p)
        label(canvas, "شبکیه", cx + eyeW * 0.65f, cy - eyeH - 30f, cx + 140f * scale, cy - 30f, p)
        label(canvas, "عصب بینایی", cx + eyeW * 1.2f, cy + eyeH + 66f, cx + 320f * scale, cy + 112f, p)
    }

    private fun label(canvas: Canvas, text: String, tx: Float, ty: Float, lx: Float, ly: Float, p: Palette) {
        canvas.drawLine(tx, ty + 8f, lx, ly, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(p.subText, 160)
            strokeWidth = 2f
        })
        drawText(canvas, text, tx, ty, 20f, p.text, bold, Paint.Align.CENTER)
    }

    private fun drawNumberLine(canvas: Canvas, w: Float, top: Float, bottom: Float, p: Palette, t: Float, portrait: Boolean) {
        val cy = (top + bottom) / 2f - 10f
        val x1 = if (portrait) 80f else 170f
        val x2 = w - x1
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.text
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(x1, cy, x2, cy, line)
        val steps = 10
        for (i in 0..steps) {
            val x = x1 + (x2 - x1) * i / steps
            canvas.drawLine(x, cy - 14f, x, cy + 14f, line)
            if (i % 1 == 0) {
                drawText(canvas, "$i".toPersian(), x, cy + 48f, if (portrait) 19f else 21f, p.subText, regular, Paint.Align.CENTER)
            }
        }
        val markerX = x1 + (x2 - x1) * (t * 0.65f + 0.1f)
        val marker = Path().apply {
            moveTo(markerX, cy - 26f)
            lineTo(markerX - 13f, cy - 52f)
            lineTo(markerX + 13f, cy - 52f)
            close()
        }
        canvas.drawPath(marker, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent })
        drawText(canvas, "۶٫۵", markerX, cy - 64f, 26f, p.accent, bold, Paint.Align.CENTER)
        val chip = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.card, 230) }
        canvas.drawRoundRect(RectF(w / 2f - 190f, cy + 78f, w / 2f + 190f, cy + 142f), 22f, 22f, chip)
        drawText(canvas, "هر خانه = یک واحد", w / 2f, cy + 118f, 22f, p.text, regular, Paint.Align.CENTER)
    }

    private fun drawVocab(canvas: Canvas, w: Float, top: Float, bottom: Float, p: Palette, scene: Scene, t: Float, portrait: Boolean) {
        val items = scene.bullets.take(3).ifEmpty { listOf("واژهٔ اول", "واژهٔ دوم", "واژهٔ سوم") }
        val cardH = if (portrait) 125f else 150f
        val gap = 18f
        val totalH = items.size * cardH + (items.size - 1) * gap
        var y = (top + bottom) / 2f - totalH / 2f
        val cardW = if (portrait) w - 150f else min(w - 300f, 780f)
        items.forEachIndexed { index, text ->
            val a = easeOut(((t - index * 0.13f) / 0.4f).coerceIn(0f, 1f))
            if (a <= 0f) return@forEachIndexed
            val cx = w / 2f
            canvas.drawRoundRect(
                RectF(cx - cardW / 2f, y, cx + cardW / 2f, y + cardH),
                22f, 22f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.card, (245 * a).toInt()) },
            )
            val accent = if (index % 2 == 0) p.accent else p.accent2
            canvas.drawRect(cx - cardW / 2f, y + 18f, cx - cardW / 2f + 8f, y + cardH - 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(accent, (255 * a).toInt()) })
            drawText(canvas, text.take(34), cx + cardW / 2f - 26f, y + 52f, if (portrait) 27f else 30f, withAlpha(p.text, (255 * a).toInt()), bold, Paint.Align.RIGHT)
            drawText(canvas, "واژهٔ کلیدی ${index + 1}".toPersian(), cx + cardW / 2f - 26f, y + 90f, 19f, withAlpha(p.subText, (255 * a).toInt()), regular, Paint.Align.RIGHT)
            y += cardH + gap
        }
    }

    private fun drawSummary(canvas: Canvas, w: Float, top: Float, bottom: Float, p: Palette, scene: Scene, t: Float, portrait: Boolean) {
        val items = scene.bullets.take(if (portrait) 3 else 4)
        var y = top + 20f
        val x = if (portrait) w - 95f else w - 190f
        items.forEachIndexed { index, text ->
            val a = easeOut(((t - index * 0.12f) / 0.4f).coerceIn(0f, 1f))
            if (a <= 0f) return@forEachIndexed
            canvas.drawCircle(x, y + 20f, 19f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.accent, (255 * a).toInt()) })
            val check = Path().apply {
                moveTo(x - 8f, y + 20f)
                lineTo(x - 2f, y + 27f)
                lineTo(x + 10f, y + 10f)
            }
            canvas.drawPath(check, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3.5f
                strokeCap = Paint.Cap.ROUND
                color = withAlpha(p.bg1, (255 * a).toInt())
            })
            drawWrapped(
                canvas, text, if (portrait) 80f else 150f, y + 4f, x - 130f,
                if (portrait) 22f else 23f, withAlpha(p.text, (255 * a).toInt()), regular,
                Layout.Alignment.ALIGN_NORMAL, maxLines = 2,
            )
            y += if (portrait) 82f else 70f
        }
        val a = easeOut(((t - 0.45f) / 0.4f).coerceIn(0f, 1f))
        canvas.drawRoundRect(
            RectF(w * 0.1f, bottom - 80f, w * 0.9f, bottom - 7f),
            22f, 22f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.accent2, (230 * a).toInt()) },
        )
        drawText(canvas, "حالا نوبت توست: با یک مثال توضیح بده!", w / 2f, bottom - 32f, if (portrait) 23f else 25f, p.bg1, bold, Paint.Align.CENTER)
    }

    private fun drawGeneric(canvas: Canvas, w: Float, top: Float, bottom: Float, p: Palette, scene: Scene, t: Float, portrait: Boolean) {
        val cx = w / 2f
        val cy = (top + bottom) / 2f - 20f
        val r = if (portrait) 150f else 140f
        canvas.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.accent, 40) })
        canvas.drawCircle(cx, cy, r * 0.68f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.accent2, 60) })
        // Book illustration.
        val bookW = r * 0.82f
        val bookH = r * 0.62f
        canvas.drawRoundRect(
            RectF(cx - bookW / 2f, cy - bookH / 2f, cx + bookW / 2f, cy + bookH / 2f),
            14f, 14f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.text },
        )
        canvas.drawRect(cx - 2f, cy - bookH / 2f, cx + 2f, cy + bookH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.bg1 })
        val tri = Path().apply {
            moveTo(cx - 20f, cy - 26f)
            lineTo(cx + 28f, cy)
            lineTo(cx - 20f, cy + 26f)
            close()
        }
        canvas.drawPath(tri, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent })
        scene.bullets.take(2).forEachIndexed { index, text ->
            val a = easeOut(((t - 0.2f - index * 0.12f) / 0.4f).coerceIn(0f, 1f))
            if (a <= 0f) return@forEachIndexed
            val y = cy + r + 55f + index * 56f
            drawText(canvas, text.take(56), cx, y, 22f, withAlpha(p.text, (255 * a).toInt()), regular, Paint.Align.CENTER)
        }
    }

    private fun drawDiagram(canvas: Canvas, w: Float, top: Float, bottom: Float, p: Palette, scene: Scene, t: Float, portrait: Boolean) {
        val labels = scene.bullets.ifEmpty { listOf(scene.title, scene.narration.take(55)) }.take(4)
        val cx = w / 2f
        val cy = (top + bottom) / 2f
        val radius = if (portrait) 178f else 240f
        val nodeRadius = if (portrait) 58f else 72f
        val points = labels.mapIndexed { index, _ ->
            val angle = -Math.PI / 2.0 + (2.0 * Math.PI * index / labels.size)
            (cx + kotlin.math.cos(angle).toFloat() * radius) to
                (cy + kotlin.math.sin(angle).toFloat() * radius * if (portrait) 0.78f else 0.68f)
        }
        val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(p.accent, (210 * easeOut((t / 0.35f).coerceIn(0f, 1f))).toInt())
            strokeWidth = 5f
        }
        points.forEach { (x, y) -> canvas.drawLine(cx, cy, x, y, edge) }
        val centerScale = easeOut((t / 0.4f).coerceIn(0f, 1f))
        canvas.drawCircle(cx, cy, nodeRadius * 1.08f * centerScale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent2 })
        drawWrapped(canvas, scene.title, cx - nodeRadius, cy - 26f, nodeRadius * 2f, 20f,
            p.bg1, bold, Layout.Alignment.ALIGN_CENTER, maxLines = 2)
        labels.forEachIndexed { index, label ->
            val appear = easeOut(((t - 0.12f * (index + 1)) / 0.32f).coerceIn(0f, 1f))
            val (x, y) = points[index]
            canvas.drawCircle(x, y, nodeRadius * appear,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (index % 2 == 0) p.accent else p.card })
            drawWrapped(canvas, label, x - nodeRadius + 8f, y - 24f, (nodeRadius * 2f - 16f).coerceAtLeast(40f), 18f,
                p.text, regular, Layout.Alignment.ALIGN_CENTER, maxLines = 3)
        }
    }

    private fun drawCaption(canvas: Canvas, w: Float, h: Float, p: Palette, scene: Scene, t: Float, portrait: Boolean) {
        val a = easeOut((t / 0.25f).coerceIn(0f, 1f))
        val rect = RectF(54f, h - 220f, w - 54f, h - 66f)
        canvas.drawRoundRect(rect, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.bg1, (220 * a).toInt()) })
        canvas.drawRoundRect(rect, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = withAlpha(p.accent, (110 * a).toInt())
        })
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(p.text, (255 * a).toInt())
            textSize = if (portrait) 24f else 25f
            typeface = regular
            textAlign = Paint.Align.RIGHT
        }
        val layout = staticLayout(
            scene.narration.take(185),
            paint,
            (w - 160f).toInt(),
            Layout.Alignment.ALIGN_NORMAL,
            maxLines = 3,
        )
        canvas.save()
        canvas.translate(w - 80f, h - 196f)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawProgress(canvas: Canvas, w: Float, h: Float, p: Palette, t: Float) {
        val base = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.text, 35) }
        canvas.drawRoundRect(RectF(54f, h - 42f, w - 54f, h - 36f), 3f, 3f, base)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent }
        canvas.drawRoundRect(RectF(54f, h - 42f, 54f + (w - 108f) * t, h - 36f), 3f, 3f, fill)
    }

    private fun drawText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        size: Float,
        color: Int,
        typeface: Typeface,
        align: Paint.Align,
    ) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            this.typeface = typeface
            textAlign = align
        }
        canvas.drawText(text, x, y, paint)
    }

    private fun drawWrapped(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Float,
        size: Float,
        color: Int,
        typeface: Typeface,
        alignment: Layout.Alignment,
        maxLines: Int,
    ) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            this.typeface = typeface
            textAlign = Paint.Align.RIGHT
        }
        val layout = staticLayout(text, paint, width.toInt().coerceAtLeast(20), alignment, maxLines)
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun staticLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        alignment: Layout.Alignment,
        maxLines: Int = 3,
    ): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(false)
            .setLineSpacing(6f, 1f)
            .setMaxLines(maxLines)
            .setEllipsize(android.text.TextUtils.TruncateAt.END)
            .build()
    }

    private fun withAlpha(color: Int, alpha: Int): Int = Color.argb(
        alpha.coerceIn(0, 255),
        Color.red(color),
        Color.green(color),
        Color.blue(color),
    )

    private fun String.toPersian(): String {
        val digits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        return map { if (it in '0'..'9') digits[it - '0'] else it }.joinToString("")
    }

    private fun easeOut(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return 1f - (1f - c) * (1f - c) * (1f - c)
    }
}
