package app.fontlab.ui.screens

import android.graphics.Canvas as NCanvas
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import app.fontlab.design.*
import app.fontlab.ui.*
import app.fontlab.ui.components.*
import app.fontlab.ui.theme.FL
import kotlinx.coroutines.launch

/** Draws a Design with the SAME renderer the exporter uses, scaled to fit the available box. */
@Composable
fun DesignPreview(design: Design, modifier: Modifier = Modifier, renderer: DesignRenderer = LocalContainer.current.renderer(design.id), overlay: (androidx.compose.ui.graphics.drawscope.DrawScope.(Float) -> Unit)? = null) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val s = minOf(constraints.maxWidth.toFloat() / design.width, constraints.maxHeight.toFloat() / design.height)
        val wDp = with(androidx.compose.ui.platform.LocalDensity.current) { (design.width * s).toDp() }; val hDp = with(androidx.compose.ui.platform.LocalDensity.current) { (design.height * s).toDp() }
        Box(Modifier.size(wDp, hDp).clip(RoundedCornerShape(6.dp))) {
            Checkerboard(Modifier.matchParentSize(), cell = 20f)
            androidx.compose.foundation.Canvas(Modifier.matchParentSize()) { drawIntoCanvas { renderer.draw(it.nativeCanvas, design, s); }; overlay?.invoke(this, s) }
        }
    }
}

@Composable
fun PaletteRow(selected: String, onPick: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Palettes.all.forEach { p -> val sel = p.id == selected
            Box(Modifier.size(54.dp).clip(RoundedCornerShape(14.dp)).background(if (p.bg.size == 1) androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(p.bg[0]), Color(p.bg[0]))) else androidx.compose.ui.graphics.Brush.linearGradient(p.bg.map { Color(it) }))
                .border(if (sel) 3.dp else 1.dp, if (sel) Color.White else MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)).clickable { onPick(p.id) }, contentAlignment = Alignment.Center) { Text("Aa", color = Color(p.fg)) } }
    }
}

