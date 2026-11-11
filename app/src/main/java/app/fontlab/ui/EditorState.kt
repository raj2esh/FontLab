package app.fontlab.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.*
import app.fontlab.data.ExportFormat
import app.fontlab.data.ExportRequest
import app.fontlab.data.Exporter
import app.fontlab.design.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Editing session: immutable Design + History, selection, gesture handling. All geometry in canvas pixels. */
class EditorState(val c: Container, initial: Design, val isNew: Boolean) {
    private val history = History(initial)
    var design by mutableStateOf(initial); private set
    var selectedId by mutableStateOf<String?>(initial.layers.lastOrNull()?.id)
    var dirty by mutableStateOf(isNew); private set
    var askLeave by mutableStateOf(false)
    var canUndo by mutableStateOf(false); private set
    var canRedo by mutableStateOf(false); private set
    var saved by mutableStateOf(!isNew)
    val renderer: DesignRenderer get() = c.renderer(design.id)
    val selected: Layer? get() = selectedId?.let { design.layer(it) }

    private var lastKey: String? = null; private var lastAt = 0L
    private var dragBase: Design? = null
    private fun sync() { design = history.current; canUndo = history.canUndo; canRedo = history.canRedo; dirty = true }

    /** Push a new state. Edits with the same [key] within 900 ms (typing, slider drags) coalesce into one undo step. */
    fun commit(next: Design, key: String? = null) {
        val now = System.currentTimeMillis()
        if (key != null && key == lastKey && now - lastAt < 900 && history.canUndo) history.peek(next) else history.push(next)
        lastKey = key; lastAt = now; sync()
    }
    fun updateSelected(key: String? = null, f: (Layer) -> Layer) { val l = selected ?: return; commit(design.replace(f(l)), key?.let { "$it:${l.id}" }) }
    inline fun <reified T : Layer> updateAs(key: String? = null, crossinline f: (T) -> T) = updateSelected(key) { if (it is T) f(it) else it }
    fun undo() { history.undo(); sync(); fixSel() }
    fun redo() { history.redo(); sync(); fixSel() }
    private fun fixSel() { if (selectedId != null && design.layer(selectedId!!) == null) selectedId = null }

    fun addLayer(l: Layer) { commit(design.add(l)); selectedId = l.id }
    fun addText(text: String = "New text") = addLayer(TextLayer(name = "Text", text = text, x = design.width / 2f, y = design.height / 2f, sizePx = design.width * 0.1f))
    fun addShape(kind: ShapeKind) { val s = design.width * 0.3f; addLayer(ShapeLayer(name = kind.name.lowercase().replaceFirstChar { it.uppercase() }, kind = kind, w = if (kind == ShapeKind.LINE) s * 1.4f else s, h = if (kind == ShapeKind.LINE) 8f else s * 0.75f, x = design.width / 2f, y = design.height / 2f)) }
    fun deleteSelected() { val id = selectedId ?: return; commit(design.remove(id)); selectedId = design.layers.lastOrNull()?.id }
    fun duplicateSelected() { val l = selected ?: return; val d = l.duplicated(design.width * 0.03f); commit(design.add(d)); selectedId = d.id }
    fun moveSelected(delta: Int) { val id = selectedId ?: return; commit(design.moveLayer(id, delta)) }
    fun setBackground(b: Background) = commit(design.copy(background = b))
    fun resize(w: Int, h: Int) {
        val nw = w.coerceIn(CanvasPresets.MIN, CanvasPresets.MAX); val nh = h.coerceIn(CanvasPresets.MIN, CanvasPresets.MAX)
        if (nw == design.width && nh == design.height) return
        val fx = nw.toFloat() / design.width; val fy = nh.toFloat() / design.height; val fs = minOf(fx, fy)
        commit(design.copy(width = nw, height = nh, layers = design.layers.map { l -> when (l) {
            is TextLayer -> l.copy(x = l.x * fx, y = l.y * fy, sizePx = l.sizePx * fs, boxWidth = l.boxWidth * fx)
            is ShapeLayer -> l.copy(x = l.x * fx, y = l.y * fy, w = l.w * fs, h = l.h * fs)
            is ImageLayer -> l.copy(x = l.x * fx, y = l.y * fy, w = l.w * fs, h = l.h * fs) } }))
    }
    fun rename(n: String) = commit(design.copy(name = n.trim().ifEmpty { "Untitled" }), "name")

