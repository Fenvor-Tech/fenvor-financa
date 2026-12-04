package fenvor.financa.core.designsystem.component

import fenvor.financa.R
import fenvor.financa.core.designsystem.theme.FenvorTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Sheet that rises from the bottom with a centered [title] and a close button. [content] gets a
 * `close` that slides the sheet away before [onDismiss], for when a choice is made.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickerSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    val colors = FenvorTheme.colors
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { state.hide() }.invokeOnCompletion { onDismiss() } }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = colors.bg2,
        contentColor = colors.text,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.faint) },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin)) {
            Box(Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.Center) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.text)
                IconButton(onClick = close, modifier = Modifier.align(Alignment.CenterEnd)) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = "Fechar", tint = colors.dim)
                }
            }
            content(close)
        }
    }
}

/** Section title inside a picker sheet. */
@Composable
fun SheetSection(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        color = FenvorTheme.colors.dim,
        modifier = Modifier.padding(top = 20.dp, bottom = 6.dp),
    )
}

/** Choice in a picker sheet: badge, name, a check when selected, and a divider below unless last. */
@Composable
fun SheetRow(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    divider: Boolean,
    leading: @Composable () -> Unit,
) {
    val colors = FenvorTheme.colors
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading()
            Spacer(Modifier.width(16.dp))
            Text(text, style = MaterialTheme.typography.bodyLarge, color = colors.text, modifier = Modifier.weight(1f))
            if (selected) {
                Icon(painterResource(R.drawable.ic_check), contentDescription = "Selecionado", tint = colors.accent2, modifier = Modifier.size(22.dp))
            }
        }
        if (divider) HorizontalDivider(color = colors.border)
    }
}

/** Message for a picker with nothing to choose. */
@Composable
fun SheetEmpty(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = FenvorTheme.colors.faint,
        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
    )
}
