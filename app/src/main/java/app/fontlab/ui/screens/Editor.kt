package app.fontlab.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fontlab.data.ExportFormat
import app.fontlab.data.ExportRequest
import app.fontlab.data.Exporter
import app.fontlab.design.*
import app.fontlab.text.UnicodeStyles
import app.fontlab.ui.*
import app.fontlab.ui.components.*
import app.fontlab.ui.theme.FL
import kotlinx.coroutines.launch

private enum class Panel(val label: String, val icon: ImageVector) { TEXT("Text", Icons.Filled.TextFields), FONT("Font", Icons.Filled.FontDownload), COLOR("Colour", Icons.Filled.Palette), EFFECTS("Effects", Icons.Filled.AutoAwesome), ADD("Add", Icons.Filled.AddCircle), LAYERS("Layers", Icons.Filled.Layers), CANVAS("Canvas", Icons.Filled.Crop) }

private val Swatches = listOf(0xFFFFFFFF, 0xFF000000, 0xFFF43F5E, 0xFFFB923C, 0xFFFBBF24, 0xFF34D399, 0xFF22D3EE, 0xFF3B82F6, 0xFF7C3AED, 0xFFA855F7, 0xFFEC4899, 0xFF94A3B8, 0xFF1B1035, 0xFF0F172A).map { it.toInt() }

