package app.fontlab.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fontlab.data.UserPrefs
import app.fontlab.text.StyleGroup
import app.fontlab.text.UnicodeStyles
import app.fontlab.ui.*
import app.fontlab.ui.components.*
import app.fontlab.ui.theme.FL
import kotlinx.coroutines.launch

@Composable
fun StylishScreen(onBack: () -> Unit, say: (String) -> Unit) {
    val c = LocalContainer.current; val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val prefs by c.prefs.flow.collectAsState(initial = UserPrefs())
    var text by remember { mutableStateOf("FontLab") }; var q by remember { mutableStateOf("") }; var group by remember { mutableStateOf<StyleGroup?>(null) }; var favOnly by remember { mutableStateOf(false) }
    val styles = UnicodeStyles.search(q).filter { (group == null || it.group == group) && (!favOnly || it.id in prefs.favStyles) }
    ScreenScaffold("Stylish text", onBack, scroll = false) {
        OutlinedTextField(text, { text = it.take(200) }, Modifier.fillMaxWidth(), label = { Text("Your text") }, maxLines = 3, shape = RoundedCornerShape(16.dp),
            trailingIcon = { if (text.isNotEmpty()) IconButton({ text = "" }) { Icon(Icons.Filled.Close, "Clear") } })
        OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Search styles") }, singleLine = true, leadingIcon = { Icon(Icons.Filled.Search, null) }, shape = RoundedCornerShape(16.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("All", group == null && !favOnly) { group = null; favOnly = false }; Chip("★ Saved", favOnly) { favOnly = !favOnly }
            StyleGroup.entries.forEach { g -> Chip(g.label, group == g) { group = if (group == g) null else g } }
        }
        Text("These are Unicode characters, not a font. They can look different, or show as boxes, in some apps.", style = MaterialTheme.typography.bodySmall, color = FL.Faint)
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (styles.isEmpty()) item { EmptyState(Icons.Filled.SearchOff, "No styles found", "Try a different search or filter.") }
            items(styles, key = { it.id }) { s ->
                val r = remember(s.id, text) { s.apply(text.ifEmpty { "FontLab" }) }
                GlassCard(Modifier.fillMaxWidth().padding(bottom = 10.dp), onClick = { copyText(ctx, r.text); say("Copied: ${s.name}") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(s.name, style = MaterialTheme.typography.labelMedium, color = FL.Cyan, modifier = Modifier.weight(1f))
                        IconButton({ scope.launch { c.prefs.toggleFavStyle(s.id) } }) { Icon(if (s.id in prefs.favStyles) Icons.Filled.Star else Icons.Outlined.StarBorder, "Save style", tint = if (s.id in prefs.favStyles) Color(0xFFFBBF24) else FL.Faint) }
                        IconButton({ shareText(ctx, r.text) }) { Icon(Icons.Filled.Share, "Share") }
                        IconButton({ copyText(ctx, r.text); say("Copied") }) { Icon(Icons.Filled.ContentCopy, "Copy") }
                    }
                    Text(r.text, style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 30.sp))
                    if (r.kept > 0 && r.converted == 0) Text("Nothing here can be converted by this style, so the text is unchanged.", style = MaterialTheme.typography.bodySmall, color = FL.Faint)
                    else if (r.kept > 0) Text("${r.kept} character(s) kept as typed (emoji, other scripts or symbols).", style = MaterialTheme.typography.bodySmall, color = FL.Faint)
                }
            }
        }
    }
}

