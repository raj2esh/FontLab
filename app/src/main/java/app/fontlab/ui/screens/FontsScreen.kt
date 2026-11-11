package app.fontlab.ui.screens

import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fontlab.data.UserPrefs
import app.fontlab.design.*
import app.fontlab.ui.*
import app.fontlab.ui.components.*
import app.fontlab.ui.theme.FL
import kotlinx.coroutines.launch

/** Compose FontFamily for a bundled font at a weight (variable fonts use the wght axis). */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
fun fontFamilyFor(f: FontInfo, weight: Int, ctx: Context): FontFamily {
    val w = f.clampWeight(weight)
    return FontFamily(if (f.variable) Font(f.assetPath, ctx.assets, FontWeight(w), FontStyle.Normal, FontVariation.Settings(FontVariation.weight(w))) else Font(f.assetPath, ctx.assets, FontWeight(w)))
}

@Composable
fun FontsScreen(onDetail: (String) -> Unit) {
    val c = LocalContainer.current; val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val prefs by c.prefs.flow.collectAsState(initial = UserPrefs())
    var cat by remember { mutableStateOf<FontCategory?>(null) }; var text by remember { mutableStateOf("The quick brown fox") }
    var size by remember { mutableFloatStateOf(30f) }; var weight by remember { mutableFloatStateOf(500f) }; var letter by remember { mutableFloatStateOf(0f) }; var line by remember { mutableFloatStateOf(1.2f) }
    var favOnly by remember { mutableStateOf(false) }; var caps by remember { mutableIntStateOf(0) }   // 0 as typed, 1 UPPER, 2 lower
    val list = FontCatalog.all.filter { (cat == null || it.category == cat) && (!favOnly || it.id in prefs.favFonts) }
    val shown = when (caps) { 1 -> text.uppercase(); 2 -> text.lowercase(); else -> text }
    ScreenScaffold("Fonts", null, scroll = false) {
        OutlinedTextField(text, { text = it.take(120) }, Modifier.fillMaxWidth(), label = { Text("Preview text") }, singleLine = false, maxLines = 2, shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("All", cat == null && !favOnly) { cat = null; favOnly = false }; Chip("★ Favourites", favOnly) { favOnly = !favOnly }
            FontCategory.entries.forEach { k -> Chip(k.label, cat == k) { cat = if (cat == k) null else k } }
        }
        var tuning by remember { mutableStateOf(false) }
        TextButton({ tuning = !tuning }) { Icon(Icons.Filled.Tune, null); Spacer(Modifier.width(6.dp)); Text(if (tuning) "Hide controls" else "Size, weight, spacing") }
        if (tuning) GlassCard(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            LabeledSlider("Size ${size.toInt()} sp", size, 12f..80f) { size = it }; LabeledSlider("Weight ${weight.toInt()}", weight, 100f..900f) { weight = it }
            LabeledSlider("Letter spacing %.2f".format(letter), letter, -0.1f..0.5f) { letter = it }; LabeledSlider("Line spacing %.1f".format(line), line, 0.8f..2f) { line = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("As typed", caps == 0) { caps = 0 }; Chip("UPPERCASE", caps == 1) { caps = 1 }; Chip("lowercase", caps == 2) { caps = 2 } }
            Text("Static fonts have a single weight; variable fonts follow the slider.", style = MaterialTheme.typography.bodySmall, color = FL.Faint, modifier = Modifier.padding(top = 6.dp))
        }
        LazyColumnList(list) { f ->
            GlassCard(Modifier.fillMaxWidth().padding(bottom = 10.dp), onClick = { onDetail(f.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) { Text(f.name, style = MaterialTheme.typography.labelMedium, color = FL.Cyan, modifier = Modifier.weight(1f)); Text(f.category.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = FL.Faint)
                    IconButton({ scope.launch { c.prefs.toggleFavFont(f.id) } }) { Icon(if (f.id in prefs.favFonts) Icons.Filled.Star else Icons.Outlined.StarBorder, "Favourite", tint = if (f.id in prefs.favFonts) Color(0xFFFBBF24) else FL.Faint) } }
                Text(shown.ifBlank { f.name }, style = TextStyle(fontFamily = remember(f.id, weight.toInt()) { fontFamilyFor(f, weight.toInt(), ctx) }, fontSize = size.sp, lineHeight = (size * line).sp, letterSpacing = letter.sp), maxLines = 3)
            }
        }
    }
}

@Composable
fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column { Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant); Slider(value, onChange, valueRange = range) }
}
@Composable
fun <T> ColumnScope.LazyColumnList(items: List<T>, row: @Composable (T) -> Unit) {
    androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 24.dp)) { items(items.size) { row(items[it]) } }
}

