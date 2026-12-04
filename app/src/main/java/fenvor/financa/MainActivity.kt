package fenvor.financa

import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.designsystem.theme.ThemeSetting
import fenvor.financa.feature.loading.LoadingScreen
import fenvor.financa.navigation.FenvorNavHost
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        val themeSetting = ThemeSetting(this)
        themeSetting.syncSystem()
        setContent {
            var dark by remember { mutableStateOf(themeSetting.isDark) }
            // Transparent system bars whose icons follow the app's theme, not the phone's.
            // Also re-applied after the uiMode change that ThemeSetting triggers, which arrives
            // after the toggle and would otherwise leave the previous icon color.
            val uiMode = LocalConfiguration.current.uiMode
            DisposableEffect(dark, uiMode) {
                val style = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            FenvorTheme(darkTheme = dark) {
                // The system splash shows the still logo; the loading screen then spins it once.
                // Saveable, so rotating the phone doesn't replay it.
                var loading by rememberSaveable { mutableStateOf(true) }
                Crossfade(loading, animationSpec = tween(300), label = "loading") { showLoading ->
                    if (showLoading) {
                        LoadingScreen(onFinished = { loading = false })
                    } else {
                        FenvorNavHost(
                            darkTheme = dark,
                            onToggleTheme = {
                                dark = !dark
                                themeSetting.isDark = dark
                            },
                        )
                    }
                }
            }
        }
    }
}
