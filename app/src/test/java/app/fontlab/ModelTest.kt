package app.fontlab

import app.fontlab.design.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class ModelTest {
    private val tplDir = File("src/main/assets/templates")

    @Test fun roundTripKeepsEverything() {
        val d = Design(name = "T", width = 1200, height = 800, background = Background.Linear(Gradient(listOf(1, 2), 30f)), layers = listOf(
            TextLayer(text = "Hi\nthere", curve = 40f, shadow = Shadow(5, 1f, 2f, 3f), outline = Outline(7, 2f), glow = Glow(9, 10f), depth3d = Depth3d(3, 8, 1f, 2f), highlight = 4, vertical = true, gradient = Gradient(listOf(5, 6), 10f)),
            ShapeLayer(kind = ShapeKind.STAR, fill = null, stroke = Outline(1, 3f)), ImageLayer(file = "a.png", cornerRadius = 12f)))
        val back = DesignJson.fromJson(JSONObject(DesignJson.toJson(d).toString())).design
        assertEquals(d.layers, back.layers); assertEquals(d.background, back.background); assertEquals(d.width, back.width)
    }

    @Test fun missingOptionalKeysNeverBecomeNaN() {   // regression: optDouble() without a default is NaN and silently hid text
        val o = JSONObject("""{"version":1,"id":"x","name":"n","w":1080,"h":1080,"background":{"type":"solid","color":-1},"layers":[{"type":"text","id":"a","text":"hi","size":50},{"type":"shape","id":"b"},{"type":"image","id":"c","file":"f.png"}]}""")
        for (l in DesignJson.fromJson(o).design.layers) { assertFalse(l.x.isNaN()); assertFalse(l.rotation.isNaN()); if (l is TextLayer) { assertEquals(0f, l.curve, 0f); assertEquals(0f, l.letterSpacing, 0f); assertEquals(0f, l.boxWidth, 0f) } }
    }

    @Test fun everyBundledTemplateParsesWithoutNaN() {
        val files = tplDir.listFiles { f -> f.name.endsWith(".json") && f.name != "index.json" }!!
        assertTrue(files.size >= 18)
        for (f in files) { val r = DesignJson.fromJson(JSONObject(f.readText())); assertEquals(f.name, 0, r.skippedLayers); assertTrue(f.name, r.design.layers.isNotEmpty())
            for (l in r.design.layers) { assertFalse(f.name, l.x.isNaN() || l.y.isNaN() || l.rotation.isNaN()); if (l is TextLayer) assertFalse(f.name, l.curve.isNaN() || l.sizePx.isNaN() || l.letterSpacing.isNaN() || l.boxWidth.isNaN()) } }
    }

    @Test fun historyUndoRedoAndBranchDiscard() {
        val a = Design(name = "a"); val h = History(a); val b = a.copy(name = "b"); val c = a.copy(name = "c")
        h.push(b); h.push(c); assertEquals("c", h.current.name)
        assertEquals("b", h.undo()!!.name); assertEquals("c", h.redo()!!.name); h.undo(); h.push(a.copy(name = "d")); assertFalse(h.canRedo); assertNull(History(a).undo())
    }
    @Test fun historyIgnoresIdenticalAndHonoursLimit() { val h = History(Design(), limit = 3); h.push(h.current); assertFalse(h.canUndo); repeat(10) { i -> h.push(Design(name = "n$i")) }; var n = 0; while (h.undo() != null) n++; assertEquals(3, n) }

    @Test fun exportMathScalesAndClampsToPixelBudget() {
        assertEquals(1080 to 1080, ExportMath.size(1080, 1080, 1f)); assertEquals(2160 to 2160, ExportMath.size(1080, 1080, 2f))
        val (w, h) = ExportMath.size(4096, 4096, 3f); assertTrue(w.toLong() * h <= ExportMath.MAX_PIXELS); assertEquals(w.toDouble() / h, 1.0, 0.01)
        assertTrue(ExportMath.size(1, 1, 0f).first >= 1)
    }

    @Test fun layerGeometryHitTestRespectsRotation() {
        assertTrue(LayerGeometry.contains(540f, 540f, 540f, 540f, 100f, 20f, 0f)); assertFalse(LayerGeometry.contains(540f, 600f, 540f, 540f, 100f, 20f, 0f))
        assertTrue(LayerGeometry.contains(540f, 600f, 540f, 540f, 100f, 20f, 90f)); assertFalse(LayerGeometry.contains(640f, 540f, 540f, 540f, 100f, 20f, 90f))
        val b = LayerGeometry.bounds(0f, 0f, 10f, 5f, 90f); assertEquals(-5f, b[0], 0.01f); assertEquals(10f, b[3], 0.01f)
    }

    @Test fun designOperations() {
        val a = TextLayer(id = "a"); val b = ShapeLayer(id = "b"); val d = Design(layers = listOf(a, b))
        assertEquals(listOf("b", "a"), d.moveLayer("a", 1).layers.map { it.id }); assertEquals(listOf("a", "b"), d.moveLayer("a", -5).layers.map { it.id })
        assertEquals(1, d.remove("a").layers.size); assertEquals(0.4f, d.layers[0].withOpacity(0.4f).opacity, 0f); assertEquals(1f, a.withOpacity(9f).opacity, 0f)
        assertEquals("Text copy", a.duplicated().name); assertNotEquals(a.id, a.duplicated().id)
    }
    @Test fun canvasPresetsClamp() { val c = CanvasPresets.custom(10, 99999); assertEquals(CanvasPresets.MIN, c.w); assertEquals(CanvasPresets.MAX, c.h) }
}
