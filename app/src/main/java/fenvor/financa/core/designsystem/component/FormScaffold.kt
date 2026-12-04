package fenvor.financa.core.designsystem.component

import fenvor.financa.R
import fenvor.financa.core.designsystem.theme.FenvorTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Frame of the full-screen forms: close button and title (left out with [showTopBar] = false when
 * the "Adicionar" screen draws its own above the tabs), scrolling fields, optional fixed
 * [bottomContent] (e.g. a keypad) and the save button. Opaque, so it covers the screen beneath
 * during transitions.
 */
@Composable
fun FormScaffold(
    title: String,
    canSave: Boolean,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    showTopBar: Boolean = true,
    saveLabel: String = "Salvar",
    bottomContent: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(FenvorTheme.colors.bg)
            .navigationBarsPadding()
            .imePadding(),
    ) {
        if (showTopBar) {
            TopBar(title, navigationIcon = R.drawable.ic_close, navigationLabel = "Fechar", onNavigationClick = onClose)
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenMargin)
                .padding(bottom = 16.dp),
            content = content,
        )
        bottomContent()
        PrimaryButton(
            text = saveLabel,
            onClick = onSave,
            enabled = canSave,
            icon = R.drawable.ic_check,
            modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 12.dp),
        )
    }
}
