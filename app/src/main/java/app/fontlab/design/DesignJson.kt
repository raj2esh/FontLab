package app.fontlab.design

import org.json.JSONArray
import org.json.JSONObject

/** Versioned JSON for projects and templates. Parsing is defensive: unknown/missing fields get defaults, bad layers are skipped (and counted). */
object DesignJson {
    const val VERSION = 1
    class ParseResult(val design: Design, val skippedLayers: Int)

    private fun JSONObject.opt(k: String) = if (has(k) && !isNull(k)) get(k) else null
    private fun grad(g: Gradient?) = g?.let { JSONObject().put("colors", JSONArray(it.colors)).put("angle", it.angleDeg.toDouble()) }
    private fun grad(o: JSONObject?) = o?.let { val a = it.getJSONArray("colors"); Gradient((0 until a.length()).map { i -> a.getInt(i) }.ifEmpty { listOf(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt()) }, it.optDouble("angle", 0.0).toFloat()) }
    private fun shadow(s: Shadow?) = s?.let { JSONObject().put("c", it.color).put("dx", it.dx.toDouble()).put("dy", it.dy.toDouble()).put("b", it.blur.toDouble()) }
    private fun shadow(o: JSONObject?) = o?.let { Shadow(it.optInt("c", 0xFF000000.toInt()), it.optDouble("dx", 0.0).toFloat(), it.optDouble("dy", 0.0).toFloat(), it.optDouble("b", 0.0).toFloat()) }
    private fun outline(s: Outline?) = s?.let { JSONObject().put("c", it.color).put("w", it.width.toDouble()) }
    private fun outline(o: JSONObject?) = o?.let { Outline(it.optInt("c", 0xFF000000.toInt()), it.optDouble("w", 2.0).toFloat()) }

    fun toJson(d: Design): JSONObject {
        val layers = JSONArray()
        for (l in d.layers) layers.put(when (l) {
            is TextLayer -> JSONObject().put("type", "text").put("id", l.id).put("name", l.name).put("text", l.text).put("font", l.fontId).put("weight", l.weight).put("size", l.sizePx.toDouble())
                .put("color", l.color).put("gradient", grad(l.gradient)).put("align", l.align.name).put("ls", l.letterSpacing.toDouble()).put("line", l.lineSpacing.toDouble())
                .put("x", l.x.toDouble()).put("y", l.y.toDouble()).put("rot", l.rotation.toDouble()).put("opacity", l.opacity.toDouble()).put("box", l.boxWidth.toDouble())
                .put("shadow", shadow(l.shadow)).put("outline", outline(l.outline)).put("outline2", outline(l.outline2))
                .put("glow", l.glow?.let { JSONObject().put("c", it.color).put("r", it.radius.toDouble()) }).put("highlight", l.highlight).put("curve", l.curve.toDouble()).put("vertical", l.vertical)
                .put("depth", l.depth3d?.let { JSONObject().put("c", it.color).put("n", it.steps).put("dx", it.dx.toDouble()).put("dy", it.dy.toDouble()) }).put("outlineOnly", l.outlineOnly).put("emboss", l.emboss)
                .put("visible", l.visible).put("locked", l.locked)
            is ShapeLayer -> JSONObject().put("type", "shape").put("id", l.id).put("name", l.name).put("kind", l.kind.name).put("w", l.w.toDouble()).put("h", l.h.toDouble())
                .put("x", l.x.toDouble()).put("y", l.y.toDouble()).put("rot", l.rotation.toDouble()).put("opacity", l.opacity.toDouble()).put("fill", l.fill).put("gradient", grad(l.gradient))
                .put("stroke", outline(l.stroke)).put("radius", l.cornerRadius.toDouble()).put("shadow", shadow(l.shadow)).put("visible", l.visible).put("locked", l.locked)
            is ImageLayer -> JSONObject().put("type", "image").put("id", l.id).put("name", l.name).put("file", l.file).put("w", l.w.toDouble()).put("h", l.h.toDouble())
                .put("x", l.x.toDouble()).put("y", l.y.toDouble()).put("rot", l.rotation.toDouble()).put("opacity", l.opacity.toDouble()).put("radius", l.cornerRadius.toDouble()).put("visible", l.visible).put("locked", l.locked)
        })
        val bg = when (val b = d.background) { is Background.Solid -> JSONObject().put("type", "solid").put("color", b.color); is Background.Linear -> JSONObject().put("type", "linear").put("gradient", grad(b.gradient)); Background.Transparent -> JSONObject().put("type", "transparent") }
        return JSONObject().put("version", VERSION).put("id", d.id).put("name", d.name).put("w", d.width).put("h", d.height).put("background", bg).put("layers", layers)
            .put("created", d.createdAt).put("updated", d.updatedAt).put("template", d.templateId)
    }