private data class Limit(val name: String, val max: Int)
@Composable
fun SocialScreen(onBack: () -> Unit, say: (String) -> Unit) {
    val ctx = LocalContext.current
    val limits = listOf(Limit("Instagram bio", 150), Limit("Instagram caption", 2200), Limit("X / Twitter post", 280), Limit("YouTube title", 100), Limit("TikTok caption", 2200), Limit("WhatsApp status", 700), Limit("Discord nickname", 32))
    var lim by remember { mutableStateOf(limits[0]) }; var text by remember { mutableStateOf("") }; var style by remember { mutableStateOf("bold") }
    val styled = remember(text, style) { UnicodeStyles.byId(style)?.apply(text)?.text ?: text }
    val count = UnicodeStyles.clusters(styled).size; val units = styled.codePointCount(0, styled.length)
    val gsh = listOf("bold", "italic", "bold_script", "fraktur", "small_caps", "circled", "monospace", "wide")
    ScreenScaffold("Social tools", onBack) {
        Text("Write once, style it, and check the length for each platform.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { limits.forEach { Chip(it.name, lim == it) { lim = it } } }
        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().heightIn(min = 130.dp), label = { Text("Your text") }, shape = RoundedCornerShape(16.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { gsh.mapNotNull { UnicodeStyles.byId(it) }.forEach { Chip(it.name, style == it.id) { style = it.id } } }
        val over = count > lim.max
        GlassCard(Modifier.fillMaxWidth()) {
            Text(styled.ifEmpty { "Preview" }, style = MaterialTheme.typography.titleMedium, color = if (styled.isEmpty()) FL.Faint else MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(8.dp))
            Text("$count / ${lim.max} characters" + if (over) "  —  ${count - lim.max} over the limit" else "", style = MaterialTheme.typography.labelMedium, color = if (over) FL.Bad else FL.Good)
            LinearProgressIndicator(progress = { (count.toFloat() / lim.max).coerceIn(0f, 1f) }, Modifier.fillMaxWidth().padding(top = 6.dp), color = if (over) FL.Bad else FL.Purple)
            Text("Platforms may count styled characters differently (some count each as 2). Words: ${text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }}  Lines: ${if (text.isEmpty()) 0 else text.lines().size}", style = MaterialTheme.typography.bodySmall, color = FL.Faint, modifier = Modifier.padding(top = 6.dp))
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GradientButton("Copy", { copyText(ctx, styled); say("Copied") }, Modifier.weight(1f), Icons.Filled.ContentCopy, enabled = styled.isNotEmpty())
            GhostButton("Share", { if (styled.isNotEmpty()) shareText(ctx, styled) }, Modifier.weight(1f), Icons.Filled.Share)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun SymbolsScreen(onBack: () -> Unit, say: (String) -> Unit) {
    val c = LocalContainer.current; val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val prefs by c.prefs.flow.collectAsState(initial = UserPrefs())
    var q by remember { mutableStateOf("") }; var cat by remember { mutableStateOf<String?>(null) }; var fav by remember { mutableStateOf(false) }; var tray by remember { mutableStateOf("") }
    val list = c.symbols.search(q, cat).filter { !fav || it.s in prefs.favSymbols }
    ScreenScaffold("Symbols", onBack, scroll = false) {
        GlassCard(Modifier.fillMaxWidth(), padding = PaddingValues(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tray.ifEmpty { "Tap symbols to collect them here" }, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = if (tray.isEmpty()) FL.Faint else MaterialTheme.colorScheme.onSurface, maxLines = 2)
                IconButton({ tray = tray.dropLast(tray.lastOrNull()?.let { if (Character.isLowSurrogate(it)) 2 else 1 } ?: 0) }, enabled = tray.isNotEmpty()) { Icon(Icons.AutoMirrored.Filled.Backspace, "Delete last") }
                IconButton({ copyText(ctx, tray); say("Copied") }, enabled = tray.isNotEmpty()) { Icon(Icons.Filled.ContentCopy, "Copy all") }
            }
        }
        OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Search symbols") }, singleLine = true, leadingIcon = { Icon(Icons.Filled.Search, null) }, shape = RoundedCornerShape(16.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("All", cat == null && !fav) { cat = null; fav = false }; Chip("★ Favourites", fav) { fav = !fav }
            c.symbols.categories.forEach { k -> Chip(k, cat == k) { cat = if (cat == k) null else k } }
        }
        if (prefs.recentSymbols.isNotEmpty() && q.isEmpty() && cat == null && !fav) { Text("RECENT", style = MaterialTheme.typography.labelSmall, color = FL.Faint); Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp)) { prefs.recentSymbols.take(12).forEach { s -> Text(s, Modifier.clickable { tray += s; copyText(ctx, s) }.padding(10.dp), fontSize = 24.sp) } } }
        if (list.isEmpty()) EmptyState(Icons.Filled.SearchOff, "No symbols found", "Try another word, for example \"heart\" or \"arrow\".")
        LazyVerticalGrid(GridCells.Adaptive(56.dp), Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(list, key = { it.s }) { sy ->
                Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)).combinedClickable(onClick = { tray += sy.s; copyText(ctx, sy.s); scope.launch { c.prefs.addRecentSymbol(sy.s) } }, onLongClick = { scope.launch { c.prefs.toggleFavSymbol(sy.s) }; say(if (sy.s in prefs.favSymbols) "Removed from favourites" else "Added to favourites") }), contentAlignment = Alignment.Center) {
                    Text(sy.s, fontSize = 26.sp, textAlign = TextAlign.Center); if (sy.s in prefs.favSymbols) Icon(Icons.Filled.Star, null, Modifier.align(Alignment.TopEnd).padding(3.dp).size(11.dp), tint = Color(0xFFFBBF24)) }
            }
        }
        Text("Tap to copy and collect. Long-press to favourite.", style = MaterialTheme.typography.bodySmall, color = FL.Faint, modifier = Modifier.padding(vertical = 6.dp))
    }
}
