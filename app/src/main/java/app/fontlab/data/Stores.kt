package app.fontlab.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import app.fontlab.design.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

private val Context.dataStore by preferencesDataStore("fontlab_prefs")

enum class ThemeMode { SYSTEM, LIGHT, DARK }
data class UserPrefs(val theme: ThemeMode = ThemeMode.DARK, val favStyles: Set<String> = emptySet(), val favSymbols: Set<String> = emptySet(), val recentSymbols: List<String> = emptyList(), val favFonts: Set<String> = emptySet(), val reduceMotion: Boolean = false, val onboarded: Boolean = false)

class PrefsStore(private val ctx: Context) {
    private val kTheme = stringPreferencesKey("theme"); private val kFavStyles = stringSetPreferencesKey("fav_styles"); private val kFavSymbols = stringSetPreferencesKey("fav_symbols")
    private val kRecent = stringPreferencesKey("recent_symbols"); private val kFavFonts = stringSetPreferencesKey("fav_fonts"); private val kMotion = booleanPreferencesKey("reduce_motion"); private val kOnb = booleanPreferencesKey("onboarded")
    val flow: Flow<UserPrefs> = ctx.dataStore.data.map { p ->
        UserPrefs(runCatching { ThemeMode.valueOf(p[kTheme] ?: "DARK") }.getOrDefault(ThemeMode.DARK), p[kFavStyles] ?: emptySet(), p[kFavSymbols] ?: emptySet(), (p[kRecent] ?: "").split('\u0001').filter { it.isNotEmpty() }, p[kFavFonts] ?: emptySet(), p[kMotion] ?: false, p[kOnb] ?: false)
    }
    suspend fun setTheme(t: ThemeMode) { ctx.dataStore.edit { it[kTheme] = t.name } }
    suspend fun setReduceMotion(b: Boolean) { ctx.dataStore.edit { it[kMotion] = b } }
    suspend fun setOnboarded() { ctx.dataStore.edit { it[kOnb] = true } }
    private suspend fun toggle(key: Preferences.Key<Set<String>>, id: String) { ctx.dataStore.edit { p -> val s = (p[key] ?: emptySet()).toMutableSet(); if (!s.add(id)) s.remove(id); p[key] = s } }
    suspend fun toggleFavStyle(id: String) = toggle(kFavStyles, id); suspend fun toggleFavSymbol(s: String) = toggle(kFavSymbols, s); suspend fun toggleFavFont(id: String) = toggle(kFavFonts, id)
    suspend fun addRecentSymbol(s: String) { ctx.dataStore.edit { p -> val l = ((p[kRecent] ?: "").split('\u0001').filter { it.isNotEmpty() }).toMutableList(); l.remove(s); l.add(0, s); p[kRecent] = l.take(24).joinToString("\u0001") } }
}

data class DesignSummary(val id: String, val name: String, val width: Int, val height: Int, val updatedAt: Long, val thumb: File?)
class LoadResult(val design: Design?, val skippedLayers: Int, val error: String?)

/** Projects live in filesDir/designs/<id>/ (design.json, thumb.png, images/). No database: plain files, written atomically. */
class DesignStore(private val root: File, private val clock: () -> Long = System::currentTimeMillis) {
    init { root.mkdirs() }
    private fun dir(id: String) = File(root, id.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.ifEmpty { "x" })
    fun imagesDir(id: String) = File(dir(id), "images").apply { mkdirs() }
    fun thumbFile(id: String) = File(dir(id), "thumb.png")

    private fun atomicWrite(f: File, bytes: ByteArray) { f.parentFile?.mkdirs(); val t = File(f.parentFile, f.name + ".tmp"); t.writeBytes(bytes); if (!t.renameTo(f)) { f.delete(); if (!t.renameTo(f)) throw java.io.IOException("write ${f.name}") } }

