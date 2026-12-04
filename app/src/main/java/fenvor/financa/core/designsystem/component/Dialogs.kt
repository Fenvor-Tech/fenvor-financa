package fenvor.financa.core.designsystem.component

import fenvor.financa.R
import fenvor.financa.core.designsystem.theme.FenvorTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

/**
 * Asks before something that can't be undone: [confirmLabel] in red, an optional [extra] action in
 * accent beside it, and [dismissLabel]. Every button closes the dialog.
 */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "Cancelar",
    extra: Pair<String, () -> Unit>? = null,
) {
    val colors = FenvorTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            Row {
                if (extra != null) {
                    TextButton(onClick = {
                        onDismiss()
                        extra.second()
                    }) { Text(extra.first, color = colors.accent3) }
                }
                TextButton(onClick = {
                    onDismiss()
                    onConfirm()
                }) { Text(confirmLabel, color = colors.danger) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissLabel, color = colors.dim) } },
        containerColor = colors.bg2,
        titleContentColor = colors.text,
        textContentColor = colors.dim,
    )
}

/** Red "Excluir …" text button that asks with [ConfirmDialog] before calling [onDelete]. */
@Composable
fun DeleteButton(
    label: String,
    confirmTitle: String,
    confirmText: String,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    confirmLabel: String = "Excluir",
) {
    val colors = FenvorTheme.colors
    var asking by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { asking = true }, modifier = modifier) {
        Icon(painterResource(R.drawable.ic_delete), contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = colors.danger)
    }
    if (asking) {
        ConfirmDialog(confirmTitle, confirmText, confirmLabel, onConfirm = onDelete, onDismiss = { asking = false })
    }
}
