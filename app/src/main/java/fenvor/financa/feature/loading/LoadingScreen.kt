package fenvor.financa.feature.loading

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fenvor.financa.core.designsystem.component.FenvorLogo
import fenvor.financa.core.designsystem.theme.FenvorTheme
import kotlinx.coroutines.delay

/** Same height as the logo on the system splash (res/drawable/fenvor_splash.xml), so the hand-off is seamless. */
private val LogoHeight = 100.dp

/**
 * Starts from the splash's still logo, opens its four pieces a little and snaps them back, then
 * calls [onFinished]. With animations turned off in the system it shows the still logo briefly.
 */
@Composable
fun LoadingScreen(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val finish by rememberUpdatedState(onFinished)
    val reduced = FenvorTheme.motion.reduced
    val spread = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (reduced) {
            delay(500)
        } else {
            spread.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
            spread.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow))
        }
        finish()
    }
    Box(modifier.fillMaxSize().background(FenvorTheme.colors.bg), contentAlignment = Alignment.Center) {
        FenvorLogo(Modifier.height(LogoHeight), spread = { spread.value })
    }
}
