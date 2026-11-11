package app.fontlab.text

/** Result of styling: the text, how many clusters were converted and how many had no styled equivalent and were kept as they were. */
data class Styled(val text: String, val converted: Int, val kept: Int)

enum class StyleGroup(val label: String) { MATH("Math fonts"), ENCLOSED("Enclosed"), DECORATED("Decorated"), SMALL("Small & tiny"), FUN("Fun"), FRAMES("Frames") }

class TextStyle(val id: String, val name: String, val group: StyleGroup, private val fn: (String) -> Styled) {
    fun apply(input: String): Styled = fn(input)
}

/**
 * Unicode "styled text": real Unicode characters that LOOK like another font. It is not a font and renders differently across apps/devices.
 * Rules: only characters that have a genuine equivalent are converted; everything else (emoji, Hindi and other scripts, punctuation, spaces,
 * characters in the reserved holes of the Mathematical Alphanumeric block) is handled explicitly and never corrupted.
 */
object UnicodeStyles {
    // ------------- grapheme clusters -------------
    fun clusters(s: String): List<String> {
        if (s.isEmpty()) return emptyList()
        val bi = java.text.BreakIterator.getCharacterInstance(); bi.setText(s)
        val out = ArrayList<String>(); var start = bi.first(); var end = bi.next()
        while (end != java.text.BreakIterator.DONE) { out += s.substring(start, end); start = end; end = bi.next() }
        return out
    }

    private fun cps(s: String) = s.codePoints().toArray()
    /** Heuristic emoji detection by code point ranges (Character.isEmoji needs API 35). */
    fun isEmojiLike(cluster: String): Boolean = cps(cluster).any { it in 0x1F000..0x1FAFF || it in 0x2600..0x27BF || it == 0xFE0F || it == 0x200D || it == 0x20E3 || it in 0x1F1E6..0x1F1FF || it in 0x2B00..0x2BFF || it in 0x2300..0x23FF }
    /** Scripts that need shaping/combining (Indic, Arabic, Thai ...): decorations built from combining marks are not applied to them. */
    fun isComplexScript(cluster: String): Boolean = cps(cluster).any { it in 0x0590..0x08FF || it in 0x0900..0x0DFF || it in 0x0E00..0x0EFF || it in 0x1000..0x109F || it in 0x1780..0x17FF }
    private fun isAsciiLetter(c: Int) = c in 'A'.code..'Z'.code || c in 'a'.code..'z'.code
    private fun isAsciiDigit(c: Int) = c in '0'.code..'9'.code

    // ------------- map-based styles -------------
    private fun mapStyle(map: Map<Int, String>): (String) -> Styled = { input ->
        var conv = 0; var kept = 0; val sb = StringBuilder()
        for (cl in clusters(input)) {
            val cp = cl.codePointAt(0); val m = if (cl.length == Character.charCount(cp)) map[cp] else null
            if (m != null) { sb.append(m); conv++ } else { sb.append(cl); if (cl.any { !it.isWhitespace() }) kept++ }
        }
        Styled(sb.toString(), conv, kept)
    }

    /** Builds a map from the ASCII ranges to a Unicode block, with explicit overrides for the reserved holes. */
    private fun alpha(upperBase: Int?, lowerBase: Int?, digitBase: Int? = null, over: Map<Char, String> = emptyMap()): Map<Int, String> {
        val m = HashMap<Int, String>()
        if (upperBase != null) for (i in 0 until 26) m['A'.code + i] = String(Character.toChars(upperBase + i))
        if (lowerBase != null) for (i in 0 until 26) m['a'.code + i] = String(Character.toChars(lowerBase + i))
        if (digitBase != null) for (i in 0 until 10) m['0'.code + i] = String(Character.toChars(digitBase + i))
        for ((k, v) in over) m[k.code] = v
        return m
    }
    private fun pairs(from: String, to: List<String>): Map<Int, String> { val m = HashMap<Int, String>(); from.forEachIndexed { i, c -> m[c.code] = to[i] }; return m }
    private fun chars(s: String) = s.map { it.toString() }

