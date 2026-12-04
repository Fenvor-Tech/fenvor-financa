package fenvor.financa.core.designsystem.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** Maps the Fenvor tokens onto Material's slots, so stock components (switch, date picker...) match. */
private fun FenvorColors.toColorScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent2,
        onPrimary = Color.White,
        primaryContainer = accentSoft,
        onPrimaryContainer = accent3,
        inversePrimary = accent,
        secondary = slate,
        onSecondary = surface,
        secondaryContainer = surface2,
        onSecondaryContainer = text,
        tertiary = teal,
        onTertiary = Color.White,
        background = bg,
        onBackground = text,
        surface = surface,
        onSurface = text,
        surfaceVariant = surface2,
        onSurfaceVariant = dim,
        surfaceTint = Color.Transparent,
        surfaceDim = bg,
        surfaceBright = surface,
        surfaceContainerLowest = surface,
        surfaceContainerLow = bg2,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        surfaceContainerHighest = surface2,
        inverseSurface = text,
        inverseOnSurface = surface,
        outline = border2,
        outlineVariant = border,
        error = danger,
        onError = Color.White,
        scrim = Color.Black,
    )
}

/** [reduced] is true when the user turned system animations off; custom effects then stay still. */
@Immutable
data class FenvorMotion(val reduced: Boolean)

val LocalFenvorMotion = staticCompositionLocalOf { FenvorMotion(reduced = false) }

/** Light background; dark when the phone is in dark mode. No dynamic color. */
@Composable
fun FenvorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val motion = remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        FenvorMotion(reduced = scale == 0f)
    }
    val colors = if (darkTheme) DarkFenvorColors else LightFenvorColors
    val scheme = remember(colors) { colors.toColorScheme() }
    CompositionLocalProvider(
        LocalFenvorColors provides colors,
        LocalFenvorMotion provides motion,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = FenvorTypography,
            shapes = FenvorShapes,
            content = content,
        )
    }
}

object FenvorTheme {
    val colors: FenvorColors
        @Composable @ReadOnlyComposable get() = LocalFenvorColors.current

    val motion: FenvorMotion
        @Composable @ReadOnlyComposable get() = LocalFenvorMotion.current
}