@Composable
fun EditorScreen(s: EditorState, onClose: () -> Unit, say: (String) -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var panel by remember { mutableStateOf(Panel.TEXT) }; var showExport by remember { mutableStateOf(false) }; var showName by remember { mutableStateOf(false) }
    val sel = s.selected
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) scope.launch { if (!s.addImage(ctx, uri)) say("That image could not be loaded") } }
    LaunchedEffect(sel?.id) { if (sel is TextLayer && panel == Panel.ADD) panel = Panel.TEXT }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton({ if (s.dirty) s.askLeave = true else onClose() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text(s.design.name, Modifier.weight(1f).clickable { showName = true }, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            IconButton({ s.undo() }, enabled = s.canUndo) { Icon(Icons.AutoMirrored.Filled.Undo, "Undo") }
            IconButton({ s.redo() }, enabled = s.canRedo) { Icon(Icons.AutoMirrored.Filled.Redo, "Redo") }
            IconButton({ scope.launch { say(if (s.save()) "Saved to My Designs" else "Could not save") } }) { Icon(Icons.Filled.Save, "Save") }
            TextButton({ showExport = true }) { Text("Export", color = FL.Pink) }
        }
        // canvas
        var viewScale by remember { mutableFloatStateOf(1f) }; val vs by rememberUpdatedState(viewScale); val st by rememberUpdatedState(s)
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
            BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val sc = minOf(constraints.maxWidth.toFloat() / s.design.width, constraints.maxHeight.toFloat() / s.design.height); SideEffect { viewScale = sc }
                val dens = androidx.compose.ui.platform.LocalDensity.current
                Box(Modifier.testTag("canvas").size(with(dens) { (s.design.width * sc).toDp() }, with(dens) { (s.design.height * sc).toDp() }).pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false); st.touchDown(down.position.x / vs, down.position.y / vs); var moved = false
                        do { val ev = awaitPointerEvent(); val z = ev.calculateZoom(); val p = ev.calculatePan(); val r = ev.calculateRotation()
                            if (p != Offset.Zero || z != 1f || r != 0f) { if (!moved && (p.getDistance() < 3f && z == 1f && r == 0f)) continue; moved = true; st.transform(p.x / vs, p.y / vs, z, r); ev.changes.forEach { it.consume() } }
                        } while (ev.changes.any { it.pressed })
                        if (moved) st.snapRotation(); st.touchUp(moved)
                    } }) {
                    DesignPreview(s.design, Modifier.fillMaxSize(), s.renderer, overlay = { k -> SelectionOverlay(s, k) })
                }
            }
        }
        // tool panel
        Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f), shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp), tonalElevation = 0.dp) {
            Column(Modifier.navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 4.dp)) {
                    Panel.entries.forEach { p -> val on = panel == p
                        Column(Modifier.clip(RoundedCornerShape(12.dp)).clickable { panel = p }.padding(horizontal = 14.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(p.icon, p.label, tint = if (on) FL.Pink else FL.Faint); Text(p.label, style = MaterialTheme.typography.labelSmall, color = if (on) MaterialTheme.colorScheme.onBackground else FL.Faint) } }
                }
                Column(Modifier.fillMaxWidth().heightIn(max = 270.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 10.dp)) {
                    when (panel) {
                        Panel.TEXT -> TextPanel(s); Panel.FONT -> FontPanel(s); Panel.COLOR -> ColorPanel(s); Panel.EFFECTS -> EffectsPanel(s)
                        Panel.ADD -> AddPanel(s, onImage = { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }); Panel.LAYERS -> LayersPanel(s); Panel.CANVAS -> CanvasPanel(s)
                    }
                }
            }
        }
    }
    if (s.askLeave) AlertDialog({ s.askLeave = false }, title = { Text("Unsaved changes") }, text = { Text("Save this design before leaving?") },
        confirmButton = { TextButton({ scope.launch { if (s.save()) { s.askLeave = false; onClose() } else say("Could not save") } }) { Text("Save") } },
        dismissButton = { Row { TextButton({ s.askLeave = false; onClose() }) { Text("Discard", color = FL.Bad) }; TextButton({ s.askLeave = false }) { Text("Keep editing") } } })
    if (showName) { var n by remember { mutableStateOf(s.design.name) }; AlertDialog({ showName = false }, title = { Text("Design name") }, text = { OutlinedTextField(n, { n = it.take(60) }, singleLine = true) }, confirmButton = { TextButton({ s.rename(n); showName = false }) { Text("OK") } }, dismissButton = { TextButton({ showName = false }) { Text("Cancel") } }) }
    if (showExport) ExportSheet(s, { showExport = false }, say)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.SelectionOverlay(s: EditorState, k: Float) {
    val l = s.selected ?: return; if (!l.visible) return
    val (w, h) = s.renderer.measure(l); val cs = LayerGeometry.corners(l.x, l.y, w / 2, h / 2, l.rotation).map { Offset(it.first * k, it.second * k) }
    val dash = Stroke(2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
    val p = androidx.compose.ui.graphics.Path().apply { moveTo(cs[0].x, cs[0].y); cs.drop(1).forEach { lineTo(it.x, it.y) }; close() }
    drawPath(p, Color(0xFF22D3EE), style = dash); cs.forEach { drawCircle(Color.White, 6f, it); drawCircle(Color(0xFFEC4899), 4f, it) }
}

@Composable private fun Hint(t: String) = Text(t, style = MaterialTheme.typography.bodySmall, color = FL.Faint, modifier = Modifier.padding(vertical = 8.dp))

@Composable private fun TextPanel(s: EditorState) {
    val l = s.selected as? TextLayer ?: return Column { Hint("Select a text layer on the canvas, or add one from the Add tab."); GhostButton("Add text", { s.addText() }, icon = Icons.Filled.Add) }
    OutlinedTextField(l.text, { v -> s.updateAs<TextLayer>("text") { it.copy(text = v.take(500)) } }, Modifier.fillMaxWidth().padding(top = 4.dp), label = { Text("Text") }, minLines = 1, maxLines = 4, shape = RoundedCornerShape(14.dp))
    Text("Unicode style", style = MaterialTheme.typography.labelMedium, color = FL.Muted, modifier = Modifier.padding(top = 8.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("bold", "italic", "bold_script", "fraktur", "double_struck", "small_caps", "circled", "monospace", "upper", "lower", "title").mapNotNull { UnicodeStyles.byId(it) }.forEach { st -> AssistChip({ s.updateAs<TextLayer> { it.copy(text = st.apply(it.text).text) } }, { Text(st.name) }) } }
    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextAlign.entries.forEach { a -> Chip(a.name.lowercase().replaceFirstChar { it.uppercase() }, l.align == a) { s.updateAs<TextLayer> { it.copy(align = a) } } }; Chip("Vertical", l.vertical) { s.updateAs<TextLayer> { it.copy(vertical = !it.vertical) } } }
    LabeledSlider("Size ${l.sizePx.toInt()} px", l.sizePx, 16f..(s.design.width * 0.6f)) { v -> s.updateAs<TextLayer>("size") { it.copy(sizePx = v) } }
    LabeledSlider("Letter spacing %.2f".format(l.letterSpacing), l.letterSpacing, -0.1f..1f) { v -> s.updateAs<TextLayer>("ls") { it.copy(letterSpacing = v) } }
    LabeledSlider("Line spacing %.2f".format(l.lineSpacing), l.lineSpacing, 0.7f..2.5f) { v -> s.updateAs<TextLayer>("line") { it.copy(lineSpacing = v) } }
    LabeledSlider("Rotation ${l.rotation.toInt()}°", l.rotation, 0f..359f) { v -> s.updateAs<TextLayer>("rot") { it.copy(rotation = v) } }
}

@Composable private fun FontPanel(s: EditorState) {
    val l = s.selected as? TextLayer ?: return Hint("Select a text layer to change its font.")
    val ctx = LocalContext.current; var cat by remember { mutableStateOf<FontCategory?>(null) }
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("All", cat == null) { cat = null }; FontCategory.entries.forEach { k -> Chip(k.label, cat == k) { cat = if (cat == k) null else k } } }
    val f = FontCatalog.byId(l.fontId); if (f.variable) LabeledSlider("Weight ${l.weight}", l.weight.toFloat(), f.minWeight.toFloat()..f.maxWeight.toFloat()) { v -> s.updateAs<TextLayer>("w") { it.copy(weight = v.toInt()) } }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FontCatalog.all.filter { cat == null || it.category == cat }.forEach { ft -> val on = ft.id == l.fontId
            Box(Modifier.clip(RoundedCornerShape(14.dp)).border(if (on) 2.dp else 1.dp, if (on) FL.Pink else MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)).clickable { s.updateAs<TextLayer> { it.copy(fontId = ft.id, weight = ft.clampWeight(it.weight)) } }.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Column { Text("Aa Hello", fontSize = 20.sp, fontFamily = remember(ft.id) { fontFamilyFor(ft, 500, ctx) }); Text(ft.name, style = MaterialTheme.typography.labelSmall, color = FL.Faint) } } } }
}

