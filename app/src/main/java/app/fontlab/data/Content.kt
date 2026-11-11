package app.fontlab.data

import android.content.Context
import app.fontlab.design.Design
import app.fontlab.design.DesignJson
import org.json.JSONArray
import org.json.JSONObject

data class TemplateInfo(val id: String, val category: String, val name: String, val file: String)
/** Bundled templates (JSON files under assets/templates, same format as saved projects; see docs/TEMPLATE_FORMAT.md). */
class TemplateRepository(private val ctx: Context) {
    val index: List<TemplateInfo> by lazy { try { val a = JSONArray(ctx.assets.open("templates/index.json").bufferedReader().use { it.readText() }); (0 until a.length()).map { a.getJSONObject(it).let { o -> TemplateInfo(o.getString("id"), o.getString("category"), o.getString("name"), o.getString("file")) } } } catch (e: Exception) { emptyList() } }
    val categories get() = index.map { it.category }.distinct()
    fun load(info: TemplateInfo): Design? = try { DesignJson.fromJson(JSONObject(ctx.assets.open("templates/${info.file}").bufferedReader().use { it.readText() })).design.copy(id = app.fontlab.design.newId(), templateId = info.id) } catch (e: Exception) { null }
}

data class Symbol(val s: String, val name: String, val category: String)
class SymbolLibrary(ctx: Context) {
    val all: List<Symbol> = try { val a = JSONArray(ctx.assets.open("data/symbols.json").bufferedReader().use { it.readText() }); val out = ArrayList<Symbol>()
        for (i in 0 until a.length()) { val c = a.getJSONObject(i); val items = c.getJSONArray("items"); for (j in 0 until items.length()) out += Symbol(items.getJSONObject(j).getString("s"), items.getJSONObject(j).getString("n"), c.getString("category")) }; out } catch (e: Exception) { emptyList() }
    val categories get() = all.map { it.category }.distinct()
    fun search(q: String, category: String? = null): List<Symbol> { val t = q.trim().lowercase(); return all.filter { (category == null || it.category == category) && (t.isEmpty() || it.name.contains(t) || it.category.lowercase().contains(t) || it.s.contains(t)) } }
}
