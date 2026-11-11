package app.fontlab

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fontlab.data.*
import app.fontlab.design.*
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class EngineInstrumentedTest {
    private lateinit var ctx: Context; private lateinit var fonts: FontProvider; private lateinit var renderer: DesignRenderer; private lateinit var root: File
    @Before fun setUp() { ctx = ApplicationProvider.getApplicationContext(); fonts = FontProvider(ctx); renderer = DesignRenderer(fonts) { null }; root = File(ctx.cacheDir, "test_designs_${System.nanoTime()}") }
    @After fun tearDown() { root.deleteRecursively() }

    private fun solidDesign(w: Int = 400, h: Int = 300) = Design(width = w, height = h, background = Background.Solid(0xFF102030.toInt()), layers = listOf(TextLayer(text = "Hello", sizePx = 120f, color = 0xFFFFFFFF.toInt(), x = w / 2f, y = h / 2f)))

    @Test fun everyBundledFontLoadsAndHasGlyphs() {
        for (f in FontCatalog.all) { val tf = fonts.typeface(f.id, f.maxWeight); assertNotNull(f.id, tf); val p = android.graphics.Paint().apply { typeface = tf; textSize = 50f }; assertTrue("${f.id} measures text", p.measureText("Hamburgefonts") > 10f) }
    }
    @Test fun variableWeightChangesGlyphWidth() {
        val f = FontCatalog.all.firstOrNull { it.variable } ?: return
        fun w(weight: Int) = android.graphics.Paint().apply { typeface = fonts.typeface(f.id, weight); textSize = 100f }.measureText("Hamburgefonts")
        assertTrue("${f.id} wght axis has an effect", w(f.maxWeight) != w(f.minWeight))
    }
    @Test fun rendererDrawsBackgroundAndText() {
        val bmp = renderer.renderBitmap(solidDesign(), 1f)
        assertEquals(400, bmp.width); assertEquals(0xFF102030.toInt(), bmp.getPixel(2, 2))
        var white = 0; for (y in 0 until bmp.height) for (x in 0 until bmp.width) if ((bmp.getPixel(x, y) and 0xFFFFFF) > 0xE0E0E0) white++
        assertTrue("text pixels drawn", white > 500)
    }
    @Test fun scalingKeepsPreviewAndExportConsistent() {
        val d = solidDesign(); val a = renderer.renderBitmap(d, 1f); val b = renderer.renderBitmap(d, 2f)
        assertEquals(800, b.width); fun cover(bm: Bitmap): Double { var n = 0; for (y in 0 until bm.height step 2) for (x in 0 until bm.width step 2) if ((bm.getPixel(x, y) and 0xFFFFFF) > 0xB0B0B0) n++; return n.toDouble() / ((bm.width / 2) * (bm.height / 2)) }
        assertEquals(cover(a), cover(b), 0.01)
    }
    @Test fun transparentPngKeepsAlphaAndJpegFlattens() = runBlocking {
        val d = solidDesign().copy(background = Background.Transparent)
        val png = Exporter.encode(renderer, d, ExportRequest(ExportFormat.PNG, 1f, transparent = true)); val bp = BitmapFactory.decodeByteArray(png, 0, png.size)
        assertTrue(bp.hasAlpha()); assertEquals(0, bp.getPixel(1, 1) ushr 24)
        val jpg = Exporter.encode(renderer, d, ExportRequest(ExportFormat.JPEG, 1f, transparent = true)); val bj = BitmapFactory.decodeByteArray(jpg, 0, jpg.size)
        assertFalse(bj.hasAlpha()); assertTrue("white flatten", (bj.getPixel(1, 1) and 0xFFFFFF) > 0xF0F0F0)
    }
    @Test fun exportSizeMatchesRequestedScale() = runBlocking {
        val bytes = Exporter.encode(renderer, solidDesign(300, 200), ExportRequest(ExportFormat.PNG, 3f, false)); val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
        assertEquals(900, o.outWidth); assertEquals(600, o.outHeight)
    }
    @Test fun curvedAndEffectTextDrawWithoutCrash() {
        val t = TextLayer(text = "Curved text", curve = 120f, sizePx = 60f, x = 200f, y = 150f, shadow = Shadow(0xFF000000.toInt(), 3f, 3f, 5f), outline = Outline(0xFFFF0000.toInt(), 3f), glow = Glow(0xFF00FF00.toInt(), 20f), depth3d = Depth3d(0xFF0000FF.toInt(), 6, 2f, 2f), gradient = Gradient(listOf(0xFFFF00FF.toInt(), 0xFF00FFFF.toInt()), 45f), highlight = 0xFFFFFF00.toInt())
        val bmp = renderer.renderBitmap(solidDesign().copy(layers = listOf(t, t.copy(curve = 0f, vertical = true, y = 100f, emboss = true, outlineOnly = true))), 1f); assertEquals(400, bmp.width)
    }
    @Test fun unicodeAndHindiTextRenders() {
        val bmp = renderer.renderBitmap(solidDesign().copy(layers = listOf(TextLayer(text = "𝓕𝓸𝓷𝓽 नमस्ते 😀", sizePx = 50f, x = 200f, y = 150f))), 1f)
        var lit = 0; for (y in 0 until bmp.height) for (x in 0 until bmp.width) if (bmp.getPixel(x, y) != 0xFF102030.toInt()) lit++; assertTrue(lit > 300)
    }
    @Test fun storeSaveReopenDuplicateDelete() {
        val store = DesignStore(root); val d = solidDesign().copy(name = "Persist")
        val thumb = renderer.renderBitmap(d, 0.5f); val saved = store.save(d, thumb)
        val re = store.load(saved.id); assertEquals(0, re.skippedLayers); assertEquals(d.layers.size, re.design!!.layers.size); assertEquals("Persist", re.design!!.name); assertTrue(store.thumbFile(saved.id).exists())
        assertEquals(1, store.list().size); val dup = store.duplicate(saved.id)!!; assertEquals(2, store.list().size); assertNotEquals(saved.id, dup.id)
        store.rename(saved.id, "Renamed"); assertEquals("Renamed", store.load(saved.id).design!!.name); store.delete(dup.id); assertEquals(1, store.list().size)
    }
    @Test fun corruptDesignFileIsReportedNotCrashed() {
        val store = DesignStore(root); val d = store.save(solidDesign()); File(root, "${d.id}/design.json").writeText("{ not json"); val r = store.load(d.id); assertNull(r.design); assertNotNull(r.error); store.list()
    }
    @Test fun allTemplatesRenderNonBlank() {
        val repo = TemplateRepository(ctx); assertTrue(repo.index.size >= 18)
        for (t in repo.index) { val d = repo.load(t) ?: fail("${t.id} failed to load").let { return }; val bmp = renderer.renderBitmap(d, 0.25f); val first = bmp.getPixel(0, 0); var diff = 0
            for (y in 0 until bmp.height step 3) for (x in 0 until bmp.width step 3) if (bmp.getPixel(x, y) != first) diff++; assertTrue("${t.id} has visible content", diff > 20) }
    }
    @Test fun symbolsLoadAndSearch() { val s = SymbolLibrary(ctx); assertTrue(s.all.size > 100); assertTrue(s.search("heart").isNotEmpty()); assertTrue(s.search("zzzzqqq").isEmpty()) }
    @Test fun shareUriIsReadableThroughFileProvider() = runBlocking {
        val bytes = Exporter.encode(renderer, solidDesign(), ExportRequest(ExportFormat.PNG, 1f, false))
        val uri = Exporter.cacheUri(ctx, "share_test.png", bytes); assertEquals("content", uri.scheme); assertEquals("${ctx.packageName}.files", uri.authority)
        assertArrayEquals(bytes, ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes() })
    }
    @Test fun importImageCopiesIntoDesignFolderAndScalesDown() {
        val src = File(ctx.cacheDir, "big.png"); android.graphics.Bitmap.createBitmap(3000, 1500, android.graphics.Bitmap.Config.ARGB_8888).also { it.eraseColor(0xFFFF0000.toInt()); src.outputStream().use { o -> it.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o) } }
        val store = DesignStore(root); val name = store.importImage(ctx, "d1", android.net.Uri.fromFile(src))!!
        val bmp = store.loadImage("d1", name)!!; assertTrue("scaled to <=2048: ${bmp.width}", maxOf(bmp.width, bmp.height) <= 2048); assertEquals(2f, bmp.width.toFloat() / bmp.height, 0.05f)
        assertTrue(File(store.imagesDir("d1"), name).exists())
    }
}