@Composable private fun ColorSwatches(selected: Int?, onPick: (Int) -> Unit) {
    var hex by remember { mutableStateOf("") }
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Swatches.forEach { c -> Box(Modifier.size(36.dp).clip(CircleShape).background(Color(c)).border(if (c == selected) 3.dp else 1.dp, if (c == selected) FL.Pink else MaterialTheme.colorScheme.outline, CircleShape).clickable { onPick(c) }) }
        OutlinedTextField(hex, { v -> hex = v.filter { it.isLetterOrDigit() }.take(6).uppercase(); if (hex.length == 6) hex.toLongOrNull(16)?.let { onPick((0xFF000000 or it).toInt()) } }, Modifier.width(120.dp), singleLine = true, label = { Text("#HEX") }, shape = RoundedCornerShape(12.dp))
    }
}

@Composable private fun ColorPanel(s: EditorState) {
    when (val l = s.selected) {
        is TextLayer -> {
            Text("Text colour", style = MaterialTheme.typography.labelMedium, color = FL.Muted); ColorSwatches(l.color) { c -> s.updateAs<TextLayer> { it.copy(color = c, gradient = null) } }
            Text("Gradient", style = MaterialTheme.typography.labelMedium, color = FL.Muted)
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("None", l.gradient == null) { s.updateAs<TextLayer> { it.copy(gradient = null) } }
                Palettes.all.forEach { p -> Chip(p.name, l.gradient?.colors?.firstOrNull() == p.accent) { s.updateAs<TextLayer> { it.copy(gradient = Gradient(listOf(p.accent, p.fg), 45f)) } } } }
            l.gradient?.let { g -> LabeledSlider("Angle ${g.angleDeg.toInt()}°", g.angleDeg, 0f..360f) { v -> s.updateAs<TextLayer>("ga") { it.copy(gradient = g.copy(angleDeg = v)) } } }
            LabeledSlider("Opacity ${(l.opacity * 100).toInt()}%", l.opacity, 0.05f..1f) { v -> s.updateAs<TextLayer>("op") { it.copy(opacity = v) } }
        }
        is ShapeLayer -> { Text("Fill", style = MaterialTheme.typography.labelMedium, color = FL.Muted); ColorSwatches(l.fill) { c -> s.updateAs<ShapeLayer> { it.copy(fill = c, gradient = null) } }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Palettes.all.forEach { p -> Chip(p.name, l.gradient?.colors?.firstOrNull() == p.accent) { s.updateAs<ShapeLayer> { it.copy(gradient = Gradient(listOf(p.accent, p.fg), 45f)) } } } }
            Text("Outline", style = MaterialTheme.typography.labelMedium, color = FL.Muted, modifier = Modifier.padding(top = 6.dp)); ColorSwatches(l.stroke?.color) { c -> s.updateAs<ShapeLayer> { it.copy(stroke = Outline(c, it.stroke?.width ?: 6f)) } }
            LabeledSlider("Outline width ${l.stroke?.width?.toInt() ?: 0}", l.stroke?.width ?: 0f, 0f..40f) { v -> s.updateAs<ShapeLayer>("sw") { it.copy(stroke = if (v < 0.5f) null else Outline(it.stroke?.color ?: 0xFFFFFFFF.toInt(), v)) } }
            LabeledSlider("Opacity ${(l.opacity * 100).toInt()}%", l.opacity, 0.05f..1f) { v -> s.updateAs<ShapeLayer>("op") { it.copy(opacity = v) } } }
        is ImageLayer -> { LabeledSlider("Opacity ${(l.opacity * 100).toInt()}%", l.opacity, 0.05f..1f) { v -> s.updateAs<ImageLayer>("op") { it.copy(opacity = v) } }; LabeledSlider("Corner radius ${l.cornerRadius.toInt()}", l.cornerRadius, 0f..(minOf(l.w, l.h) / 2)) { v -> s.updateAs<ImageLayer>("cr") { it.copy(cornerRadius = v) } } }
        null -> Hint("Select a layer to change its colour.")
    }
}