@Composable
fun FontDetailScreen(fontId: String, onBack: () -> Unit, onUse: (Design) -> Unit, say: (String) -> Unit) {
    val c = LocalContainer.current; val ctx = LocalContext.current; val f = FontCatalog.byId(fontId); val scope = rememberCoroutineScope()
    val prefs by c.prefs.flow.collectAsState(initial = UserPrefs())
    var w by remember { mutableFloatStateOf(f.clampWeight(500).toFloat()) }
    val fam = remember(f.id, w.toInt()) { fontFamilyFor(f, w.toInt(), ctx) }
    val license = remember(f.id) { c.fonts.licenseText(f) }; var showLicense by remember { mutableStateOf(false) }
    ScreenScaffold(f.name, onBack, actions = { IconButton({ scope.launch { c.prefs.toggleFavFont(f.id) } }) { Icon(if (f.id in prefs.favFonts) Icons.Filled.Star else Icons.Outlined.StarBorder, "Favourite", tint = if (f.id in prefs.favFonts) Color(0xFFFBBF24) else FL.Faint) } }) {
        GlassCard(Modifier.fillMaxWidth().padding(top = 6.dp)) { Text("Aa", style = TextStyle(fontFamily = fam, fontSize = 96.sp, lineHeight = 100.sp)); Text(f.blurb, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        SectionTitle("Details")
        Row(Modifier.fillMaxWidth()) { Stat("Category", f.category.label, Modifier.weight(1f)); Stat("Weights", if (f.variable) "${f.minWeight}–${f.maxWeight} (variable)" else "${f.minWeight} (single)", Modifier.weight(1f)) }
        Spacer(Modifier.height(10.dp)); Row(Modifier.fillMaxWidth()) { Stat("Scripts", f.scripts, Modifier.weight(1f)); Stat("Licence", "SIL OFL 1.1", Modifier.weight(1f)) }
        if (f.variable) { SectionTitle("Weight"); Slider(w, { w = it }, valueRange = f.minWeight.toFloat()..f.maxWeight.toFloat()) }
        SectionTitle("Alphabet")
        Text("ABCDEFGHIJKLM\nNOPQRSTUVWXYZ\nabcdefghijklm\nnopqrstuvwxyz\n0123456789 !?&@#%", style = TextStyle(fontFamily = fam, fontSize = 24.sp, lineHeight = 36.sp))
        SectionTitle("Multilingual")
        Text("Hello · Héllo · नमस्ते दुनिया", style = TextStyle(fontFamily = fam, fontSize = 24.sp))
        Text(if (f.scripts.contains("Devanagari") && !f.scripts.contains("*")) "This font includes Devanagari." else "Characters this font lacks (such as Hindi) are drawn by the system fallback font, so they may look different from the Latin text.", style = MaterialTheme.typography.bodySmall, color = FL.Faint, modifier = Modifier.padding(top = 6.dp))
        SectionTitle("Licence")
        Text(c.fonts.copyrightLine(f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton({ showLicense = !showLicense }) { Text(if (showLicense) "Hide full licence" else "Read full licence") }
        if (showLicense) Text(license, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        GradientButton("Use in a new design", { onUse(Design(name = f.name, layers = listOf(TextLayer(text = f.name, fontId = f.id, weight = w.toInt(), sizePx = 140f)))) }, Modifier.fillMaxWidth(), Icons.Filled.Brush)
        Spacer(Modifier.height(24.dp))
    }
}
@Composable private fun Stat(label: String, value: String, modifier: Modifier) { Column(modifier) { Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = FL.Faint); Text(value, style = MaterialTheme.typography.bodyLarge) } }
