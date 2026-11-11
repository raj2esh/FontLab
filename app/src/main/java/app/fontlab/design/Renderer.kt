package app.fontlab.design

import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import app.fontlab.text.UnicodeStyles
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * The single renderer behind the editor preview AND every export, so what you see is what you get: both call [draw] with a scale.
 * All coordinates are canvas pixels; [draw] applies the scale once.
 */
class DesignRenderer(private val fonts: FontProvider, private val images: (String) -> Bitmap? = { null }) {

    class TextMetrics(val width: Float, val height: Float)

    // ---------------- public API ----------------
    fun draw(canvas: Canvas, d: Design, scale: Float = 1f, drawBackground: Boolean = true) {
        canvas.save(); canvas.scale(scale, scale)
        if (drawBackground) drawBackground(canvas, d)
        for (l in d.layers) if (l.visible) drawLayer(canvas, l)
        canvas.restore()
    }

    fun measure(l: Layer): Pair<Float, Float> = when (l) {
        is TextLayer -> textMetrics(l).let { it.width to it.height }
        is ShapeLayer -> l.w to l.h; is ImageLayer -> l.w to l.h
    }

    fun renderBitmap(d: Design, scale: Float, flattenOn: Int? = null): Bitmap {
        val (w, h) = ExportMath.size(d.width, d.height, scale)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(bmp)
        if (flattenOn != null) c.drawColor(flattenOn)
        draw(c, d, w.toFloat() / d.width, drawBackground = true)
        return bmp
    }

    // ---------------- background ----------------
    private fun drawBackground(c: Canvas, d: Design) {
        when (val b = d.background) {
            is Background.Solid -> c.drawColor(b.color)
            is Background.Linear -> { val p = Paint(Paint.ANTI_ALIAS_FLAG); p.shader = linear(b.gradient, 0f, 0f, d.width.toFloat(), d.height.toFloat()); c.drawRect(0f, 0f, d.width.toFloat(), d.height.toFloat(), p) }
            Background.Transparent -> {}
        }
    }

    fun linear(g: Gradient, left: Float, top: Float, right: Float, bottom: Float): Shader {
        val cx = (left + right) / 2; val cy = (top + bottom) / 2; val w = right - left; val h = bottom - top
        val a = Math.toRadians(g.angleDeg.toDouble()); val dx = cos(a).toFloat(); val dy = sin(a).toFloat()
        val len = abs(w * dx) + abs(h * dy); val colors = if (g.colors.size >= 2) g.colors.toIntArray() else intArrayOf(g.colors.firstOrNull() ?: 0xFFFFFFFF.toInt(), g.colors.firstOrNull() ?: 0xFFFFFFFF.toInt())
        return LinearGradient(cx - dx * len / 2, cy - dy * len / 2, cx + dx * len / 2, cy + dy * len / 2, colors, null, Shader.TileMode.CLAMP)
    }

    // ---------------- layers ----------------
    private fun drawLayer(c: Canvas, l: Layer) {
        c.save(); c.translate(l.x, l.y); c.rotate(l.rotation)
        val alpha = (l.opacity.coerceIn(0f, 1f) * 255).toInt()
        val needLayer = alpha < 255
        if (needLayer) { val (hw, hh) = l.contentHalfSize(measure(l)); val pad = glowPad(l); c.saveLayerAlpha(-hw - pad, -hh - pad, hw + pad, hh + pad, alpha) }
        when (l) { is TextLayer -> drawText(c, l); is ShapeLayer -> drawShape(c, l); is ImageLayer -> drawImage(c, l) }
        if (needLayer) c.restore()
        c.restore()
    }
    private fun glowPad(l: Layer): Float = if (l is TextLayer) max(l.glow?.radius ?: 0f, l.shadow?.let { abs(it.dx) + abs(it.dy) + it.blur } ?: 0f) + (l.outline?.width ?: 0f) * 2 + (l.outline2?.width ?: 0f) * 2 + (l.depth3d?.let { it.steps * max(abs(it.dx), abs(it.dy)) } ?: 0f) + l.sizePx
        else if (l is ShapeLayer) (l.shadow?.let { abs(it.dx) + abs(it.dy) + it.blur } ?: 0f) + (l.stroke?.width ?: 0f) else 0f