@Composable private fun EffectsPanel(s: EditorState) {
    val l = s.selected as? TextLayer ?: return Hint("Effects apply to text layers. Select a text layer first.")
    val u = s.design.width / 1080f
    fun toggle(label: String, on: Boolean, f: (TextLayer) -> TextLayer) = @Composable { Chip(label, on) { s.updateAs<TextLayer> { f(it) } } }
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip("Shadow", l.shadow != null) { s.updateAs<TextLayer> { it.copy(shadow = if (it.shadow == null) Shadow(0x99000000.toInt(), 6f * u, 8f * u, 12f * u) else null) } }
        Chip("Outline", l.outline != null) { s.updateAs<TextLayer> { it.copy(outline = if (it.outline == null) Outline(0xFFFFFFFF.toInt(), 6f * u) else null) } }
        Chip("2nd outline", l.outline2 != null) { s.updateAs<TextLayer> { it.copy(outline2 = if (it.outline2 == null) Outline(0xFFEC4899.toInt(), 14f * u) else null) } }
        Chip("Glow", l.glow != null) { s.updateAs<TextLayer> { it.copy(glow = if (it.glow == null) Glow(0xFFA855F7.toInt(), 30f * u) else null) } }
        Chip("3D", l.depth3d != null) { s.updateAs<TextLayer> { it.copy(depth3d = if (it.depth3d == null) Depth3d(0xFF4C1D95.toInt(), 14, 2f * u, 2f * u) else null) } }
        Chip("Highlight", l.highlight != null) { s.updateAs<TextLayer> { it.copy(highlight = if (it.highlight == null) 0xFFFBBF24.toInt() else null) } }
        Chip("Outline only", l.outlineOnly) { s.updateAs<TextLayer> { it.copy(outlineOnly = !it.outlineOnly, outline = it.outline ?: Outline(it.color, 5f * u)) } }
        Chip("Emboss", l.emboss) { s.updateAs<TextLayer> { it.copy(emboss = !it.emboss) } }
    }
    l.shadow?.let { sh -> Text("Shadow", style = MaterialTheme.typography.labelMedium, color = FL.Muted); ColorSwatches(sh.color) { c -> s.updateAs<TextLayer> { it.copy(shadow = sh.copy(color = c)) } }
        LabeledSlider("Blur ${sh.blur.toInt()}", sh.blur, 0f..(60f * u)) { v -> s.updateAs<TextLayer>("shb") { it.copy(shadow = sh.copy(blur = v)) } }
        LabeledSlider("Offset ${sh.dy.toInt()}", sh.dy, -40f * u..40f * u) { v -> s.updateAs<TextLayer>("sho") { it.copy(shadow = sh.copy(dx = v * 0.75f, dy = v)) } } }
    l.outline?.let { o -> Text("Outline", style = MaterialTheme.typography.labelMedium, color = FL.Muted); ColorSwatches(o.color) { c -> s.updateAs<TextLayer> { it.copy(outline = o.copy(color = c)) } }
        LabeledSlider("Width ${o.width.toInt()}", o.width, 1f..(30f * u)) { v -> s.updateAs<TextLayer>("ow") { it.copy(outline = o.copy(width = v)) } } }
    l.glow?.let { g -> Text("Glow", style = MaterialTheme.typography.labelMedium, color = FL.Muted); ColorSwatches(g.color) { c -> s.updateAs<TextLayer> { it.copy(glow = g.copy(color = c)) } }
        LabeledSlider("Radius ${g.radius.toInt()}", g.radius, 4f..(120f * u)) { v -> s.updateAs<TextLayer>("gr") { it.copy(glow = g.copy(radius = v)) } } }
    l.depth3d?.let { d -> Text("3D depth", style = MaterialTheme.typography.labelMedium, color = FL.Muted); ColorSwatches(d.color) { c -> s.updateAs<TextLayer> { it.copy(depth3d = d.copy(color = c)) } }
        LabeledSlider("Depth ${d.steps}", d.steps.toFloat(), 2f..40f) { v -> s.updateAs<TextLayer>("d3") { it.copy(depth3d = d.copy(steps = v.toInt())) } } }
    l.highlight?.let { h -> Text("Highlight", style = MaterialTheme.typography.labelMedium, color = FL.Muted); ColorSwatches(h) { c -> s.updateAs<TextLayer> { it.copy(highlight = c) } } }
    LabeledSlider("Curve ${l.curve.toInt()}°", l.curve, -300f..300f) { v -> s.updateAs<TextLayer>("curve") { it.copy(curve = if (kotlin.math.abs(v) < 4f) 0f else v) } }
}

