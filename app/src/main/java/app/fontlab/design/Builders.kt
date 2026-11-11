package app.fontlab.design

import android.graphics.Color as C
import kotlin.math.min

data class Palette(val id: String, val name: String, val bg: List<Int>, val fg: Int, val accent: Int, val bgAngle: Float = 90f)
object Palettes {
    private fun c(h: Long) = h.toInt()
    val all = listOf(
        Palette("ivory", "Ivory", listOf(c(0xFFF5EFE6)), c(0xFF17120F), c(0xFFFF4D8D)), Palette("midnight", "Midnight", listOf(c(0xFF0B0A14), c(0xFF1A1033)), c(0xFFF1EEFF), c(0xFFA78BFA)),
        Palette("sunset", "Sunset", listOf(c(0xFFF97316), c(0xFFEC4899)), c(0xFFFFFFFF), c(0xFFFFF7ED), 70f), Palette("aurora", "Aurora", listOf(c(0xFF7C3AED), c(0xFFEC4899), c(0xFFF59E0B)), c(0xFFFFFFFF), c(0xFFFDE68A), 45f),
        Palette("ocean", "Ocean", listOf(c(0xFF0EA5E9), c(0xFF312E81)), c(0xFFFFFFFF), c(0xFF67E8F9), 80f), Palette("forest", "Forest", listOf(c(0xFF14532D), c(0xFF052E16)), c(0xFFF0FDF4), c(0xFF86EFAC)),
        Palette("mono", "Mono", listOf(c(0xFFFFFFFF)), c(0xFF111111), c(0xFF6B7280)), Palette("ink", "Ink", listOf(c(0xFF111111)), c(0xFFFFFFFF), c(0xFFFFE14D)))
    fun byId(id: String) = all.firstOrNull { it.id == id } ?: all.first()
}
fun Palette.background(transparent: Boolean = false): Background = if (transparent) Background.Transparent else if (bg.size == 1) Background.Solid(bg[0]) else Background.Linear(Gradient(bg, bgAngle))

enum class QuoteStyle(val label: String, val fontId: String, val authorFont: String) {
    MINIMAL("Minimal", "playfair_display", "poppins_regular"), ELEGANT("Elegant", "cormorant_garamond", "cinzel"), MOTIVATIONAL("Motivational", "anton", "caveat"),
    DARK("Dark aesthetic", "cormorant_garamond", "dancing_script"), GRADIENT("Gradient", "abril_fatface", "poppins_regular"), EDITORIAL("Editorial", "playfair_display", "bebas_neue"), MODERN("Modern typography", "space_grotesk", "inter")
}

