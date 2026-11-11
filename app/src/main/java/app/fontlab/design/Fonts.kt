package app.fontlab.design

import android.content.Context
import android.graphics.Typeface
import java.util.concurrent.ConcurrentHashMap

enum class FontCategory(val label: String) { SANS("Sans serif"), SERIF("Serif"), DISPLAY("Display"), HANDWRITING("Handwriting"), MONO("Monospace"), DECORATIVE("Decorative"), MODERN("Modern"), ELEGANT("Elegant") }

/** Bundled font. All are SIL Open Font License 1.1 (see assets/licenses and docs/FONT_LICENSES.md). */
data class FontInfo(val id: String, val name: String, val category: FontCategory, val variable: Boolean, val minWeight: Int, val maxWeight: Int, val licenseFile: String, val scripts: String, val blurb: String) {
    val assetPath get() = "fonts/$id.ttf"
    fun clampWeight(w: Int) = if (variable) w.coerceIn(minWeight, maxWeight) else minWeight
}

object FontCatalog {
    val all = listOf(
        FontInfo("poppins_regular", "Poppins", FontCategory.SANS, false, 400, 400, "poppins_OFL.txt", "Latin, Devanagari", "Geometric sans with friendly round forms."),
        FontInfo("poppins_bold", "Poppins Bold", FontCategory.SANS, false, 700, 700, "poppins_OFL.txt", "Latin, Devanagari", "Heavy cut of Poppins for headlines."),
        FontInfo("inter", "Inter", FontCategory.SANS, true, 100, 900, "inter_OFL.txt", "Latin", "Neutral UI typeface with a full weight range."),
        FontInfo("space_grotesk", "Space Grotesk", FontCategory.MODERN, true, 300, 700, "spacegrotesk_OFL.txt", "Latin", "Quirky grotesque with a techy edge."),
        FontInfo("orbitron", "Orbitron", FontCategory.MODERN, true, 400, 900, "orbitron_OFL.txt", "Latin", "Squared sci-fi display face, popular for gaming names."),
        FontInfo("playfair_display", "Playfair Display", FontCategory.SERIF, true, 400, 900, "playfairdisplay_OFL.txt", "Latin", "High-contrast transitional serif for editorial headlines."),
        FontInfo("cormorant_garamond", "Cormorant Garamond", FontCategory.ELEGANT, true, 300, 700, "cormorantgaramond_OFL.txt", "Latin", "Delicate display Garamond, elegant at large sizes."),
        FontInfo("cinzel", "Cinzel", FontCategory.ELEGANT, true, 400, 900, "cinzel_OFL.txt", "Latin", "Roman inscriptional capitals for titles and logos."),
        FontInfo("bebas_neue", "Bebas Neue", FontCategory.DISPLAY, false, 400, 400, "bebasneue_OFL.txt", "Latin", "Condensed all-caps display face."),
        FontInfo("anton", "Anton", FontCategory.DISPLAY, false, 400, 400, "anton_OFL.txt", "Latin", "Heavy condensed gothic for posters."),
        FontInfo("abril_fatface", "Abril Fatface", FontCategory.DISPLAY, false, 400, 400, "abrilfatface_OFL.txt", "Latin", "Fat-face Didone for big, dramatic titles."),
        FontInfo("righteous", "Righteous", FontCategory.DECORATIVE, false, 400, 400, "righteous_OFL.txt", "Latin", "Art-deco inspired display face."),
        FontInfo("monoton", "Monoton", FontCategory.DECORATIVE, false, 400, 400, "monoton_OFL.txt", "Latin (caps)", "Multi-line neon-tube style for large text."),
        FontInfo("lobster", "Lobster", FontCategory.HANDWRITING, false, 400, 400, "lobster_OFL.txt", "Latin", "Bold connected script."),
        FontInfo("pacifico", "Pacifico", FontCategory.HANDWRITING, false, 400, 400, "pacifico_OFL.txt", "Latin", "Surf-style brush script."),
        FontInfo("dancing_script", "Dancing Script", FontCategory.HANDWRITING, true, 400, 700, "dancingscript_OFL.txt", "Latin", "Lively casual script with a weight axis."),
        FontInfo("caveat", "Caveat", FontCategory.HANDWRITING, true, 400, 700, "caveat_OFL.txt", "Latin", "Natural handwriting."),
        FontInfo("roboto_mono", "Roboto Mono", FontCategory.MONO, true, 100, 700, "robotomono_OFL.txt", "Latin", "Clean monospace for code and technical looks."),
        FontInfo("noto_sans_devanagari", "Noto Sans Devanagari", FontCategory.SANS, true, 100, 900, "notosansdevanagari_OFL.txt", "Devanagari (Hindi, Marathi...), Latin digits", "Complete Devanagari coverage; Latin text falls back to the system font.")
    )
    fun byId(id: String) = all.firstOrNull { it.id == id } ?: all.first { it.id == "poppins_bold" }
    fun byCategory(c: FontCategory) = all.filter { it.category == c }
}

/** Loads bundled typefaces once; variable fonts get their weight through the `wght` axis. Missing glyphs fall back to the system font per run. */
class FontProvider(private val context: Context) {
    private val cache = ConcurrentHashMap<String, Typeface>()
    fun typeface(fontId: String, weight: Int = 400): Typeface {
        val f = FontCatalog.byId(fontId); val w = f.clampWeight(weight)
        return cache.getOrPut("${f.id}@$w") {
            try {
                if (f.variable) Typeface.Builder(context.assets, f.assetPath).setFontVariationSettings("'wght' $w").build() ?: Typeface.DEFAULT
                else Typeface.createFromAsset(context.assets, f.assetPath)
            } catch (e: Exception) { Typeface.DEFAULT }
        }
    }
    fun licenseText(f: FontInfo): String = try { context.assets.open("licenses/${f.licenseFile}").bufferedReader().use { it.readText() } } catch (e: Exception) { "" }
    fun copyrightLine(f: FontInfo): String = licenseText(f).lineSequence().firstOrNull { it.trimStart().startsWith("Copyright", true) }?.trim() ?: "SIL Open Font License 1.1"
}
