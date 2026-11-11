package app.fontlab.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fontlab.data.ThemeMode

object FL {
    val Midnight = Color(0xFF0A0714); val Panel = Color(0xFF15102A); val Violet = Color(0xFF7C3AED); val Purple = Color(0xFFA855F7); val Pink = Color(0xFFEC4899); val Cyan = Color(0xFF22D3EE)
    val Ink = Color(0xFFF3F0FF); val Muted = Color(0xFFA79DCB); val Faint = Color(0xFF6F6796); val Good = Color(0xFF34D399); val Bad = Color(0xFFFB7185)
    val Brand = Brush.linearGradient(listOf(Pink, Violet)); val BrandH = Brush.horizontalGradient(listOf(Pink, Purple, Cyan))
    val Mono = FontFamily.Monospace
}
private val Dark = darkColorScheme(primary = FL.Purple, onPrimary = Color.White, secondary = FL.Cyan, tertiary = FL.Pink, background = FL.Midnight, onBackground = FL.Ink, surface = FL.Panel, onSurface = FL.Ink,
    surfaceVariant = Color(0xFF1E1740), onSurfaceVariant = FL.Muted, error = FL.Bad, outline = Color(0xFF3B3366), primaryContainer = Color(0xFF3B1A78), onPrimaryContainer = Color(0xFFEBDDFF))
private val Light = lightColorScheme(primary = Color(0xFF6D28D9), onPrimary = Color.White, secondary = Color(0xFF0891B2), tertiary = Color(0xFFDB2777), background = Color(0xFFF6F3FF), onBackground = Color(0xFF17112E), surface = Color.White, onSurface = Color(0xFF17112E),
    surfaceVariant = Color(0xFFEAE4FB), onSurfaceVariant = Color(0xFF4B4470), error = Color(0xFFBE123C), outline = Color(0xFF9D95C5), primaryContainer = Color(0xFFE9DDFF), onPrimaryContainer = Color(0xFF220C57))
private val Type = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 40.sp, lineHeight = 42.sp, letterSpacing = (-1).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp), headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 22.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp), titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, lineHeight = 24.sp), bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp), bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 15.sp), labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.4.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 0.5.sp))
val LocalDark = staticCompositionLocalOf { true }
val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun FontLabTheme(mode: ThemeMode, reduceMotion: Boolean, content: @Composable () -> Unit) {
    val dark = when (mode) { ThemeMode.DARK -> true; ThemeMode.LIGHT -> false; ThemeMode.SYSTEM -> isSystemInDarkTheme() }
    CompositionLocalProvider(LocalDark provides dark, LocalReduceMotion provides reduceMotion) {
        MaterialTheme(colorScheme = if (dark) Dark else Light, typography = Type, shapes = Shapes(small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(28.dp)), content = content)
    }
}
