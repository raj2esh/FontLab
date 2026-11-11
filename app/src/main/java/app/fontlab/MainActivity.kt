package app.fontlab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import app.fontlab.data.UserPrefs
import app.fontlab.ui.AppRoot
import app.fontlab.ui.LocalContainer
import app.fontlab.ui.theme.FontLabTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen(); super.onCreate(savedInstanceState); enableEdgeToEdge()
        val c = (application as FontLabApp).container
        setContent {
            val prefs by c.prefs.flow.collectAsState(initial = UserPrefs())
            val dark = when (prefs.theme) { app.fontlab.data.ThemeMode.DARK -> true; app.fontlab.data.ThemeMode.LIGHT -> false; else -> androidx.compose.foundation.isSystemInDarkTheme() }
            LaunchedEffect(dark) { val t = android.graphics.Color.TRANSPARENT
                enableEdgeToEdge(statusBarStyle = if (dark) androidx.activity.SystemBarStyle.dark(t) else androidx.activity.SystemBarStyle.light(t, t), navigationBarStyle = if (dark) androidx.activity.SystemBarStyle.dark(t) else androidx.activity.SystemBarStyle.light(t, t)) }
            FontLabTheme(prefs.theme, prefs.reduceMotion) { CompositionLocalProvider(LocalContainer provides c) { AppRoot() } }
        }
    }
}