/** Builds a quote poster as an ordinary Design, so it opens in the editor like anything else. All sizes scale with the canvas. */
object QuoteBuilder {
    fun build(style: QuoteStyle, quote: String, author: String, preset: CanvasPreset, palette: Palette): Design {
        val w = preset.w.toFloat(); val h = preset.h.toFloat(); val u = min(w, h) / 1080f; val cx = w / 2
        val q = quote.trim().ifEmpty { "Your quote here" }; val len = q.length
        // shrink for long quotes so they stay inside the canvas
        val fit = when { len < 40 -> 1f; len < 80 -> 0.82f; len < 140 -> 0.66f; else -> 0.52f }
        val layers = ArrayList<Layer>(); val box = w * 0.82f
        fun quoteLayer(size: Float, weight: Int, color: Int = palette.fg, y: Float = h * 0.46f, line: Float = 1.2f, extra: (TextLayer) -> TextLayer = { it }) =
            extra(TextLayer(name = "Quote", text = q, fontId = style.fontId, weight = weight, sizePx = size * u * fit, color = color, x = cx, y = y, boxWidth = box, lineSpacing = line))
        fun authorLayer(size: Float, y: Float, color: Int = palette.accent, spacing: Float = 0f, upper: Boolean = false) = if (author.isBlank()) null else
            TextLayer(name = "Author", text = if (upper) author.trim().uppercase() else author.trim(), fontId = style.authorFont, weight = 500, sizePx = size * u, color = color, x = cx, y = y, letterSpacing = spacing)
        when (style) {
            QuoteStyle.MINIMAL -> { layers += quoteLayer(86f, 600); layers += ShapeLayer(name = "Rule", kind = ShapeKind.RECT, w = 120f * u, h = 6f * u, x = cx, y = h * 0.72f, fill = palette.accent); authorLayer(34f, h * 0.78f, palette.fg, 0.25f, true)?.let { layers += it } }
            QuoteStyle.ELEGANT -> { layers += quoteLayer(104f, 500, line = 1.15f); authorLayer(40f, h * 0.76f, palette.accent, 0.3f, true)?.let { layers += it }
                layers += ShapeLayer(name = "Frame", kind = ShapeKind.RECT, w = w * 0.9f, h = h * 0.9f, x = cx, y = h / 2, fill = null, stroke = Outline(palette.accent, 5f * u), cornerRadius = 0f) }
            QuoteStyle.MOTIVATIONAL -> { layers += quoteLayer(150f, 700, line = 0.98f) { it.copy(text = q.uppercase(), shadow = Shadow(0x66000000, 0f, 8f * u, 18f * u)) }; authorLayer(70f, h * 0.8f, palette.accent)?.let { layers += it } }
            QuoteStyle.DARK -> { layers += ShapeLayer(name = "Moon", kind = ShapeKind.ELLIPSE, w = 150f * u, h = 150f * u, x = cx, y = h * 0.16f, fill = palette.accent, opacity = 0.9f); layers += quoteLayer(120f, 500, line = 1.1f) { it.copy(glow = Glow(palette.accent and 0x00FFFFFF or 0x66000000, 22f * u)) }; authorLayer(60f, h * 0.8f, palette.accent)?.let { layers += it } }
            QuoteStyle.GRADIENT -> { layers += quoteLayer(140f, 700, line = 1f) { it.copy(shadow = Shadow(0x55000000, 0f, 10f * u, 24f * u)) }; authorLayer(40f, h * 0.8f, palette.fg, 0.2f)?.let { layers += it.copy(opacity = 0.9f) } }
            QuoteStyle.EDITORIAL -> { layers += TextLayer(name = "Big mark", text = "“", fontId = "playfair_display", weight = 900, sizePx = 420f * u, color = palette.accent, x = cx, y = h * 0.24f); layers += quoteLayer(76f, 500, y = h * 0.55f); layers += ShapeLayer(name = "Line", kind = ShapeKind.RECT, w = w * 0.8f, h = 3f * u, x = cx, y = h * 0.8f, fill = palette.fg, opacity = 0.5f); authorLayer(46f, h * 0.86f, palette.fg, 0.3f, true)?.let { layers += it } }
            QuoteStyle.MODERN -> { layers += quoteLayer(100f, 700, line = 1.05f) { it.copy(letterSpacing = -0.02f, align = TextAlign.LEFT, x = w * 0.5f) }; layers += ShapeLayer(name = "Dot", kind = ShapeKind.ELLIPSE, w = 40f * u, h = 40f * u, x = w * 0.14f, y = h * 0.8f, fill = palette.accent); authorLayer(36f, h * 0.8f, palette.fg, 0.3f, true)?.let { layers += it.copy(x = w * 0.5f) } }
        }
        return Design(name = "Quote", width = preset.w, height = preset.h, background = palette.background(), layers = layers, templateId = "quote_${style.name.lowercase()}")
    }
}