    // reserved-hole replacements (Letterlike Symbols block)
    private val italicOver = mapOf('h' to "ℎ")
    private val scriptOver = mapOf('B' to "ℬ", 'E' to "ℰ", 'F' to "ℱ", 'H' to "ℋ", 'I' to "ℐ", 'L' to "ℒ", 'M' to "ℳ", 'R' to "ℛ", 'e' to "ℯ", 'g' to "ℊ", 'o' to "ℴ")
    private val frakturOver = mapOf('C' to "ℭ", 'H' to "ℌ", 'I' to "ℑ", 'R' to "ℜ", 'Z' to "ℨ")
    private val doubleOver = mapOf('C' to "ℂ", 'H' to "ℍ", 'N' to "ℕ", 'P' to "ℙ", 'Q' to "ℚ", 'R' to "ℝ", 'Z' to "ℤ")

    val bold = alpha(0x1D400, 0x1D41A, 0x1D7CE)
    val italic = alpha(0x1D434, 0x1D44E, null, italicOver)
    val boldItalic = alpha(0x1D468, 0x1D482)
    val script = alpha(0x1D49C, 0x1D4B6, null, scriptOver)
    val boldScript = alpha(0x1D4D0, 0x1D4EA)
    val fraktur = alpha(0x1D504, 0x1D51E, null, frakturOver)
    val boldFraktur = alpha(0x1D56C, 0x1D586)
    val doubleStruck = alpha(0x1D538, 0x1D552, 0x1D7D8, doubleOver)
    val sans = alpha(0x1D5A0, 0x1D5BA, 0x1D7E2)
    val sansBold = alpha(0x1D5D4, 0x1D5EE, 0x1D7EC)
    val sansItalic = alpha(0x1D608, 0x1D622)
    val sansBoldItalic = alpha(0x1D63C, 0x1D656)
    val monospace = alpha(0x1D670, 0x1D68A, 0x1D7F6)
    val circled = alpha(0x24B6, 0x24D0, null, ('1'..'9').associateWith { String(Character.toChars(0x2460 + (it - '1'))) } + ('0' to "⓪"))
    val negativeCircled = alpha(0x1F150, 0x1F150)               // upper & lower both map to the filled capitals
    val squared = alpha(0x1F130, 0x1F130)
    val negativeSquared = alpha(0x1F170, 0x1F170)
    val parenthesized = alpha(null, 0x249C, null, ('1'..'9').associateWith { String(Character.toChars(0x2474 + (it - '1'))) })
    val fullwidth: Map<Int, String> = (0x21..0x7E).associateWith { String(Character.toChars(it + 0xFEE0)) }
    private val smallCapsLower = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ"
    val smallCaps = pairs("abcdefghijklmnopqrstuvwxyz", chars(smallCapsLower))
    private val supLower = listOf("ᵃ","ᵇ","ᶜ","ᵈ","ᵉ","ᶠ","ᵍ","ʰ","ⁱ","ʲ","ᵏ","ˡ","ᵐ","ⁿ","ᵒ","ᵖ","𐞥","ʳ","ˢ","ᵗ","ᵘ","ᵛ","ʷ","ˣ","ʸ","ᶻ")
    val superscript = pairs("abcdefghijklmnopqrstuvwxyz", supLower) + pairs("ABDEGHIJKLMNOPRTUVW", chars("ᴬᴮᴰᴱᴳᴴᴵᴶᴷᴸᴹᴺᴼᴾᴿᵀᵁⱽᵂ")) + pairs("0123456789+-=()", chars("⁰¹²³⁴⁵⁶⁷⁸⁹⁺⁻⁼⁽⁾"))
    val subscript = pairs("aehijklmnoprstuvx", chars("ₐₑₕᵢⱼₖₗₘₙₒₚᵣₛₜᵤᵥₓ")) + pairs("0123456789+-=()", chars("₀₁₂₃₄₅₆₇₈₉₊₋₌₍₎"))
    private val flipMap = pairs("abcdefghijklmnopqrstuvwxyz", chars("ɐqɔpǝɟƃɥᴉɾʞlɯuodbɹsʇnʌʍxʎz")) + pairs("ABCDEFGHIJKLMNOPQRSTUVWXYZ", chars("∀ᗺƆᗡƎℲ⅁HIſ⋊˥WNOԀΌᴚS⊥∩ΛMX⅄Z")) + pairs("0123456789.,!?'()[]{}<>_&;", chars("0ƖᄅƐㄣϛ9ㄥ86˙'¡¿,)(][}{><‾⅋؛"))