    fun fromJson(o: JSONObject): ParseResult {
        val w = o.optInt("w", 1080).coerceIn(CanvasPresets.MIN, CanvasPresets.MAX); val h = o.optInt("h", 1080).coerceIn(CanvasPresets.MIN, CanvasPresets.MAX)
        val bo = o.optJSONObject("background")
        val bg = when (bo?.optString("type")) { "linear" -> grad(bo.optJSONObject("gradient"))?.let { Background.Linear(it) } ?: Background.Solid(0xFF1B1035.toInt()); "transparent" -> Background.Transparent; "solid" -> Background.Solid(bo.optInt("color", 0xFF1B1035.toInt())); else -> Background.Solid(0xFF1B1035.toInt()) }
        val arr = o.optJSONArray("layers") ?: JSONArray(); val layers = ArrayList<Layer>(); var skipped = 0
        for (i in 0 until arr.length()) {
            val lo = arr.optJSONObject(i); val l = lo?.let { runCatching { layerFrom(it) }.getOrNull() }
            if (l == null) skipped++ else layers += l
        }
        return ParseResult(Design(o.optString("id", newId()).ifBlank { newId() }, o.optString("name", "Untitled"), w, h, bg, layers, o.optLong("created"), o.optLong("updated"), o.optString("template").ifBlank { null }), skipped)
    }

    private fun layerFrom(o: JSONObject): Layer = when (o.getString("type")) {
        "text" -> TextLayer(o.optString("id", newId()), o.optString("name", "Text"), o.optString("text", ""), o.optString("font", "poppins_bold"), o.optInt("weight", 700), o.optDouble("size", 120.0).toFloat().coerceIn(1f, 4000f),
            o.optInt("color", -1), grad(o.optJSONObject("gradient")), runCatching { TextAlign.valueOf(o.optString("align", "CENTER")) }.getOrDefault(TextAlign.CENTER), o.optDouble("ls", 0.0).toFloat(), o.optDouble("line", 1.1).toFloat(),
            o.optDouble("x", 540.0).toFloat(), o.optDouble("y", 540.0).toFloat(), o.optDouble("rot", 0.0).toFloat(), o.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f), o.optDouble("box", 0.0).toFloat(),
            shadow(o.optJSONObject("shadow")), outline(o.optJSONObject("outline")), outline(o.optJSONObject("outline2")), o.optJSONObject("glow")?.let { Glow(it.optInt("c"), it.optDouble("r", 0.0).toFloat()) },
            if (o.has("highlight") && !o.isNull("highlight")) o.getInt("highlight") else null, o.optDouble("curve", 0.0).toFloat(), o.optBoolean("vertical"),
            o.optJSONObject("depth")?.let { Depth3d(it.optInt("c"), it.optInt("n", 6), it.optDouble("dx", 2.0).toFloat(), it.optDouble("dy", 2.0).toFloat()) }, o.optBoolean("outlineOnly"), o.optBoolean("emboss"), o.optBoolean("visible", true), o.optBoolean("locked"))
        "shape" -> ShapeLayer(o.optString("id", newId()), o.optString("name", "Shape"), runCatching { ShapeKind.valueOf(o.optString("kind")) }.getOrDefault(ShapeKind.RECT), o.optDouble("w", 400.0).toFloat(), o.optDouble("h", 240.0).toFloat(),
            o.optDouble("x", 540.0).toFloat(), o.optDouble("y", 540.0).toFloat(), o.optDouble("rot", 0.0).toFloat(), o.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f), if (o.has("fill") && !o.isNull("fill")) o.getInt("fill") else null,
            grad(o.optJSONObject("gradient")), outline(o.optJSONObject("stroke")), o.optDouble("radius", 32.0).toFloat(), shadow(o.optJSONObject("shadow")), o.optBoolean("visible", true), o.optBoolean("locked"))
        "image" -> ImageLayer(o.optString("id", newId()), o.optString("name", "Image"), o.optString("file"), o.optDouble("w", 400.0).toFloat(), o.optDouble("h", 400.0).toFloat(), o.optDouble("x", 540.0).toFloat(), o.optDouble("y", 540.0).toFloat(),
            o.optDouble("rot", 0.0).toFloat(), o.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f), o.optDouble("radius", 0.0).toFloat(), o.optBoolean("visible", true), o.optBoolean("locked"))
        else -> error("unknown layer type")
    }
}