@Composable private fun AddPanel(s: EditorState, onImage: () -> Unit) {
    val c = LocalContainer.current; val ctx = LocalContext.current; var sym by remember { mutableStateOf(false) }
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AssistChip({ s.addText() }, { Text("Text") }, leadingIcon = { Icon(Icons.Filled.TextFields, null) }); AssistChip(onImage, { Text("Image") }, leadingIcon = { Icon(Icons.Filled.Image, null) })
        AssistChip({ sym = !sym }, { Text("Symbol") }, leadingIcon = { Icon(Icons.Filled.Star, null) }) }
    if (sym) Row(Modifier.horizontalScroll(rememberScrollState())) { c.symbols.all.take(80).forEach { sy -> Text(sy.s, Modifier.clickable { s.addLayer(TextLayer(name = sy.name, text = sy.s, fontId = "noto_sans_devanagari", weight = 400, sizePx = s.design.width * 0.2f, x = s.design.width / 2f, y = s.design.height / 2f)) }.padding(8.dp), fontSize = 28.sp) } }
    Text("Shapes", style = MaterialTheme.typography.labelMedium, color = FL.Muted, modifier = Modifier.padding(top = 6.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { ShapeKind.entries.forEach { k -> AssistChip({ s.addShape(k) }, { Text(k.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }) }) } }
}