    fun save(d: Design, thumb: Bitmap? = null): Design {
        val now = clock(); val saved = d.copy(createdAt = if (d.createdAt == 0L) now else d.createdAt, updatedAt = now)
        atomicWrite(File(dir(saved.id), "design.json"), DesignJson.toJson(saved).toString().toByteArray())
        if (thumb != null) { val bos = ByteArrayOutputStream(); thumb.compress(Bitmap.CompressFormat.PNG, 90, bos); atomicWrite(thumbFile(saved.id), bos.toByteArray()) }
        return saved
    }
    fun load(id: String): LoadResult {
        val f = File(dir(id), "design.json"); if (!f.exists()) return LoadResult(null, 0, "missing")
        return try { val r = DesignJson.fromJson(JSONObject(f.readText())); LoadResult(r.design, r.skippedLayers, null) } catch (e: Exception) { LoadResult(null, 0, "corrupt") }
    }
    /** Newest first. Corrupt projects are skipped (and counted by [lastCorrupt]) rather than breaking the list. */
    @Volatile var lastCorrupt = 0; private set
    fun list(): List<DesignSummary> {
        var bad = 0; val out = ArrayList<DesignSummary>()
        for (d in root.listFiles().orEmpty().filter { it.isDirectory }) {
            val f = File(d, "design.json"); if (!f.exists()) continue
            try { val o = JSONObject(f.readText()); out += DesignSummary(d.name, o.optString("name", "Untitled"), o.optInt("w", 1080), o.optInt("h", 1080), o.optLong("updated"), File(d, "thumb.png").takeIf { it.exists() }) } catch (e: Exception) { bad++ }
        }
        lastCorrupt = bad; return out.sortedByDescending { it.updatedAt }
    }
    fun rename(id: String, name: String) { val r = load(id).design ?: return; save(r.copy(name = name.trim().ifEmpty { r.name })) ; }
    /** Duplicate = new id, copied images and thumbnail; the original is untouched. */
    fun duplicate(id: String): Design? {
        val r = load(id).design ?: return null; val copy = r.copy(id = newId(), name = r.name + " copy", createdAt = 0)
        File(dir(id), "images").takeIf { it.exists() }?.copyRecursively(imagesDir(copy.id), overwrite = true)
        val saved = save(copy); File(dir(id), "thumb.png").takeIf { it.exists() }?.copyTo(thumbFile(saved.id), overwrite = true); return saved
    }
    fun delete(id: String) { dir(id).deleteRecursively() }
    fun exists(id: String) = File(dir(id), "design.json").exists()
    fun loadImage(id: String, file: String): Bitmap? = try { File(imagesDir(id), File(file).name).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) } } catch (e: Exception) { null } catch (e: OutOfMemoryError) { null }
    /** Stores a picked image (downscaled to at most [maxSide]) inside the project and returns the stored file name. */
    fun importImage(ctx: Context, id: String, uri: Uri, maxSide: Int = 2048): String? = try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }; ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        var sample = 1; while (opts.outWidth / sample > maxSide * 2 || opts.outHeight / sample > maxSide * 2) sample *= 2
        val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
        if (bmp == null) null else { val s = minOf(1f, maxSide.toFloat() / maxOf(bmp.width, bmp.height)); val out = if (s < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * s).toInt(), (bmp.height * s).toInt(), true) else bmp
            val name = "img_${newId()}.png"; File(imagesDir(id), name).outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }; name }
    } catch (e: Exception) { null } catch (e: OutOfMemoryError) { null }
}

enum class ExportFormat(val ext: String, val mime: String) { PNG("png", "image/png"), JPEG("jpg", "image/jpeg") }
data class ExportRequest(val format: ExportFormat, val scale: Float, val transparent: Boolean, val jpegQuality: Int = 95)

object Exporter {
    /** Renders off the main thread. JPEG (no alpha) and non-transparent PNG are flattened onto the design background; transparent PNG keeps alpha. */
    suspend fun encode(renderer: DesignRenderer, d: Design, req: ExportRequest): ByteArray = withContext(Dispatchers.Default) {
        val wantAlpha = req.format == ExportFormat.PNG && req.transparent
        val design = if (wantAlpha) d.copy(background = Background.Transparent) else d
        val flatten = if (!wantAlpha && design.background is Background.Transparent) 0xFFFFFFFF.toInt() else null
        val bmp = renderer.renderBitmap(design, req.scale, flatten)
        try { ByteArrayOutputStream().also { if (req.format == ExportFormat.PNG) bmp.compress(Bitmap.CompressFormat.PNG, 100, it) else bmp.compress(Bitmap.CompressFormat.JPEG, req.jpegQuality.coerceIn(50, 100), it) }.toByteArray() } finally { bmp.recycle() }
    }
    fun fileName(name: String, ext: String, millis: Long): String {
        val safe = name.trim().replace(Regex("[^A-Za-z0-9_-]+"), "-").trim('-').take(32).ifEmpty { "design" }
        val ts = java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss", java.util.Locale.ROOT).format(java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault()))
        return "FontLab_${safe}_$ts.$ext"
    }
    fun cacheUri(ctx: Context, name: String, bytes: ByteArray): Uri {
        val dir = File(ctx.cacheDir, "shared").apply { mkdirs() }; dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 3_600_000 }?.forEach { it.delete() }
        val f = File(dir, name); f.writeBytes(bytes); return FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
    }
    /** Saves into Pictures/FontLab. Needs no permission on Android 10+; on 8-9 the caller falls back to the document picker. */
    suspend fun saveToGallery(ctx: Context, name: String, format: ExportFormat, bytes: ByteArray): Uri? = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext null
        val v = ContentValues().apply { put(MediaStore.Images.Media.DISPLAY_NAME, name); put(MediaStore.Images.Media.MIME_TYPE, format.mime); put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FontLab"); put(MediaStore.Images.Media.IS_PENDING, 1) }
        val r = ctx.contentResolver; val uri = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: return@withContext null
        try { r.openOutputStream(uri)?.use { it.write(bytes) } ?: throw java.io.IOException("stream"); r.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null); uri } catch (e: Exception) { r.delete(uri, null, null); null }
    }
    suspend fun writeTo(ctx: Context, uri: Uri, bytes: ByteArray): Boolean = withContext(Dispatchers.IO) { try { ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) } != null } catch (e: Exception) { false } }
}