    // ------------- combining decorations -------------
    private fun combining(mark: Int, base: ((String) -> Styled)? = null): (String) -> Styled = { input ->
        val pre = base?.invoke(input); val src = pre?.text ?: input
        var conv = 0; var kept = 0; val sb = StringBuilder(); val m = String(Character.toChars(mark))
        for (cl in clusters(src)) {
            val cp = cl.codePointAt(0)
            val ok = Character.isLetterOrDigit(cp) && !isEmojiLike(cl) && !isComplexScript(cl)
            sb.append(cl); if (ok) { sb.append(m); conv++ } else if (cl.any { !it.isWhitespace() }) kept++
        }
        Styled(sb.toString(), conv + (pre?.converted ?: 0), kept)
    }
    private fun frame(l: String, r: String): (String) -> Styled = { Styled(l + it + r, 0, 0) }
    private fun transform(fn: (String) -> String): (String) -> Styled = { val o = fn(it); Styled(o, o.length, 0) }

    private fun spaced(): (String) -> Styled = { input -> val cl = clusters(input); Styled(cl.joinToString(" ") { it }.replace("   ", "   "), cl.count { it.isNotBlank() }, 0) }

    private val U = 0x0332; private val DU = 0x0333; private val ST = 0x0336; private val SL = 0x0338; private val OV = 0x0305; private val DOT = 0x0323; private val TILDE = 0x0303