@Composable
fun QuoteMakerScreen(onBack: () -> Unit, onOpen: (Design) -> Unit) {
    var quote by remember { mutableStateOf("The best way to predict the future is to create it.") }; var author by remember { mutableStateOf("Abraham Lincoln") }
    var style by remember { mutableStateOf(QuoteStyle.MINIMAL) }; var preset by remember { mutableStateOf(CanvasPresets.all[0]) }; var pal by remember { mutableStateOf("midnight") }
    val design = remember(quote, author, style, preset, pal) { QuoteBuilder.build(style, quote, author, preset, Palettes.byId(pal)) }
    ScreenScaffold("Quote maker", onBack) {
        DesignPreview(design, Modifier.fillMaxWidth().height(320.dp))
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(quote, { quote = it.take(400) }, Modifier.fillMaxWidth(), label = { Text("Quote") }, minLines = 2, shape = RoundedCornerShape(16.dp))
        OutlinedTextField(author, { author = it.take(60) }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Author (optional)") }, singleLine = true, shape = RoundedCornerShape(16.dp))
        SectionTitle("Style"); Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { QuoteStyle.entries.forEach { Chip(it.label, style == it) { style = it } } }
        SectionTitle("Colours"); PaletteRow(pal) { pal = it }
        SectionTitle("Canvas"); Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { CanvasPresets.all.take(6).forEach { Chip(it.name.substringBefore(" 1:").substringBefore(" /").substringBefore(" A-"), preset.id == it.id) { preset = it } } }
        Spacer(Modifier.height(16.dp)); GradientButton("Edit & export", { onOpen(design) }, Modifier.fillMaxWidth(), Icons.Filled.Brush); Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun LogoMakerScreen(onBack: () -> Unit, onOpen: (Design) -> Unit, say: (String) -> Unit) {
    var brand by remember { mutableStateOf("Aurora") }; var sub by remember { mutableStateOf("Studio") }; var sym by remember { mutableStateOf("✦") }
    var layout by remember { mutableStateOf(LogoLayout.STACKED) }; var font by remember { mutableStateOf("poppins_bold") }; var pal by remember { mutableStateOf("midnight") }
    var spacing by remember { mutableFloatStateOf(0f) }; var grad by remember { mutableStateOf(true) }; var outline by remember { mutableStateOf(false) }; var transparent by remember { mutableStateOf(true) }
    val design = remember(brand, sub, sym, layout, font, pal, spacing, grad, outline, transparent) { LogoBuilder.build(brand, sub, sym, layout, font, Palettes.byId(pal), spacing, grad, outline, transparent) }
    ScreenScaffold("Logo maker", onBack) {
        DesignPreview(design, Modifier.fillMaxWidth().height(300.dp))
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(brand, { brand = it.take(24) }, Modifier.fillMaxWidth(), label = { Text("Brand name") }, singleLine = true, shape = RoundedCornerShape(16.dp))
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(sub, { sub = it.take(30) }, Modifier.weight(2f), label = { Text("Tagline") }, singleLine = true, shape = RoundedCornerShape(16.dp))
            OutlinedTextField(sym, { sym = it.take(4) }, Modifier.weight(1f), label = { Text("Symbol") }, singleLine = true, shape = RoundedCornerShape(16.dp))
        }
        SectionTitle("Layout"); Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { LogoLayout.entries.forEach { Chip(it.label, layout == it) { layout = it } } }
        SectionTitle("Font"); Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("poppins_bold", "montserrat", "bebas_neue", "playfair_display", "cinzel", "abril_fatface", "space_grotesk", "anton").filter { id -> FontCatalog.all.any { it.id == id } }.forEach { Chip(FontCatalog.byId(it).name, font == it) { font = it } } }
        SectionTitle("Colours"); PaletteRow(pal) { pal = it }
        LabeledSlider("Letter spacing %.2f".format(spacing), spacing, 0f..0.4f) { spacing = it }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("Gradient", grad) { grad = !grad }; Chip("Outline", outline) { outline = !outline }; Chip("Transparent background", transparent) { transparent = !transparent } }
        Spacer(Modifier.height(16.dp)); GradientButton("Edit & export PNG", { onOpen(design) }, Modifier.fillMaxWidth(), Icons.Filled.Brush); Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val c = LocalContainer.current; var open by remember { mutableStateOf<String?>(null) }
    ScreenScaffold("About & licences", onBack) {
        GlassCard(Modifier.fillMaxWidth().padding(top = 6.dp)) { Text("FontLab 1.0", style = MaterialTheme.typography.titleLarge); Spacer(Modifier.height(6.dp))
            Text("An offline typography studio. There is no account, no tracking, no ads and no network access: your text and designs never leave this phone unless you share or export them.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        val prefs by c.prefs.flow.collectAsState(initial = app.fontlab.data.UserPrefs()); val scope = rememberCoroutineScope()
        SectionTitle("Appearance")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { app.fontlab.data.ThemeMode.entries.forEach { m -> Chip(m.name.lowercase().replaceFirstChar { it.uppercase() }, prefs.theme == m) { scope.launch { c.prefs.setTheme(m) } } } }
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Switch(prefs.reduceMotion, { scope.launch { c.prefs.setReduceMotion(it) } }); Spacer(Modifier.width(10.dp)); Text("Reduce motion") }
        SectionTitle("About Unicode styled text")
        Text("Stylish text uses real Unicode characters that look like another font (for example 𝓕𝓸𝓷𝓽). It is not a font, it is not guaranteed to appear the same in every app, and screen readers may read it as individual symbols. Only letters and digits with a genuine equivalent are converted.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SectionTitle("Bundled fonts (${FontCatalog.all.size})")
        Text("Every font is licensed under the SIL Open Font License 1.1 and may be used in exported designs, including commercial use.", style = MaterialTheme.typography.bodySmall, color = FL.Faint)
        Spacer(Modifier.height(8.dp))
        FontCatalog.all.forEach { f -> Column(Modifier.fillMaxWidth().clickable { open = if (open == f.id) null else f.id }.padding(vertical = 8.dp)) {
            Row { Text(f.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge); Icon(if (open == f.id) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = FL.Faint) }
            Text(c.fonts.copyrightLine(f), style = MaterialTheme.typography.bodySmall, color = FL.Faint)
            if (open == f.id) Text(c.fonts.licenseText(f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp)) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline) }
        Spacer(Modifier.height(30.dp))
    }
}
