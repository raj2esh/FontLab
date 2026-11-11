package app.fontlab.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fontlab.design.*
import app.fontlab.text.UnicodeStyles
import app.fontlab.ui.*
import app.fontlab.ui.components.*
import app.fontlab.ui.theme.FL

private data class Tile(val title: String, val sub: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val onClick: () -> Unit)

@Composable
fun HomeScreen(onRoute: (Route) -> Unit, onNewDesign: (Design) -> Unit, onOpenSaved: (String) -> Unit, onTab: (Tab) -> Unit) {
    val c = LocalContainer.current; val ctx = LocalContext.current
    val recent = remember { c.store.list().take(8) }
    val pop = remember { listOf("bold_script", "fraktur", "circled", "small_caps", "frame_star").mapNotNull { UnicodeStyles.byId(it) } }
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("FONTLAB", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            IconButton({ onRoute(Route.About) }) { Icon(Icons.Filled.Info, "About and licences") }
        }
        // hero: gradient headline in a bundled display font, glass card with an animated glow border
        val serif = remember { fontFamilyFor(FontCatalog.byId("playfair_display"), 800, ctx) }
        GlassCard(Modifier.fillMaxWidth().padding(top = 8.dp), padding = PaddingValues(22.dp)) {
            GradientText("Make words\nlook alive", androidx.compose.ui.text.TextStyle(fontSize = 52.sp, lineHeight = 54.sp, fontWeight = FontWeight.ExtraBold), family = serif)
            Spacer(Modifier.height(10.dp)); Text("Stylish text, typography posters, quotes and logos. Works fully offline.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GradientButton("Studio", { onNewDesign(Design(name = "Untitled", layers = listOf(TextLayer(text = "Type here", fontId = "playfair_display", weight = 800, sizePx = 150f)))) }, Modifier.weight(1f), Icons.Filled.Brush)
                GhostButton("Stylish text", { onRoute(Route.Stylish) }, Modifier.weight(1f))
            }
        }
        SectionTitle("Create")
        val tiles = listOf(Tile("Stylish text", "69 Unicode styles", Icons.Filled.FormatItalic) { onRoute(Route.Stylish) }, Tile("Quote maker", "Posters & stories", Icons.Filled.FormatQuote) { onRoute(Route.QuoteMaker) },
            Tile("Logo maker", "Transparent PNG", Icons.Filled.Hexagon) { onRoute(Route.LogoMaker) }, Tile("Social tools", "Bios, captions", Icons.Filled.Share) { onRoute(Route.Social) },
            Tile("Symbols", "Search & copy", Icons.Filled.Star) { onRoute(Route.Symbols) }, Tile("Templates", "18 ready designs", Icons.Filled.GridView) { onTab(Tab.TEMPLATES) })
        tiles.chunked(2).forEach { row -> Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { row.forEach { t -> GlassCard(Modifier.weight(1f), onClick = t.onClick) { IconBadge(t.icon, 40); Spacer(Modifier.height(10.dp)); Text(t.title, style = MaterialTheme.typography.titleMedium); Text(t.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } } } }
        SectionTitle("Popular styles", "See all") { onRoute(Route.Stylish) }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) { items(pop) { s -> GlassCard(Modifier.width(210.dp), onClick = { onRoute(Route.Stylish) }) { Text(s.apply("FontLab").text, style = MaterialTheme.typography.headlineSmall, maxLines = 1); Text(s.name, style = MaterialTheme.typography.labelSmall, color = FL.Cyan) } } }
        SectionTitle("Recent designs", if (recent.isNotEmpty()) "My Designs" else null) { onTab(Tab.DESIGNS) }
        if (recent.isEmpty()) GlassCard(Modifier.fillMaxWidth()) { Text("Designs you save appear here. Start with a template or the studio.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        else LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) { items(recent, key = { it.id }) { r -> DesignThumb(r.thumb?.path, r.name, r.width, r.height, Modifier.width(130.dp).clickable { onOpenSaved(r.id) }) } }
        Spacer(Modifier.height(30.dp))
    }
}

@Composable
fun Checkerboard(modifier: Modifier = Modifier, cell: Float = 24f) {
    androidx.compose.foundation.Canvas(modifier) { val a = Color(0xFF2A2547); val b = Color(0xFF1D1A38); drawRect(b); var y = 0f; var r = 0; while (y < size.height) { var x = if (r % 2 == 0) 0f else cell; while (x < size.width) { drawRect(a, androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Size(cell, cell)); x += cell * 2 }; y += cell; r++ } }
}

@Composable
fun DesignThumb(thumbPath: String?, name: String, w: Int, h: Int, modifier: Modifier = Modifier) {
    val bmp by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, thumbPath) { value = thumbPath?.let { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { android.graphics.BitmapFactory.decodeFile(it)?.asImageBitmap() } } }
    Column(modifier) {
        Box(Modifier.fillMaxWidth().aspectRatio(w.toFloat() / h).clip(RoundedCornerShape(14.dp)).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))) { Checkerboard(Modifier.matchParentSize()); bmp?.let { Image(it, name, Modifier.fillMaxSize()) } }
        Text(name, style = MaterialTheme.typography.bodySmall, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
fun StudioScreen(onRoute: (Route) -> Unit, onNewDesign: (Design) -> Unit) {
    var w by remember { mutableStateOf("1080") }; var h by remember { mutableStateOf("1080") }; var preset by remember { mutableStateOf(CanvasPresets.all.first()) }
    ScreenScaffold("Text Studio", null) {
        Text("Layers, effects, shapes, gradients and exports. Pick a canvas and start.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SectionTitle("Canvas")
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { CanvasPresets.all.forEach { p -> Chip(p.name.substringBefore(" 2480"), preset.id == p.id) { preset = p; w = p.w.toString(); h = p.h.toString() } } }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) {
            OutlinedTextField(w, { w = it.filter(Char::isDigit).take(4); preset = CanvasPresets.custom(0, 0) }, Modifier.weight(1f), singleLine = true, label = { Text("Width px") }, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
            OutlinedTextField(h, { h = it.filter(Char::isDigit).take(4); preset = CanvasPresets.custom(0, 0) }, Modifier.weight(1f), singleLine = true, label = { Text("Height px") }, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
        }
        Text("Allowed ${CanvasPresets.MIN}–${CanvasPresets.MAX} px per side.", style = MaterialTheme.typography.bodySmall, color = FL.Faint, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(14.dp))
        GradientButton("Create blank design", { val cw = (w.toIntOrNull() ?: 1080).coerceIn(CanvasPresets.MIN, CanvasPresets.MAX); val ch = (h.toIntOrNull() ?: 1080).coerceIn(CanvasPresets.MIN, CanvasPresets.MAX)
            onNewDesign(Design(name = "Untitled", width = cw, height = ch, layers = listOf(TextLayer(text = "Your text", sizePx = cw * 0.14f, x = cw / 2f, y = ch / 2f)))) }, Modifier.fillMaxWidth(), Icons.Filled.Add)
        SectionTitle("Tools")
        listOf(Triple("Stylish text generator", "Unicode styles: bold, script, fraktur, circled…", Route.Stylish), Triple("Quote & poster maker", "Seven styles, any canvas size", Route.QuoteMaker), Triple("Text logo maker", "Layouts, gradient, transparent export", Route.LogoMaker), Triple("Social media text tools", "Bios, captions, titles with counters", Route.Social), Triple("Symbols library", "224 symbols, search, favourites", Route.Symbols)).forEach { (t, s, r) ->
            GlassCard(Modifier.fillMaxWidth().padding(bottom = 10.dp), onClick = { onRoute(r) }) { Text(t, style = MaterialTheme.typography.titleMedium); Text(s, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        Spacer(Modifier.height(20.dp))
    }
}