enum class LogoLayout(val label: String) { STACKED("Stacked"), BADGE("Badge"), MONOGRAM("Monogram"), UNDERLINE("Underline") }
object LogoBuilder {
    fun build(brand: String, subtitle: String, symbol: String, layout: LogoLayout, fontId: String, palette: Palette, letterSpacing: Float, gradient: Boolean, outline: Boolean, transparent: Boolean, size: Int = 1200): Design {
        val s = size.toFloat(); val cx = s / 2; val name = brand.trim().ifEmpty { "Brand" }
        val g = if (gradient) Gradient(listOf(palette.accent, palette.fg), 45f) else null
        val ink = if (gradient) palette.accent else palette.fg
        fun txt(t: String, y: Float, px: Float, fid: String = fontId, w: Int = 700, col: Int = ink, ls: Float = letterSpacing, grad: Gradient? = g) =
            TextLayer(name = t.take(12), text = t, fontId = fid, weight = w, sizePx = px, color = col, gradient = grad, x = cx, y = y, letterSpacing = ls, outline = if (outline) Outline(palette.accent, s * 0.004f) else null, outlineOnly = false)
        val layers = ArrayList<Layer>(); val fitName = (s * 0.72f / (name.length.coerceAtLeast(3) * 0.62f)).coerceIn(s * 0.05f, s * 0.2f)
        val sym = symbol.trim()
        when (layout) {
            LogoLayout.STACKED -> { if (sym.isNotEmpty()) layers += txt(sym, s * 0.34f, s * 0.22f, "noto_sans_devanagari", 400, palette.accent, 0f, null); layers += txt(name, s * 0.58f, fitName); if (subtitle.isNotBlank()) layers += txt(subtitle.uppercase(), s * 0.58f + fitName * 0.95f, s * 0.04f, "poppins_regular", 400, palette.fg.takeIf { !gradient } ?: ink, 0.3f, null) }
            LogoLayout.BADGE -> { layers += ShapeLayer(name = "Badge", kind = ShapeKind.ELLIPSE, w = s * 0.78f, h = s * 0.78f, x = cx, y = s * 0.5f, fill = null, stroke = Outline(palette.accent, s * 0.012f)); layers += ShapeLayer(name = "Inner", kind = ShapeKind.ELLIPSE, w = s * 0.72f, h = s * 0.72f, x = cx, y = s * 0.5f, fill = null, stroke = Outline(palette.fg, s * 0.004f))
                layers += txt(name, s * 0.5f, fitName * 0.8f); if (sym.isNotEmpty()) layers += txt(sym, s * 0.27f, s * 0.1f, "noto_sans_devanagari", 400, palette.accent, 0f, null); if (subtitle.isNotBlank()) layers += txt(subtitle.uppercase(), s * 0.69f, s * 0.04f, "poppins_regular", 400, palette.fg, 0.3f, null) }
            LogoLayout.MONOGRAM -> { val mono = name.split(" ").filter { it.isNotEmpty() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "B" }; layers += ShapeLayer(name = "Tile", kind = ShapeKind.ROUND_RECT, w = s * 0.62f, h = s * 0.62f, x = cx, y = s * 0.42f, fill = palette.accent, cornerRadius = s * 0.12f)
                layers += txt(mono, s * 0.42f, s * 0.34f, fontId, 800, palette.bg.first().let { if (palette.bg.first() == palette.accent) palette.fg else it }, 0f, null); layers += txt(name, s * 0.8f, fitName * 0.6f); if (subtitle.isNotBlank()) layers += txt(subtitle.uppercase(), s * 0.88f, s * 0.035f, "poppins_regular", 400, palette.fg, 0.3f, null) }
            LogoLayout.UNDERLINE -> { layers += txt(name, s * 0.48f, fitName); layers += ShapeLayer(name = "Underline", kind = ShapeKind.RECT, w = s * 0.5f, h = s * 0.012f, x = cx, y = s * 0.48f + fitName * 0.62f, fill = palette.accent); if (subtitle.isNotBlank()) layers += txt(subtitle, s * 0.48f + fitName * 1.05f, s * 0.045f, "poppins_regular", 400, palette.fg, 0.2f, null); if (sym.isNotEmpty()) layers += txt(sym, s * 0.48f - fitName * 1.0f, s * 0.12f, "noto_sans_devanagari", 400, palette.accent, 0f, null) }
        }
        return Design(name = "$name logo", width = size, height = size, background = palette.background(transparent), layers = layers, templateId = "logo_${layout.name.lowercase()}")
    }
}