    // ---- gestures ----
    fun hit(px: Float, py: Float): Layer? = design.layers.asReversed().firstOrNull { l ->
        l.visible && !l.locked && renderer.measure(l).let { (w, h) -> LayerGeometry.contains(px, py, l.x, l.y, w / 2, h / 2, l.rotation, slop = design.width * 0.012f) } }
    private var downMissed = false
    /** A touch that lands on a layer selects it. A touch on empty canvas keeps the current selection (so a pinch/rotate can start outside the layer) and deselects only if it ends as a plain tap. */
    fun touchDown(px: Float, py: Float) { val h = hit(px, py); downMissed = h == null; if (h != null) selectedId = h.id; dragBase = design }
    fun transform(dx: Float, dy: Float, zoom: Float, rotDeg: Float) {
        val l = selected ?: return; if (l.locked) return
        if (downMissed && zoom == 1f && rotDeg == 0f) return          // one-finger drag that started on empty canvas does not move the selected layer
        var n: Layer = l.moved(l.x + dx, l.y + dy)
        if (zoom != 1f) n = when (n) { is TextLayer -> n.copy(sizePx = (n.sizePx * zoom).coerceIn(8f, design.width * 1.5f)); is ShapeLayer -> n.copy(w = (n.w * zoom).coerceIn(8f, design.width * 3f), h = (n.h * zoom).coerceIn(2f, design.width * 3f)); is ImageLayer -> n.copy(w = (n.w * zoom).coerceIn(16f, design.width * 3f), h = (n.h * zoom).coerceIn(16f, design.width * 3f)) }
        if (rotDeg != 0f) n = n.rotated((n.rotation + rotDeg + 360f) % 360f)
        history.peek(design.replace(n)); design = history.current
    }
    fun touchUp(moved: Boolean) { if (!moved && downMissed) selectedId = null; val b = dragBase; dragBase = null; if (moved && b != null) { history.commitFrom(b); lastKey = null; sync() } }
    /** Snap rotation to 0/45/90… when within 4°. */
    fun snapRotation() { val l = selected ?: return; val r = l.rotation; val s = Math.round(r / 45f) * 45f; if (kotlin.math.abs(r - s) < 4f && r != s) { history.peek(design.replace(l.rotated(s % 360f))); design = history.current } }

    // ---- images ----
    suspend fun addImage(ctx: Context, uri: Uri): Boolean {
        val file = withContext(Dispatchers.IO) { c.store.importImage(ctx, design.id, uri) } ?: return false
        val bmp = withContext(Dispatchers.IO) { c.store.loadImage(design.id, file) } ?: return false
        val box = design.width * 0.6f; val s = minOf(box / bmp.width, box / bmp.height)
        addLayer(ImageLayer(name = "Image", file = file, w = bmp.width * s, h = bmp.height * s, x = design.width / 2f, y = design.height / 2f)); return true
    }

    // ---- save / export ----
    suspend fun save(): Boolean = withContext(Dispatchers.Default) {
        try { val thumb = renderer.renderBitmap(design, 420f / maxOf(design.width, design.height), flattenOn = null); c.store.save(design, thumb); thumb.recycle(); c.invalidateThumb(design.id); true } catch (e: Exception) { false }
    }.also { if (it) { dirty = false; saved = true } }
    suspend fun export(req: ExportRequest): ByteArray = Exporter.encode(renderer, design, req)
}
