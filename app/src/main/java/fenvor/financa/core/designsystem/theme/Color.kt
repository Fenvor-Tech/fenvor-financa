package fenvor.financa.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Design tokens, light and dark.
 * Names: bg/bg2 backgrounds, surface/surface2 cards and fields, border/border2 lines,
 * text > slate > dim > faint for text emphasis, accent family for the brand accent.
 */
@Immutable
data class FenvorColors(
    val isDark: Boolean,
    val bg: Color,
    val bg2: Color,
    val surface: Color,
    val surface2: Color,
    /** Bottom of the card gradient (the top is [surface]). */
    val surfaceEnd: Color,
    val border: Color,
    val border2: Color,
    val text: Color,
    val slate: Color,
    val dim: Color,
    val faint: Color,
    val faint2: Color,
    val accent: Color,
    val accent2: Color,
    val accent3: Color,
    val accentSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val success: Color,
    val successSoft: Color,
    val teal: Color,
    val shadow: Color,
    val grid: Color,
) {
    val income: Color get() = success
    val expense: Color get() = danger
    val transfer: Color get() = slate
}

val LightFenvorColors = FenvorColors(
    isDark = false,
    bg = Color(0xFFF3F5F9),
    bg2 = Color(0xFFFBFCFE),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFF8FAFC),
    surfaceEnd = Color(0xFFFBFCFD),
    border = Color(0xFFE6E9EF),
    border2 = Color(0xFFD5DAE2),
    text = Color(0xFF171C24),
    slate = Color(0xFF3C4655),
    dim = Color(0xFF55606F),
    // A touch darker than the web's #8b93a1 so small hints still reach 4.5:1 on white.
    faint = Color(0xFF737C8B),
    faint2 = Color(0xFFC2C8D2),
    // Brand blue from the Fenvor logo (#008CFF).
    accent = Color(0xFF0A8CFF),
    accent2 = Color(0xFF0070E0),
    // Blue text on white: dark enough for 4.5:1 (5.9:1).
    accent3 = Color(0xFF0062C4),
    accentSoft = Color(0xFF008CFF).copy(alpha = 0.12f),
    danger = Color(0xFFE5484D),
    dangerSoft = Color(0xFFE5484D).copy(alpha = 0.10f),
    success = Color(0xFF12A05F),
    successSoft = Color(0xFF12A05F).copy(alpha = 0.10f),
    teal = Color(0xFF0E9E8C),
    shadow = Color(0xFF3C465A),
    grid = Color(0xFF64748B).copy(alpha = 0.07f),
)

val DarkFenvorColors = FenvorColors(
    isDark = true,
    bg = Color(0xFF0E1116),
    bg2 = Color(0xFF12161C),
    surface = Color(0xFF171B22),
    surface2 = Color(0xFF1C212A),
    surfaceEnd = Color(0xFF151920),
    border = Color(0xFF262C36),
    border2 = Color(0xFF343C48),
    text = Color(0xFFEEF1F5),
    slate = Color(0xFFC6CDD7),
    dim = Color(0xFF9BA4B1),
    faint = Color(0xFF8690A0),
    faint2 = Color(0xFF4A5260),
    accent = Color(0xFF2E9BFF),
    accent2 = Color(0xFF4DA9FF),
    // Blue text on the dark surfaces: lighter for contrast.
    accent3 = Color(0xFF7CC0FF),
    accentSoft = Color(0xFF008CFF).copy(alpha = 0.16f),
    danger = Color(0xFFF0656A),
    dangerSoft = Color(0xFFF0656A).copy(alpha = 0.14f),
    success = Color(0xFF2FBF7A),
    successSoft = Color(0xFF2FBF7A).copy(alpha = 0.14f),
    teal = Color(0xFF2BC0AC),
    shadow = Color(0xFF000000),
    grid = Color(0xFF94A3B8).copy(alpha = 0.06f),
)

val LocalFenvorColors = staticCompositionLocalOf { LightFenvorColors }

/**
 * Colors the user can pick for cards and categories (ARGB, as stored). The first, brand blue, is the
 * default for new ones; the last is gold.
 */
val SwatchColors: List<Long> = listOf(
    0xFF0B6FE8, 0xFF4338E0, 0xFF8A05D6, 0xFFE4157C, 0xFFE0182D,
    0xFFFF7A00, 0xFFFFB300, 0xFF0E9F45, 0xFF00A396, 0xFF3A4352, 0xFFC9A13B,
)