@Composable private fun LayersPanel(s: EditorState) {
    if (s.design.layers.isEmpty()) return Hint("No layers yet.")
    s.design.layers.asReversed().forEach { l -> val on = l.id == s.selectedId
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (on) Color(0x33A855F7) else Color.Transparent).clickable { s.selectedId = l.id }.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(when (l) { is TextLayer -> Icons.Filled.TextFields; is ShapeLayer -> Icons.Filled.Category; is ImageLayer -> Icons.Filled.Image }, null, tint = FL.Faint)
            Text(if (l is TextLayer) l.text.take(24).replace('\n', ' ') else l.name, Modifier.weight(1f).padding(start = 10.dp), maxLines = 1, style = MaterialTheme.typography.bodyMedium)
            IconButton({ s.commit(s.design.replace(l.withVisible(!l.visible))) }, Modifier.size(38.dp)) { Icon(if (l.visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff, "Toggle visibility", tint = FL.Muted) }
            IconButton({ s.commit(s.design.replace(l.withLocked(!l.locked))) }, Modifier.size(38.dp)) { Icon(if (l.locked) Icons.Filled.Lock else Icons.Filled.LockOpen, "Toggle lock", tint = FL.Muted) } } }
    if (s.selected != null) Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AssistChip({ s.moveSelected(1) }, { Text("Forward") }, leadingIcon = { Icon(Icons.Filled.ArrowUpward, null) }); AssistChip({ s.moveSelected(-1) }, { Text("Back") }, leadingIcon = { Icon(Icons.Filled.ArrowDownward, null) })
        AssistChip({ s.duplicateSelected() }, { Text("Duplicate") }, leadingIcon = { Icon(Icons.Filled.ContentCopy, null) }); AssistChip({ s.deleteSelected() }, { Text("Delete") }, leadingIcon = { Icon(Icons.Filled.Delete, null) })
        AssistChip({ s.selected?.let { l -> s.commit(s.design.replace(l.moved(s.design.width / 2f, l.y))) } }, { Text("Centre H") }); AssistChip({ s.selected?.let { l -> s.commit(s.design.replace(l.moved(l.x, s.design.height / 2f))) } }, { Text("Centre V") }) }
}

