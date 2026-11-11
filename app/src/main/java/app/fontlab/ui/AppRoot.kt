package app.fontlab.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.fontlab.design.Design
import app.fontlab.ui.components.AuroraBackground
import app.fontlab.ui.screens.*
import app.fontlab.ui.theme.FL
import kotlinx.coroutines.launch

enum class Tab(val label: String, val icon: ImageVector) { HOME("Home", Icons.Filled.Home), FONTS("Fonts", Icons.Filled.TextFields), STUDIO("Studio", Icons.Filled.Brush), TEMPLATES("Templates", Icons.Filled.GridView), DESIGNS("My Designs", Icons.Filled.Folder) }

sealed interface Route {
    data object Stylish : Route; data object Social : Route; data object Symbols : Route; data object QuoteMaker : Route; data object LogoMaker : Route; data object About : Route
    data class FontDetail(val fontId: String) : Route
    data class Editor(val session: EditorState) : Route
}

fun copyText(ctx: Context, text: String, label: String = "FontLab") { (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(label, text)) }
fun shareText(ctx: Context, text: String) { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Share")) }

@Composable
fun AppRoot() {
    val c = LocalContainer.current
    var tab by remember { mutableStateOf(Tab.HOME) }
    var stack by remember { mutableStateOf(listOf<Route>()) }
    val snack = remember { SnackbarHostState() }; val scope = rememberCoroutineScope()
    val say: (String) -> Unit = { m -> scope.launch { snack.currentSnackbarData?.dismiss(); snack.showSnackbar(m) } }
    fun push(r: Route) { stack = stack + r }
    fun pop() { stack = stack.dropLast(1) }
    fun openEditor(d: Design, isNew: Boolean = true) { push(Route.Editor(EditorState(c, d, isNew))) }
    BackHandler(enabled = stack.isNotEmpty()) { val top = stack.last(); if (top is Route.Editor && top.session.dirty) top.session.askLeave = true else pop() }
    BackHandler(enabled = stack.isEmpty() && tab != Tab.HOME) { tab = Tab.HOME }

    AuroraBackground {
        Surface(color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground) {
            val top = stack.lastOrNull()
            Scaffold(containerColor = Color.Transparent, snackbarHost = { SnackbarHost(snack, Modifier.padding(bottom = if (top == null) 90.dp else 0.dp)) }, bottomBar = {
                if (top == null) NavigationBar(containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.97f), tonalElevation = 0.dp, modifier = Modifier.navigationBarsPadding().height(72.dp)) {
                    Tab.entries.forEach { t -> NavigationBarItem(tab == t, { tab = t }, { Icon(t.icon, t.label) }, label = { Text(t.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = FL.Pink, selectedTextColor = MaterialTheme.colorScheme.onBackground, indicatorColor = Color(0x33A855F7), unselectedIconColor = FL.Faint, unselectedTextColor = FL.Faint)) }
                }
            }) { pad ->
                Box(Modifier.fillMaxSize().padding(bottom = if (top == null) pad.calculateBottomPadding() else 0.dp)) {
                    AnimatedContent(top ?: tab, transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) }, label = "nav", contentKey = { (it as? Route)?.let { r -> r::class.simpleName + ((r as? Route.FontDetail)?.fontId ?: "") } ?: it.toString() }) { dest ->
                        when (dest) {
                            Tab.HOME -> HomeScreen(onRoute = ::push, onNewDesign = { openEditor(it) }, onOpenSaved = { id -> c.store.load(id).design?.let { openEditor(it, false) } ?: say("That design could not be opened") }, onTab = { tab = it })
                            Tab.FONTS -> FontsScreen(onDetail = { push(Route.FontDetail(it)) })
                            Tab.STUDIO -> StudioScreen(onRoute = ::push, onNewDesign = { openEditor(it) })
                            Tab.TEMPLATES -> TemplatesScreen(onOpen = { openEditor(it) }, say = say)
                            Tab.DESIGNS -> DesignsScreen(onOpen = { id -> c.store.load(id).design?.let { openEditor(it, false) } ?: say("That design is damaged or missing") }, say = say)
                            Route.Stylish -> StylishScreen(onBack = ::pop, say = say); Route.Social -> SocialScreen(onBack = ::pop, say = say); Route.Symbols -> SymbolsScreen(onBack = ::pop, say = say)
                            Route.QuoteMaker -> QuoteMakerScreen(onBack = ::pop, onOpen = { pop(); openEditor(it) }); Route.LogoMaker -> LogoMakerScreen(onBack = ::pop, onOpen = { pop(); openEditor(it) }, say = say)
                            Route.About -> AboutScreen(onBack = ::pop)
                            is Route.FontDetail -> FontDetailScreen(dest.fontId, onBack = ::pop, onUse = { d -> pop(); openEditor(d) }, say = say)
                            is Route.Editor -> EditorScreen(dest.session, onClose = ::pop, say = say)
                        }
                    }
                }
            }
        }
    }
}
