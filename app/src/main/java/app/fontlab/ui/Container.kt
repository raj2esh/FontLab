package app.fontlab.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import androidx.compose.runtime.staticCompositionLocalOf
import app.fontlab.data.*
import app.fontlab.design.*
import java.io.File

class Container(ctx: Context) {
    val prefs = PrefsStore(ctx); val store = DesignStore(File(ctx.filesDir, "designs")); val fonts = FontProvider(ctx)
    val templates = TemplateRepository(ctx); val symbols = SymbolLibrary(ctx)
    private val imageCache = LruCache<String, Bitmap>(12)
    /** One renderer implementation for everything; pass the design id so image layers can find their files. */
    fun renderer(designId: String? = null) = DesignRenderer(fonts) { file -> designId?.let { id -> imageCache.get("$id/$file") ?: store.loadImage(id, file)?.also { imageCache.put("$id/$file", it) } } }
    private val thumbs = LruCache<String, Bitmap>(48)
    /** Preview bitmap of any design (templates, saved designs) from the same renderer used for export. */
    fun thumbnail(d: Design, maxSide: Int = 420, key: String? = null): Bitmap {
        key?.let { thumbs.get(it)?.let { b -> return b } }
        val s = maxSide.toFloat() / maxOf(d.width, d.height); val bmp = renderer(d.id).renderBitmap(d, s, flattenOn = null)
        key?.let { thumbs.put(it, bmp) }; return bmp
    }
    fun invalidateThumb(key: String) { thumbs.remove(key) }
}
val LocalContainer = staticCompositionLocalOf<Container> { error("no container") }