    // ---------------- shapes ----------------
    fun shapePath(l: ShapeLayer): Path {
        val hw = l.w / 2; val hh = l.h / 2; val p = Path()
        when (l.kind) {
            ShapeKind.RECT -> p.addRect(-hw, -hh, hw, hh, Path.Direction.CW)
            ShapeKind.ROUND_RECT -> p.addRoundRect(RectF(-hw, -hh, hw, hh), min(l.cornerRadius, min(hw, hh)), min(l.cornerRadius, min(hw, hh)), Path.Direction.CW)
            ShapeKind.ELLIPSE -> p.addOval(RectF(-hw, -hh, hw, hh), Path.Direction.CW)
            ShapeKind.LINE -> { val t = max(l.h, 2f) / 2; p.addRoundRect(RectF(-hw, -t, hw, t), t, t, Path.Direction.CW) }
            ShapeKind.DIAMOND -> { p.moveTo(0f, -hh); p.lineTo(hw, 0f); p.lineTo(0f, hh); p.lineTo(-hw, 0f); p.close() }
            ShapeKind.TRIANGLE -> { p.moveTo(0f, -hh); p.lineTo(hw, hh); p.lineTo(-hw, hh); p.close() }
            ShapeKind.STAR -> { for (i in 0 until 10) { val r = if (i % 2 == 0) 1f else 0.42f; val a = Math.toRadians(-90.0 + i * 36.0); val x = (cos(a) * r * hw).toFloat(); val y = (sin(a) * r * hh).toFloat(); if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }; p.close() }
            ShapeKind.HEART -> { p.moveTo(0f, hh); p.cubicTo(-hw * 1.35f, hh * 0.1f, -hw * 0.85f, -hh * 1.05f, 0f, -hh * 0.35f); p.cubicTo(hw * 0.85f, -hh * 1.05f, hw * 1.35f, hh * 0.1f, 0f, hh); p.close() }
        }
        return p
    }
    private fun drawShape(c: Canvas, l: ShapeLayer) {
        val path = shapePath(l); val hw = l.w / 2; val hh = l.h / 2
        if (l.fill != null || l.gradient != null) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG); p.style = Paint.Style.FILL
            if (l.gradient != null) p.shader = linear(l.gradient, -hw, -hh, hw, hh) else p.color = l.fill ?: 0
            l.shadow?.let { p.setShadowLayer(it.blur, it.dx, it.dy, it.color) }
            c.drawPath(path, p)
        }
        l.stroke?.let { val p = Paint(Paint.ANTI_ALIAS_FLAG); p.style = Paint.Style.STROKE; p.strokeWidth = it.width; p.color = it.color; p.strokeJoin = Paint.Join.ROUND; c.drawPath(path, p) }
    }
    private fun drawImage(c: Canvas, l: ImageLayer) {
        val bmp = images(l.file) ?: run { val p = Paint(Paint.ANTI_ALIAS_FLAG); p.color = 0x44FFFFFF; c.drawRect(-l.w / 2, -l.h / 2, l.w / 2, l.h / 2, p); return }
        val dst = RectF(-l.w / 2, -l.h / 2, l.w / 2, l.h / 2); c.save()
        if (l.cornerRadius > 0) { val p = Path(); p.addRoundRect(dst, l.cornerRadius, l.cornerRadius, Path.Direction.CW); c.clipPath(p) }
        // cover-fit: scale the image to fill the box, cropping the overflow
        val s = max(l.w / bmp.width, l.h / bmp.height); val sw = l.w / s; val sh = l.h / s
        val src = Rect(((bmp.width - sw) / 2).toInt(), ((bmp.height - sh) / 2).toInt(), ((bmp.width + sw) / 2).toInt(), ((bmp.height + sh) / 2).toInt())
        c.drawBitmap(bmp, src, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)); c.restore()
    }

    // ---------------- text ----------------
    private fun displayText(l: TextLayer): String = if (l.vertical) UnicodeStyles.clusters(l.text).filter { it != "\n" }.joinToString("\n") else l.text
    private fun basePaint(l: TextLayer): TextPaint { val p = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG); p.typeface = fonts.typeface(l.fontId, l.weight); p.textSize = l.sizePx; p.letterSpacing = l.letterSpacing; return p }
    private fun align(l: TextLayer) = when (l.align) { TextAlign.LEFT -> Layout.Alignment.ALIGN_NORMAL; TextAlign.CENTER -> Layout.Alignment.ALIGN_CENTER; TextAlign.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE }
    private fun layoutFor(l: TextLayer, paint: TextPaint): StaticLayout {
        val text = displayText(l).ifEmpty { " " }
        val lines = text.split('\n'); val widest = lines.maxOf { Layout.getDesiredWidth(it.ifEmpty { " " }, paint) }
        val width = if (l.boxWidth > 0) l.boxWidth.toInt().coerceAtLeast(1) else kotlin.math.ceil(widest + paint.textSize * 0.05f).toInt().coerceAtLeast(1)
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width).setAlignment(align(l)).setLineSpacing(0f, l.lineSpacing).setIncludePad(false).build()
    }
    private fun arc(l: TextLayer, paint: TextPaint): Triple<Path, Float, Float> {
        val tw = paint.measureText(displayText(l).replace('\n', ' ').ifEmpty { " " }); val theta = Math.toRadians(abs(l.curve).coerceIn(1f, 340f).toDouble()).toFloat()
        val r = tw / theta; val path = Path(); val up = l.curve > 0
        // Circle centred on (0, +r) for an arch (text on top), (0, -r) for a bowl (text on the bottom); the baseline starts at the arc start.
        if (up) path.addArc(RectF(-r, 0f, r, 2 * r), 270f - Math.toDegrees(theta.toDouble()).toFloat() / 2, Math.toDegrees(theta.toDouble()).toFloat())
        else path.addArc(RectF(-r, -2 * r, r, 0f), 90f + Math.toDegrees(theta.toDouble()).toFloat() / 2, -Math.toDegrees(theta.toDouble()).toFloat())
        return Triple(path, tw, r)
    }
    fun textMetrics(l: TextLayer): TextMetrics {
        val p = basePaint(l)
        if (l.curve != 0f) { val (_, tw, r) = arc(l, p); val theta = Math.toRadians(abs(l.curve).coerceIn(1f, 340f).toDouble()); val chord = (2 * r * sin(min(theta / 2, Math.PI / 2))).toFloat(); val sag = (r * (1 - cos(min(theta / 2, Math.PI)))).toFloat()
            return TextMetrics(max(chord, tw * 0.5f) + p.textSize * 0.4f, sag + p.textSize * 1.3f) }
        val lay = layoutFor(l, p); return TextMetrics(lay.width.toFloat(), lay.height.toFloat())
    }

    private fun drawText(c: Canvas, l: TextLayer) {
        val paint = basePaint(l)
        if (l.curve != 0f) { drawCurved(c, l, paint); return }
        val lay = layoutFor(l, paint); val w = lay.width.toFloat(); val h = lay.height.toFloat()
        c.save(); c.translate(-w / 2, -h / 2)
        l.highlight?.let { hc -> val bp = Paint(Paint.ANTI_ALIAS_FLAG); bp.color = hc; val pad = l.sizePx * 0.12f
            for (i in 0 until lay.lineCount) { if (lay.getLineEnd(i) - lay.getLineStart(i) <= 0) continue; c.drawRoundRect(lay.getLineLeft(i) - pad, lay.getLineTop(i).toFloat(), lay.getLineRight(i) + pad, lay.getLineBottom(i).toFloat(), pad, pad, bp) } }
        // StaticLayout draws with ITS paint; each effect pass swaps the layout's paint properties via the pass paint.
        val lp = lay.paint
        passes(c, l, paint, RectF(0f, 0f, w, h)) { cv, p -> lp.set(p); lay.draw(cv) }
        c.restore()
    }

    private fun drawCurved(c: Canvas, l: TextLayer, paint: TextPaint) {
        val (path, tw, _) = arc(l, paint); val pathLen = PathMeasure(path, false).length; val off = max(0f, (pathLen - tw) / 2)
        val text = displayText(l).replace('\n', ' ').ifEmpty { " " }
        val bounds = RectF(-tw / 2, -l.sizePx, tw / 2, l.sizePx)
        // shift so the visual centre of the arc sits at the layer origin
        val tm = textMetrics(l); c.save(); c.translate(0f, if (l.curve > 0) -tm.height / 2 + l.sizePx * 0.9f else tm.height / 2 - l.sizePx * 0.3f)
        passes(c, l, paint, bounds) { cv, p -> cv.drawTextOnPath(text, path, off, 0f, p) }
        c.restore()
    }

    /** Effect pipeline shared by straight and curved text. [bounds] = area used to place gradients. */
    private fun passes(c: Canvas, l: TextLayer, paint: TextPaint, bounds: RectF, drawOnce: (Canvas, TextPaint) -> Unit) {
        fun fresh(): TextPaint { val p = TextPaint(paint); p.clearShadowLayer(); p.shader = null; p.maskFilter = null; return p }
        l.depth3d?.let { d -> for (i in d.steps downTo 1) { val p = fresh(); p.style = Paint.Style.FILL; p.color = d.color; c.save(); c.translate(d.dx * i, d.dy * i); drawOnce(c, p); c.restore() } }
        l.glow?.let { g -> for (k in 0 until 2) { val p = fresh(); p.style = Paint.Style.FILL; p.color = g.color; p.setShadowLayer(g.radius * (if (k == 0) 1f else 0.5f), 0f, 0f, g.color); drawOnce(c, p) } }
        val o1 = l.outline; val o2 = l.outline2
        if (o2 != null) { val p = fresh(); p.style = Paint.Style.STROKE; p.strokeJoin = Paint.Join.ROUND; p.strokeWidth = 2 * ((o1?.width ?: 0f) + o2.width); p.color = o2.color; l.shadow?.let { p.setShadowLayer(it.blur, it.dx, it.dy, it.color) }; drawOnce(c, p) }
        if (o1 != null) { val p = fresh(); p.style = Paint.Style.STROKE; p.strokeJoin = Paint.Join.ROUND; p.strokeWidth = 2 * o1.width; p.color = o1.color; if (o2 == null) l.shadow?.let { p.setShadowLayer(it.blur, it.dx, it.dy, it.color) }; drawOnce(c, p) }
        if (l.emboss) { val d = max(1f, l.sizePx * 0.012f)
            val hi = fresh(); hi.style = Paint.Style.FILL; hi.color = 0x99FFFFFF.toInt(); c.save(); c.translate(-d, -d); drawOnce(c, hi); c.restore()
            val lo = fresh(); lo.style = Paint.Style.FILL; lo.color = 0x88000000.toInt(); c.save(); c.translate(d, d); drawOnce(c, lo); c.restore() }
        if (!l.outlineOnly) {
            val p = fresh(); p.style = Paint.Style.FILL
            if (l.gradient != null) p.shader = linear(l.gradient, bounds.left, bounds.top, bounds.right, bounds.bottom) else p.color = l.color
            if (o1 == null && o2 == null) l.shadow?.let { p.setShadowLayer(it.blur, it.dx, it.dy, it.color) }
            drawOnce(c, p)
        } else if (o1 == null && o2 == null) {
            val p = fresh(); p.style = Paint.Style.STROKE; p.strokeJoin = Paint.Join.ROUND; p.strokeWidth = max(2f, l.sizePx * 0.025f); p.color = l.color
            if (l.gradient != null) p.shader = linear(l.gradient, bounds.left, bounds.top, bounds.right, bounds.bottom)
            l.shadow?.let { p.setShadowLayer(it.blur, it.dx, it.dy, it.color) }; drawOnce(c, p)
        }
    }
}
