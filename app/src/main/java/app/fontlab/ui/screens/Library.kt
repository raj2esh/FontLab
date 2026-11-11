package app.fontlab.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import app.fontlab.design.*
import app.fontlab.data.TemplateInfo
import app.fontlab.ui.*
import app.fontlab.ui.components.*
import app.fontlab.ui.theme.FL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun TemplatesScreen(onOpen: (Design) -> Unit, say: (String) -> Unit) {
    val c = LocalContainer.current; var cat by remember { mutableStateOf<String?>(null) }
    val list = c.templates.index.filter { cat == null || it.category == cat }
    ScreenScaffold("Templates", null, scroll = false) {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("All", cat == null) { cat = null }; c.templates.categories.forEach { k -> Chip(k, cat == k) { cat = if (cat == k) null else k } } }
        if (list.isEmpty()) EmptyState(Icons.Filled.GridView, "No templates", "Templates could not be loaded.")
        LazyVerticalGrid(GridCells.Fixed(2), Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            items(list, key = { it.id }) { t -> TemplateCard(t) { c.templates.load(t)?.let(onOpen) ?: say("This template could not be opened") } }
        }
    }
}

@Composable
private fun TemplateCard(t: TemplateInfo, onClick: () -> Unit) {
    val c = LocalContainer.current
    val bmp by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, t.id) { value = withContext(Dispatchers.Default) { c.templates.load(t)?.let { c.thumbnail(it, 360, "tpl_${t.id}").asImageBitmap() } } }
    Column(Modifier.clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(16.dp)).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
            Checkerboard(Modifier.matchParentSize()); bmp?.let { Image(it, t.name, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Fit) } ?: CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        }
        Text(t.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp)); Text(t.category, style = MaterialTheme.typography.labelSmall, color = FL.Faint)
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun DesignsScreen(onOpen: (String) -> Unit, say: (String) -> Unit) {
    val c = LocalContainer.current; var tick by remember { mutableIntStateOf(0) }
    val list = remember(tick) { c.store.list() }
    var menu by remember { mutableStateOf<DesignSummaryRef?>(null) }; var renaming by remember { mutableStateOf<DesignSummaryRef?>(null) }; var deleting by remember { mutableStateOf<DesignSummaryRef?>(null) }
    ScreenScaffold("My Designs", null, scroll = false) {
        if (list.isEmpty()) EmptyState(Icons.Filled.Folder, "No saved designs yet", "Create something in the studio and press Save. Designs are stored on this phone only.")
        LazyVerticalGrid(GridCells.Fixed(2), Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            items(list, key = { it.id }) { s ->
                Box { DesignThumb(s.thumb?.path?.plus("?${s.updatedAt}")?.substringBefore('?'), s.name, s.width, s.height, Modifier.combinedClickable(onClick = { onOpen(s.id) }, onLongClick = { menu = DesignSummaryRef(s.id, s.name) }).padding(bottom = 2.dp))
                    IconButton({ menu = DesignSummaryRef(s.id, s.name) }, Modifier.align(Alignment.TopEnd).padding(6.dp).size(32.dp).background(Color(0x99000000), CircleShape)) { Icon(Icons.Filled.MoreVert, "More", tint = Color.White) } }
            }
        }
    }
    menu?.let { m -> ModalBottomSheet({ menu = null }) { Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
        Text(m.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
        listOf(Triple("Open", Icons.Filled.OpenInNew) { onOpen(m.id); menu = null }, Triple("Rename", Icons.Filled.Edit) { renaming = m; menu = null },
            Triple("Duplicate", Icons.Filled.ContentCopy) { c.store.duplicate(m.id); tick++; menu = null; say("Duplicated") }, Triple("Delete", Icons.Filled.Delete) { deleting = m; menu = null }).forEach { (t, i, a) ->
            TextButton(a, Modifier.fillMaxWidth()) { Icon(i, null); Spacer(Modifier.width(12.dp)); Text(t, Modifier.weight(1f)) } } } } }
    renaming?.let { m -> var n by remember(m.id) { mutableStateOf(m.name) }; AlertDialog({ renaming = null }, title = { Text("Rename design") }, text = { OutlinedTextField(n, { n = it.take(60) }, singleLine = true) },
        confirmButton = { TextButton({ c.store.rename(m.id, n); c.invalidateThumb(m.id); tick++; renaming = null }) { Text("Save") } }, dismissButton = { TextButton({ renaming = null }) { Text("Cancel") } }) }
    deleting?.let { m -> AlertDialog({ deleting = null }, title = { Text("Delete \"${m.name}\"?") }, text = { Text("This cannot be undone.") },
        confirmButton = { TextButton({ c.store.delete(m.id); tick++; deleting = null; say("Deleted") }) { Text("Delete", color = FL.Bad) } }, dismissButton = { TextButton({ deleting = null }) { Text("Cancel") } }) }
}
private data class DesignSummaryRef(val id: String, val name: String)
