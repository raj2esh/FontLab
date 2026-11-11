package app.fontlab.design

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** All geometry is in canvas pixels (the design's own resolution), never screen pixels, so preview and export share one coordinate system. */
data class Gradient(val colors: List<Int>, val angleDeg: Float = 0f)
data class Shadow(val color: Int, val dx: Float, val dy: Float, val blur: Float)
data class Outline(val color: Int, val width: Float)
data class Glow(val color: Int, val radius: Float)
data class Depth3d(val color: Int, val steps: Int, val dx: Float, val dy: Float)

enum class ShapeKind { RECT, ROUND_RECT, ELLIPSE, LINE, STAR, HEART, DIAMOND, TRIANGLE }
enum class TextAlign { LEFT, CENTER, RIGHT }

sealed interface Layer {
    val id: String; val name: String; val x: Float; val y: Float; val rotation: Float; val opacity: Float; val visible: Boolean; val locked: Boolean
    fun moved(x: Float, y: Float): Layer; fun rotated(deg: Float): Layer; fun withOpacity(o: Float): Layer; fun named(n: String): Layer; fun withVisible(v: Boolean): Layer; fun withLocked(v: Boolean): Layer
    fun duplicated(offset: Float = 24f): Layer
    /** Axis-aligned half extents of the (unrotated) content box in canvas px; text layers need measurement so the renderer supplies them. */
    fun contentHalfSize(textSize: Pair<Float, Float>?): Pair<Float, Float>
}

data class TextLayer(
    override val id: String = newId(), override val name: String = "Text", val text: String = "Your text",
    val fontId: String = "poppins_bold", val weight: Int = 700, val sizePx: Float = 120f, val color: Int = 0xFFFFFFFF.toInt(), val gradient: Gradient? = null,
    val align: TextAlign = TextAlign.CENTER, val letterSpacing: Float = 0f, val lineSpacing: Float = 1.1f,
    override val x: Float = 540f, override val y: Float = 540f, override val rotation: Float = 0f, override val opacity: Float = 1f,
    val boxWidth: Float = 0f, val shadow: Shadow? = null, val outline: Outline? = null, val outline2: Outline? = null, val glow: Glow? = null,
    val highlight: Int? = null, val curve: Float = 0f, val vertical: Boolean = false, val depth3d: Depth3d? = null, val outlineOnly: Boolean = false, val emboss: Boolean = false,
    override val visible: Boolean = true, override val locked: Boolean = false
) : Layer {
    override fun moved(x: Float, y: Float) = copy(x = x, y = y); override fun rotated(deg: Float) = copy(rotation = deg); override fun withOpacity(o: Float) = copy(opacity = o.coerceIn(0f, 1f))
    override fun named(n: String) = copy(name = n); override fun withVisible(v: Boolean) = copy(visible = v); override fun withLocked(v: Boolean) = copy(locked = v)
    override fun duplicated(offset: Float) = copy(id = newId(), name = "$name copy", x = x + offset, y = y + offset)
    override fun contentHalfSize(textSize: Pair<Float, Float>?) = (textSize ?: (sizePx * max(1, text.length) * 0.55f to sizePx * 1.2f)).let { it.first / 2 to it.second / 2 }
}

data class ShapeLayer(
    override val id: String = newId(), override val name: String = "Shape", val kind: ShapeKind = ShapeKind.ROUND_RECT, val w: Float = 400f, val h: Float = 240f,
    override val x: Float = 540f, override val y: Float = 540f, override val rotation: Float = 0f, override val opacity: Float = 1f,
    val fill: Int? = 0xFFA855F7.toInt(), val gradient: Gradient? = null, val stroke: Outline? = null, val cornerRadius: Float = 32f, val shadow: Shadow? = null,
    override val visible: Boolean = true, override val locked: Boolean = false
) : Layer {
    override fun moved(x: Float, y: Float) = copy(x = x, y = y); override fun rotated(deg: Float) = copy(rotation = deg); override fun withOpacity(o: Float) = copy(opacity = o.coerceIn(0f, 1f))
    override fun named(n: String) = copy(name = n); override fun withVisible(v: Boolean) = copy(visible = v); override fun withLocked(v: Boolean) = copy(locked = v)
    override fun duplicated(offset: Float) = copy(id = newId(), name = "$name copy", x = x + offset, y = y + offset)
    override fun contentHalfSize(textSize: Pair<Float, Float>?) = w / 2 to h / 2
}

/** A picked image placed on the canvas. [file] is a PNG/JPEG stored next to the design JSON (the picker URI is never kept). */
data class ImageLayer(
    override val id: String = newId(), override val name: String = "Image", val file: String = "", val w: Float = 400f, val h: Float = 400f,
    override val x: Float = 540f, override val y: Float = 540f, override val rotation: Float = 0f, override val opacity: Float = 1f, val cornerRadius: Float = 0f,
    override val visible: Boolean = true, override val locked: Boolean = false
) : Layer {
    override fun moved(x: Float, y: Float) = copy(x = x, y = y); override fun rotated(deg: Float) = copy(rotation = deg); override fun withOpacity(o: Float) = copy(opacity = o.coerceIn(0f, 1f))
    override fun named(n: String) = copy(name = n); override fun withVisible(v: Boolean) = copy(visible = v); override fun withLocked(v: Boolean) = copy(locked = v)
    override fun duplicated(offset: Float) = copy(id = newId(), name = "$name copy", x = x + offset, y = y + offset)
    override fun contentHalfSize(textSize: Pair<Float, Float>?) = w / 2 to h / 2
}

sealed interface Background {
    data class Solid(val color: Int) : Background
    data class Linear(val gradient: Gradient) : Background
    data object Transparent : Background
}

data class Design(
    val id: String = newId(), val name: String = "Untitled", val width: Int = 1080, val height: Int = 1080,
    val background: Background = Background.Solid(0xFF1B1035.toInt()), val layers: List<Layer> = emptyList(),
    val createdAt: Long = 0, val updatedAt: Long = 0, val templateId: String? = null
) {
    fun layer(id: String) = layers.firstOrNull { it.id == id }
    fun replace(l: Layer) = copy(layers = layers.map { if (it.id == l.id) l else it })
    fun remove(id: String) = copy(layers = layers.filter { it.id != id })
    fun add(l: Layer) = copy(layers = layers + l)
    /** Layer order: index 0 is the back. */
    fun moveLayer(id: String, delta: Int): Design { val i = layers.indexOfFirst { it.id == id }; if (i < 0) return this; val j = (i + delta).coerceIn(0, layers.size - 1); if (i == j) return this
        val m = layers.toMutableList(); val l = m.removeAt(i); m.add(j, l); return copy(layers = m) }
}

fun newId(): String = UUID.randomUUID().toString().take(12)

/** Standard canvas sizes. */
data class CanvasPreset(val id: String, val name: String, val w: Int, val h: Int)
object CanvasPresets {
    val all = listOf(CanvasPreset("square", "Square post 1:1", 1080, 1080), CanvasPreset("portrait", "Portrait post 4:5", 1080, 1350), CanvasPreset("story", "Story / Reel 9:16", 1080, 1920),
        CanvasPreset("landscape", "Landscape 16:9", 1920, 1080), CanvasPreset("banner", "Banner 3:1", 1500, 500), CanvasPreset("poster", "Poster A-series 1:1.414", 1240, 1754), CanvasPreset("a4", "A4 print 2480×3508", 2480, 3508))
    const val MIN = 64; const val MAX = 4096
    fun custom(w: Int, h: Int) = CanvasPreset("custom", "Custom", w.coerceIn(MIN, MAX), h.coerceIn(MIN, MAX))
}

/** Export dimensions: [scale] multiplies the canvas size; the result is clamped so one bitmap never exceeds [maxPixels]. */
object ExportMath {
    const val MAX_PIXELS = 36_000_000L        // ~144 MB ARGB, safe on 3 GB phones
    fun size(w: Int, h: Int, scale: Float): Pair<Int, Int> {
        var s = scale.coerceAtLeast(0.05f); val px = w.toDouble() * s * h * s
        if (px > MAX_PIXELS) s *= Math.sqrt(MAX_PIXELS / px).toFloat()
        return max(1, Math.round(w * s)) to max(1, Math.round(h * s))
    }
}

/** Geometry for hit-testing and handles. */
object LayerGeometry {
    /** Corners of the rotated box around (x,y) with half sizes (hw,hh), clockwise from top-left. */
    fun corners(x: Float, y: Float, hw: Float, hh: Float, rotDeg: Float): List<Pair<Float, Float>> {
        val r = Math.toRadians(rotDeg.toDouble()); val c = cos(r).toFloat(); val s = sin(r).toFloat()
        return listOf(-hw to -hh, hw to -hh, hw to hh, -hw to hh).map { (px, py) -> (x + px * c - py * s) to (y + px * s + py * c) }
    }
    fun contains(px: Float, py: Float, x: Float, y: Float, hw: Float, hh: Float, rotDeg: Float, slop: Float = 0f): Boolean {
        val r = Math.toRadians(-rotDeg.toDouble()); val c = cos(r).toFloat(); val s = sin(r).toFloat()
        val dx = px - x; val dy = py - y; val lx = dx * c - dy * s; val ly = dx * s + dy * c
        return abs(lx) <= hw + slop && abs(ly) <= hh + slop
    }
    /** Smallest axis-aligned box containing the rotated layer. */
    fun bounds(x: Float, y: Float, hw: Float, hh: Float, rotDeg: Float): FloatArray { val cs = corners(x, y, hw, hh, rotDeg); return floatArrayOf(cs.minOf { it.first }, cs.minOf { it.second }, cs.maxOf { it.first }, cs.maxOf { it.second }) }
}

/** Linear undo/redo over immutable designs. Pushing after undo discards the redo branch. */
class History(initial: Design, private val limit: Int = 100) {
    private val past = ArrayDeque<Design>(); private val future = ArrayDeque<Design>()
    var current: Design = initial; private set
    val canUndo get() = past.isNotEmpty(); val canRedo get() = future.isNotEmpty()
    /** Records [next] as a new state (ignored if identical). */
    fun push(next: Design) { if (next == current) return; past.addLast(current); while (past.size > limit) past.removeFirst(); current = next; future.clear() }
    /** Replaces the current state without creating an undo step (used while dragging; commit with [push]). */
    fun peek(next: Design) { current = next }
    fun commitFrom(base: Design) { if (base != current) { past.addLast(base); while (past.size > limit) past.removeFirst(); future.clear() } }
    fun undo(): Design? { if (past.isEmpty()) return null; future.addLast(current); current = past.removeLast(); return current }
    fun redo(): Design? { if (future.isEmpty()) return null; past.addLast(current); current = future.removeLast(); return current }
}