    val all: List<TextStyle> by lazy {
        val l = ArrayList<TextStyle>()
        fun add(id: String, name: String, g: StyleGroup, f: (String) -> Styled) { l += TextStyle(id, name, g, f) }
        add("bold", "Bold", StyleGroup.MATH, mapStyle(bold)); add("italic", "Italic", StyleGroup.MATH, mapStyle(italic)); add("bold_italic", "Bold italic", StyleGroup.MATH, mapStyle(boldItalic))
        add("script", "Script", StyleGroup.MATH, mapStyle(script)); add("bold_script", "Bold script", StyleGroup.MATH, mapStyle(boldScript))
        add("fraktur", "Fraktur", StyleGroup.MATH, mapStyle(fraktur)); add("bold_fraktur", "Bold fraktur", StyleGroup.MATH, mapStyle(boldFraktur))
        add("double", "Double-struck", StyleGroup.MATH, mapStyle(doubleStruck)); add("mono", "Monospace", StyleGroup.MATH, mapStyle(monospace))
        add("sans", "Sans", StyleGroup.MATH, mapStyle(sans)); add("sans_bold", "Sans bold", StyleGroup.MATH, mapStyle(sansBold)); add("sans_italic", "Sans italic", StyleGroup.MATH, mapStyle(sansItalic)); add("sans_bold_italic", "Sans bold italic", StyleGroup.MATH, mapStyle(sansBoldItalic))
        add("circled", "Circled", StyleGroup.ENCLOSED, mapStyle(circled)); add("neg_circled", "Black circles", StyleGroup.ENCLOSED, mapStyle(negativeCircled))
        add("squared", "Squared", StyleGroup.ENCLOSED, mapStyle(squared)); add("neg_squared", "Black squares", StyleGroup.ENCLOSED, mapStyle(negativeSquared)); add("paren", "Parenthesized", StyleGroup.ENCLOSED, mapStyle(parenthesized))
        add("fullwidth", "Fullwidth", StyleGroup.SMALL, mapStyle(fullwidth)); add("small_caps", "Small caps", StyleGroup.SMALL, mapStyle(smallCaps))
        add("super", "Superscript", StyleGroup.SMALL, mapStyle(superscript)); add("sub", "Subscript", StyleGroup.SMALL, mapStyle(subscript))
        add("underline", "Underline", StyleGroup.DECORATED, combining(U)); add("dbl_underline", "Double underline", StyleGroup.DECORATED, combining(DU)); add("strike", "Strikethrough", StyleGroup.DECORATED, combining(ST))
        add("slash", "Slashed", StyleGroup.DECORATED, combining(SL)); add("overline", "Overline", StyleGroup.DECORATED, combining(OV)); add("dotted", "Dotted below", StyleGroup.DECORATED, combining(DOT)); add("tilde", "Tilde", StyleGroup.DECORATED, combining(TILDE))
        for ((id, nm, m) in listOf(Triple("bold", "Bold", bold), Triple("script", "Script", script), Triple("fraktur", "Fraktur", fraktur), Triple("mono", "Monospace", monospace), Triple("double", "Double-struck", doubleStruck), Triple("sans_bold", "Sans bold", sansBold)))
            { add("${id}_underline", "$nm + underline", StyleGroup.DECORATED, combining(U, mapStyle(m))); add("${id}_strike", "$nm + strikethrough", StyleGroup.DECORATED, combining(ST, mapStyle(m))) }
        add("flip", "Upside down", StyleGroup.FUN) { s -> val cl = clusters(s).reversed(); var c = 0; var k = 0; val sb = StringBuilder(); for (x in cl) { val cp = x.codePointAt(0); val m = if (x.length == 1) flipMap[cp] else null; if (m != null) { sb.append(m); c++ } else { sb.append(x); if (x.isNotBlank()) k++ } }; Styled(sb.toString(), c, k) }
        add("reverse", "Reversed", StyleGroup.FUN, transform { clusters(it).reversed().joinToString("") })
        add("wide", "Wide spacing", StyleGroup.FUN, spaced())
        add("alt", "aLtErNaTiNg", StyleGroup.FUN, transform { s -> var i = 0; clusters(s).joinToString("") { c -> if (c.length == 1 && c[0].isLetter()) { val r = if (i % 2 == 0) c.lowercase() else c.uppercase(); i++; r } else c } })
        add("upper", "UPPERCASE", StyleGroup.FUN, transform { it.uppercase() }); add("lower", "lowercase", StyleGroup.FUN, transform { it.lowercase() })
        add("title", "Title Case", StyleGroup.FUN, transform { s -> s.split(" ").joinToString(" ") { w -> w.replaceFirstChar { c -> c.titlecase() } } })
        val frames = listOf("star" to ("★彡 " to " 彡★"), "sparkle" to ("✦ " to " ✦"), "heart" to ("♡ " to " ♡"), "brackets" to ("【" to "】"), "corner" to ("「" to "」"), "dquote" to ("『" to "』"),
            "flower" to ("✿ " to " ✿"), "wave" to ("~•~ " to " ~•~"), "dots" to ("•°¯`•• " to " ••´¯°•"), "crown" to ("♛ " to " ♛"), "arrows" to ("»» " to " ««"), "fire" to ("🔥 " to " 🔥"), "kiss" to ("꧁" to "꧂"), "bars" to ("▁▂▃ " to " ▃▂▁"), "leaf" to ("❦ " to " ❦"), "diamond" to ("◆ " to " ◆"), "moon" to ("☾ " to " ☽"), "peace" to ("☮ " to " ☮"))
        val names = mapOf("star" to "Stars", "sparkle" to "Sparkles", "heart" to "Hearts", "brackets" to "Lenticular", "corner" to "Corner brackets", "dquote" to "White corner", "flower" to "Flowers", "wave" to "Waves", "dots" to "Dotted", "crown" to "Crowns", "arrows" to "Arrows", "fire" to "Fire", "kiss" to "Kiss", "bars" to "Bars", "leaf" to "Leaves", "diamond" to "Diamonds", "moon" to "Moons", "peace" to "Peace")
        for ((id, p) in frames) add("frame_$id", names[id]!!, StyleGroup.FRAMES, frame(p.first, p.second))
        for ((id, nm, m) in listOf(Triple("bold", "Bold", bold), Triple("script", "Script", script), Triple("fraktur", "Fraktur", fraktur)))
            add("${id}_star_frame", "$nm in stars", StyleGroup.FRAMES) { s -> val r = mapStyle(m)(s); Styled("★彡 ${r.text} 彡★", r.converted, r.kept) }
        l
    }
    fun byId(id: String) = all.firstOrNull { it.id == id }
    fun search(q: String): List<TextStyle> { val t = q.trim().lowercase(); return if (t.isEmpty()) all else all.filter { it.name.lowercase().contains(t) || it.id.contains(t) || it.group.label.lowercase().contains(t) } }
}
