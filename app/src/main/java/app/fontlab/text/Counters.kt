package app.fontlab.text

/** Counting for social tools. Characters are user-perceived characters (grapheme clusters), which is what platforms show in their counters (emoji = 1). */
data class TextCounts(val characters: Int, val charactersNoSpaces: Int, val utf16Length: Int, val words: Int, val lines: Int)
object Counters {
    fun count(s: String): TextCounts {
        val cl = UnicodeStyles.clusters(s)
        val words = s.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        return TextCounts(cl.size, cl.count { it.isNotBlank() }, s.length, words, if (s.isEmpty()) 0 else s.count { it == '\n' } + 1)
    }
}
/** Documented platform limits (they change; shown as guidance, never as a promise). */
data class SocialTarget(val id: String, val name: String, val limit: Int?, val hint: String)
object SocialTargets {
    val all = listOf(
        SocialTarget("ig_bio", "Instagram bio", 150, "Bio is limited to 150 characters."), SocialTarget("ig_caption", "Instagram caption", 2200, "Captions allow up to 2,200 characters; the first lines show before 'more'."),
        SocialTarget("wa_status", "WhatsApp status", 700, "Text statuses are short; formatting differs by app version."), SocialTarget("wa_message", "WhatsApp message", null, "WhatsApp also has its own *bold* and _italic_ markers."),
        SocialTarget("fb_post", "Facebook post", 63206, "Very long posts are allowed; keep the first lines strong."), SocialTarget("yt_title", "YouTube title", 100, "Titles are limited to 100 characters."),
        SocialTarget("yt_desc", "YouTube description", 5000, "Descriptions allow up to 5,000 characters."), SocialTarget("username", "Gaming username", 16, "Many games allow 12-16 characters and block most symbols."),
        SocialTarget("profile", "Profile name", 30, "Profile names are often limited to about 30 characters."), SocialTarget("heading", "Decorative heading", null, "Free-form."))
}
