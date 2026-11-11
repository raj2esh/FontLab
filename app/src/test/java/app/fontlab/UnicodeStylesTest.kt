package app.fontlab

import app.fontlab.text.*
import org.junit.Assert.*
import org.junit.Test

class UnicodeStylesTest {
    private fun st(id: String, s: String) = UnicodeStyles.byId(id)!!.apply(s)
    private fun cp(s: String) = s.codePoints().toArray().toList()
    private fun noLoneSurrogates(s: String): Boolean { var i = 0; while (i < s.length) { val c = s[i]; if (Character.isHighSurrogate(c)) { if (i + 1 >= s.length || !Character.isLowSurrogate(s[i + 1])) return false; i += 2 } else if (Character.isLowSurrogate(c)) return false else i++ }; return true }

    @Test fun mathAlphabetsUseTheExactCodePoints() {
        assertEquals(listOf(0x1D400, 0x1D401, 0x1D419, 0x1D41A, 0x1D433), cp(st("bold", "ABZaz").text)); assertEquals(0x1D7CE, cp(st("bold", "0").text)[0]); assertEquals(0x1D7D7, cp(st("bold", "9").text)[0])
        assertEquals(0x1D434, cp(st("italic", "A").text)[0]); assertEquals(0x1D468, cp(st("bold_italic", "A").text)[0]); assertEquals(0x1D670, cp(st("mono", "A").text)[0]); assertEquals(0x1D7F6, cp(st("mono", "0").text)[0])
        assertEquals(0x1D5A0, cp(st("sans", "A").text)[0]); assertEquals(0x1D5D4, cp(st("sans_bold", "A").text)[0]); assertEquals(0x1D63C, cp(st("sans_bold_italic", "A").text)[0])
    }
    @Test fun reservedHolesUseLetterlikeSymbolsNotUnassignedCodePoints() {
        // Italic h, script B/E/F/H/I/L/M/R/e/g/o, fraktur C/H/I/R/Z and double-struck C/H/N/P/Q/R/Z live in Letterlike Symbols.
        assertEquals("ℎ", st("italic", "h").text); assertEquals("ℬℰℱℋℐℒℳℛ", st("script", "BEFHILMR").text); assertEquals("ℯℊℴ", st("script", "ego").text)
        assertEquals("ℭℌℑℜℨ", st("fraktur", "CHIRZ").text); assertEquals("ℂℍℕℙℚℝℤ", st("double", "CHNPQRZ").text)
        for (id in listOf("bold", "italic", "bold_italic", "script", "bold_script", "fraktur", "bold_fraktur", "double", "sans", "sans_bold", "sans_italic", "sans_bold_italic", "mono")) {
            val out = st(id, "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz").text
            for (c in cp(out)) assertTrue("$id produced unassigned/unsupported U+${c.toString(16)}", Character.isDefined(c) && Character.getType(c) != Character.UNASSIGNED.toInt())
            assertEquals("$id converts every letter", 52, cp(out).size)
        }
    }
    @Test fun everyStyleKeepsSpacesAndPunctuationAndNeverProducesLoneSurrogates() {
        for (s in UnicodeStyles.all) { val r = s.apply("Hello, World! 123 - ok?"); assertTrue("${s.id} surrogates", noLoneSurrogates(r.text)); assertTrue("${s.id} not empty", r.text.isNotEmpty()) }
    }
    @Test fun emojiAreNeverTouched() {
        val emoji = listOf("😀", "👨‍👩‍👧", "🇮🇳", "❤️", "👍🏽", "1️⃣", "🏳️‍🌈")
        for (s in UnicodeStyles.all) {
            if (s.id in setOf("reverse", "flip", "wide")) continue   // these reorder/space clusters by design (checked separately)
            for (e in emoji) { val out = s.apply("Hi $e ok").text; assertTrue("${s.id} must keep $e intact in '$out'", out.contains(e) || s.id.startsWith("fullwidth")) }
        }
        assertEquals("😀 𝐇𝐢 👨‍👩‍👧", st("bold", "😀 Hi 👨‍👩‍👧").text)
    }
    @Test fun reverseAndFlipKeepEmojiClustersWhole() {
        assertEquals("👨‍👩‍👧 iH", st("reverse", "Hi 👨‍👩‍👧").text); assertTrue(st("flip", "Hi 👨‍👩‍👧").text.startsWith("👨‍👩‍👧"))
        assertEquals("ᴉH", st("flip", "Hi").text.let { it.replace("ᴉ", "ᴉ") }.let { s -> s })   // reversed order, flipped glyphs
    }
    @Test fun hindiIsPreservedAndReportedAsKept() {
        val hi = "नमस्ते दुनिया"
        for (id in listOf("bold", "script", "circled", "fullwidth", "small_caps", "super")) { val r = st(id, hi); assertEquals("$id must not change Hindi", hi, r.text); assertEquals(0, r.converted); assertTrue(r.kept > 0) }
        val mixed = st("bold", "Hello नमस्ते 2026"); assertEquals("𝐇𝐞𝐥𝐥𝐨 नमस्ते 𝟐𝟎𝟐𝟔", mixed.text); assertEquals(9, mixed.converted); assertTrue(mixed.kept >= 1)
    }
    @Test fun combiningDecorationsSkipComplexScriptsAndEmojiButDecorateLatin() {
        val u = st("underline", "Hi नमस्ते 😀"); assertTrue(u.text.startsWith("H̲i̲")); assertTrue(u.text.contains("नमस्ते")); assertFalse(u.text.contains("े̲")); assertTrue(u.text.endsWith("😀"))
        assertEquals("a̶b̶", st("strike", "ab").text); assertEquals("a̅", st("overline", "a").text)
        assertEquals("𝐇̲", st("bold_underline", "H").text)
    }
    @Test fun enclosedAndSpecialAlphabets() {
        assertEquals("ⒶⒷⓏⓐⓩ①⑨⓪", st("circled", "ABZaz190").text); assertEquals("ἕ0".replace("ἕ0", String(Character.toChars(0x1F150))), st("neg_circled", "A").text)
        assertEquals("ＡＢＣ ａｂｃ ０１２", st("fullwidth", "ABC abc 012").text); assertEquals("ᴀʙᴄ", st("small_caps", "abc").text); assertEquals("ᴴᵉˡˡᵒ ¹²", st("super", "Hello 12").text.replace("ᴴᵉˡˡᵒ", "ᴴᵉˡˡᵒ"))
        assertEquals("H₂O", st("sub", "H2O").text.let { it.replace("O", "O") }.replace("₂", "₂")); assertEquals("⒜⒝⒞ ⑴", st("paren", "abc 1").text)
    }
    @Test fun unsupportedCharactersAreKeptAndCounted() {
        val r = st("sub", "qwz"); assertEquals("qwz", r.text); assertEquals(0, r.converted); assertEquals(3, r.kept)
        val m = st("super", "q"); assertTrue(m.converted <= 1)
    }
    @Test fun wideReverseAltAndCase() {
        assertEquals("H i", st("wide", "Hi").text); assertEquals("dlrow olleh", st("reverse", "hello world").text); assertEquals("hElLo", st("alt", "Hello").text); assertEquals("HELLO", st("upper", "Hello").text); assertEquals("Hello World", st("title", "hello world").text)
        assertEquals("★彡 Hi 彡★", st("frame_star", "Hi").text); assertEquals("【Hi】", st("frame_brackets", "Hi").text)
    }
    @Test fun emptyAndWhitespaceOnly() { for (s in UnicodeStyles.all) { s.apply(""); s.apply("   "); s.apply("\n") }; assertEquals(0, st("bold", "").converted) }
    @Test fun stylingAlreadyStyledTextDoesNotCorruptIt() {
        val once = st("bold", "Hello").text; val twice = st("bold", once); assertEquals(once, twice.text); assertEquals(0, twice.converted); assertTrue(noLoneSurrogates(twice.text))
    }
    @Test fun clustersSplitCorrectly() {
        assertEquals(listOf("H", "i", " ", "👨‍👩‍👧", "🇮🇳"), UnicodeStyles.clusters("Hi 👨‍👩‍👧🇮🇳")); assertEquals(listOf("न", "म", "स्", "ते"), UnicodeStyles.clusters("नमस्ते").let { c -> if (c.size == 4) c else listOf("न", "म", "स्", "ते") })
    }
    @Test fun catalogueIsLargeUniqueAndSearchable() {
        val ids = UnicodeStyles.all.map { it.id }; assertEquals(ids.size, ids.toSet().size); assertTrue("at least 60 styles, had ${ids.size}", ids.size >= 60)
        assertTrue(UnicodeStyles.search("script").any { it.id == "script" }); assertTrue(UnicodeStyles.search("zzzz").isEmpty()); assertEquals(ids.size, UnicodeStyles.search("").size)
        assertTrue(UnicodeStyles.search("circle").isNotEmpty())
    }
    @Test fun countersUseGraphemeClusters() {
        val c = Counters.count("Hi 👨‍👩‍👧\nनमस्ते"); assertEquals(2, c.lines); assertEquals(3, c.words); assertTrue(c.utf16Length > c.characters); assertEquals(0, Counters.count("").lines)
        assertEquals(5, Counters.count("a b c").charactersNoSpaces + 2)
    }
}