@Composable private fun CanvasPanel(s: EditorState) {
    var w by remember(s.design.width) { mutableStateOf(s.design.width.toString()) }; var h by remember(s.design.height) { mutableStateOf(s.design.height.toString()) }
    Text("Size", style = MaterialTheme.typography.labelMedium, color = FL.Muted)
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { CanvasPresets.all.forEach { p -> Chip(p.name.substringBefore(" 1:").substringBefore(" /").substringBefore(" A-").substringBefore(" 2480"), s.design.width == p.w && s.design.height == p.h) { s.resize(p.w, p.h) } } }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(w, { w = it.filter(Char::isDigit).take(4) }, Modifier.weight(1f), singleLine = true, label = { Text("W") }); OutlinedTextField(h, { h = it.filter(Char::isDigit).take(4) }, Modifier.weight(1f), singleLine = true, label = { Text("H") })
        FilledTonalButton({ s.resize(w.toIntOrNull() ?: s.design.width, h.toIntOrNull() ?: s.design.height) }) { Text("Apply") } }
    Text("Background", style = MaterialTheme.typography.labelMedium, color = FL.Muted, modifier = Modifier.padding(top = 8.dp))
    val bg = s.design.background; ColorSwatches((bg as? Background.Solid)?.color) { c -> s.setBackground(Background.Solid(c)) }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("Transparent", bg is Background.Transparent) { s.setBackground(Background.Transparent) }; Palettes.all.forEach { p -> if (p.bg.size > 1) Chip(p.name, (bg as? Background.Linear)?.gradient?.colors == p.bg) { s.setBackground(p.background()) } } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportSheet(s: EditorState, onDismiss: () -> Unit, say: (String) -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var fmt by remember { mutableStateOf(ExportFormat.PNG) }; var scale by remember { mutableFloatStateOf(1f) }; var transparent by remember { mutableStateOf(s.design.background is Background.Transparent) }
    var q by remember { mutableFloatStateOf(95f) }; var busy by remember { mutableStateOf(false) }
    val (ow, oh) = ExportMath.size(s.design.width, s.design.height, scale)
    val clamped = ExportMath.size(s.design.width, s.design.height, scale).let { it.first.toLong() * it.second } < s.design.width.toLong() * scale * s.design.height * scale - 1
    var pendingBytes by remember { mutableStateOf<ByteArray?>(null) }
    val saveAs = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(fmt.mime)) { uri -> val b = pendingBytes; if (uri != null && b != null) scope.launch { say(if (Exporter.writeTo(ctx, uri, b)) "Saved" else "Could not save") }; pendingBytes = null }
    ModalBottomSheet(onDismiss) { Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
        Text("Export", style = MaterialTheme.typography.titleLarge)
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("PNG", fmt == ExportFormat.PNG) { fmt = ExportFormat.PNG }; Chip("JPEG", fmt == ExportFormat.JPEG) { fmt = ExportFormat.JPEG } }
        Text("Size", style = MaterialTheme.typography.labelMedium, color = FL.Muted, modifier = Modifier.padding(top = 12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(0.5f, 1f, 2f, 3f).forEach { Chip("${it}×", scale == it) { scale = it } } }
        Text("$ow × $oh px" + if (clamped) "  (reduced to fit memory)" else "", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
        if (fmt == ExportFormat.PNG) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) { Switch(transparent, { transparent = it }); Spacer(Modifier.width(10.dp)); Text("Transparent background") }
        else { LabeledSlider("Quality ${q.toInt()}", q, 60f..100f) { q = it }; Text("JPEG has no transparency; a transparent background becomes white.", style = MaterialTheme.typography.bodySmall, color = FL.Faint) }
        Spacer(Modifier.height(14.dp))
        val req = ExportRequest(fmt, scale, transparent, q.toInt())
        suspend fun run(action: suspend (ByteArray, String) -> Unit) { busy = true; try { val bytes = s.export(req); action(bytes, Exporter.fileName(s.design.name, fmt.ext, System.currentTimeMillis())) } catch (e: Throwable) { say("Export failed: ${e.message ?: "out of memory"}") } finally { busy = false } }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(bottom = 10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GradientButton("Save to gallery", { scope.launch { run { b, n -> val u = Exporter.saveToGallery(ctx, n, fmt, b); if (u != null) { say("Saved to Pictures/FontLab"); onDismiss() } else if (android.os.Build.VERSION.SDK_INT < 29) { pendingBytes = b; saveAs.launch(n) } else say("Could not save to the gallery") } } }, Modifier.weight(1f), Icons.Filled.Download, enabled = !busy)
            GhostButton("Share", { scope.launch { run { b, n -> val u = Exporter.cacheUri(ctx, n, b); ctx.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType(fmt.mime).putExtra(android.content.Intent.EXTRA_STREAM, u).addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION), "Share design")); onDismiss() } } }, Modifier.weight(1f), Icons.Filled.Share) }
    } }
}
