package app.fontlab.ui.components

import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.fontlab.ui.theme.FL
import app.fontlab.ui.theme.LocalDark
import app.fontlab.ui.theme.LocalReduceMotion

@Composable
fun AuroraBackground(content: @Composable BoxScope.() -> Unit) {
    val dark = LocalDark.current; val reduce = LocalReduceMotion.current
    val t = rememberInfiniteTransition(label = "aurora"); val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse), label = "p"); val k = if (reduce) 0.5f else p
    Box(Modifier.fillMaxSize()) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            if (dark) {
                drawRect(FL.Midnight)
                drawRect(Brush.radialGradient(listOf(Color(0xCC5B21B6), Color.Transparent), Offset(size.width * (0.15f + 0.3f * k), size.height * 0.05f), size.width * 0.95f))
                drawRect(Brush.radialGradient(listOf(Color(0x99BE185D), Color.Transparent), Offset(size.width * (1f - 0.25f * k), size.height * 0.32f), size.width * 0.7f))
                drawRect(Brush.radialGradient(listOf(Color(0x660E7490), Color.Transparent), Offset(size.width * 0.1f, size.height * (0.95f - 0.1f * k)), size.width * 0.8f))
            } else {
                drawRect(Color(0xFFF6F3FF))
                drawRect(Brush.radialGradient(listOf(Color(0x66C4B5FD), Color.Transparent), Offset(size.width * (0.2f + 0.3f * k), size.height * 0.05f), size.width * 0.9f))
                drawRect(Brush.radialGradient(listOf(Color(0x55F9A8D4), Color.Transparent), Offset(size.width, size.height * 0.4f), size.width * 0.7f))
            }
        }
        content()
    }
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, padding: PaddingValues = PaddingValues(16.dp), content: @Composable ColumnScope.() -> Unit) {
    val dark = LocalDark.current; val shape = RoundedCornerShape(24.dp)
    val fill = if (dark) Brush.verticalGradient(listOf(Color(0x1FFFFFFF), Color(0x0DFFFFFF))) else Brush.verticalGradient(listOf(Color(0xE6FFFFFF), Color(0xB3FFFFFF)))
    val stroke = if (dark) Color(0x26FFFFFF) else Color(0x22000000)
    Column(modifier.clip(shape).background(fill).border(BorderStroke(1.dp, stroke), shape).let { if (onClick != null) it.clickable(onClick = onClick) else it }.padding(padding), content = content)
}

@Composable
fun GradientButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) {
    val shape = RoundedCornerShape(28.dp)
    Row(modifier.heightIn(min = 54.dp).shadow(if (enabled) 14.dp else 0.dp, shape, ambientColor = FL.Pink, spotColor = FL.Pink).clip(shape).background(if (enabled) FL.BrandH else Brush.linearGradient(listOf(Color(0xFF55507A), Color(0xFF55507A)))).clickable(enabled = enabled, onClick = onClick).padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (icon != null) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
    }
}
@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val shape = RoundedCornerShape(28.dp); val dark = LocalDark.current
    Row(modifier.heightIn(min = 54.dp).clip(shape).background(if (dark) Color(0x14FFFFFF) else Color(0x14000000)).border(1.dp, if (dark) Color(0x40FFFFFF) else Color(0x33000000), shape).clickable(onClick = onClick).padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (icon != null) { Icon(icon, null, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}
@Composable fun IconBadge(icon: ImageVector, size: Int = 44, brush: Brush = FL.Brand) { Box(Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.3).dp)).background(brush), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Color.White, modifier = Modifier.size((size * 0.5).dp)) } }
@Composable fun SectionTitle(text: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) { Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f)); if (action != null) Text(action, style = MaterialTheme.typography.labelMedium, color = FL.Cyan, modifier = Modifier.clickable { onAction?.invoke() }) }
}
@Composable fun Chip(text: String, selected: Boolean, onClick: () -> Unit) { FilterChip(selected, onClick, { Text(text) }, shape = RoundedCornerShape(12.dp)) }
@Composable fun EmptyState(icon: ImageVector, title: String, body: String) { Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) { Icon(icon, null, Modifier.size(48.dp), tint = FL.Faint); Spacer(Modifier.height(10.dp)); Text(title, style = MaterialTheme.typography.titleMedium); Spacer(Modifier.height(4.dp)); Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center) } }

/** Title bar + scrolling body for secondary screens. */
@Composable
fun ScreenScaffold(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}, scroll: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().let { if (onBack != null) it.navigationBarsPadding() else it }) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) IconButton(onBack) { Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack, "Back") } else Spacer(Modifier.width(14.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f)); actions()
        }
        Column(Modifier.weight(1f).fillMaxWidth().let { if (scroll) it.verticalScroll(rememberScrollState()) else it }.padding(horizontal = 16.dp), content = content)
    }
}

/** Large gradient headline text (real Compose brush text, not an image). */
@Composable fun GradientText(text: String, style: TextStyle, brush: Brush = FL.BrandH, modifier: Modifier = Modifier, family: FontFamily? = null) { Text(text, modifier, style = style.copy(brush = brush, fontFamily = family ?: style.fontFamily)) }
