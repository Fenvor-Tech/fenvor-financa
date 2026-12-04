package fenvor.financa.feature.categories

import androidx.compose.foundation.layout.padding
import fenvor.financa.core.designsystem.component.DeleteButton
import fenvor.financa.core.designsystem.component.ColorSwatches
import fenvor.financa.core.designsystem.component.Field
import fenvor.financa.core.designsystem.component.FormScaffold
import fenvor.financa.core.designsystem.component.IconTile
import fenvor.financa.core.designsystem.component.Segmented
import fenvor.financa.core.designsystem.component.TextInput
import fenvor.financa.core.designsystem.component.Tile
import fenvor.financa.core.designsystem.component.color
import fenvor.financa.core.designsystem.component.drawable
import fenvor.financa.core.designsystem.component.label
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.designsystem.theme.SwatchColors
import fenvor.financa.core.model.Category
import fenvor.financa.core.model.CategoryIcon
import fenvor.financa.core.model.FinanceData
import fenvor.financa.core.model.TransactionType
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Immutable
data class CategoryFormUiState(
    val editingId: Long? = null,
    val name: String = "",
    val type: TransactionType = TransactionType.EXPENSE,
    val icon: CategoryIcon = CategoryIcon.entries.first(),
    val color: Long = SwatchColors.first(),
) {
    val canSave: Boolean get() = name.isNotBlank()

    /** The category to save: a new one (id 0) unless editing. */
    fun toCategory() = Category(editingId ?: 0, name.trim(), icon, color, type)

    companion object {
        /** Category [id] when it exists, otherwise a new one of [type]. */
        fun from(data: FinanceData, id: Long?, type: TransactionType): CategoryFormUiState {
            val c = data.category(id) ?: return CategoryFormUiState(type = type)
            return CategoryFormUiState(c.id, c.name, c.type, c.icon, c.color)
        }
    }
}

sealed interface CategoryFormAction {
    data class SetName(val text: String) : CategoryFormAction
    data class SetType(val type: TransactionType) : CategoryFormAction
    data class SetIcon(val icon: CategoryIcon) : CategoryFormAction
    data class SetColor(val color: Long) : CategoryFormAction
}

private const val MAX_NAME = 30

fun CategoryFormUiState.reduce(action: CategoryFormAction): CategoryFormUiState = when (action) {
    is CategoryFormAction.SetName -> copy(name = action.text.take(MAX_NAME))
    is CategoryFormAction.SetType -> copy(type = action.type)
    is CategoryFormAction.SetIcon -> copy(icon = action.icon)
    is CategoryFormAction.SetColor -> copy(color = action.color)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryFormScreen(
    state: CategoryFormUiState,
    onAction: (CategoryFormAction) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    /** Editing only: deletes the category; its [linkedTransactions] transactions are kept without one. */
    onDelete: (() -> Unit)? = null,
    linkedTransactions: Int = 0,
) {
    val colors = FenvorTheme.colors
    val typeColors = CategoryTypes.associateWith { it.color() }
    FormScaffold(
        title = if (state.editingId == null) "Nova categoria" else "Editar categoria",
        canSave = state.canSave,
        onSave = onSave,
        onClose = onClose,
        modifier = modifier,
    ) {
        // Live preview of how the category will look in lists.
        Tile(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(state.icon.drawable(), Color(state.color), size = 46.dp)
                Spacer(Modifier.width(14.dp))
                Text(
                    state.name.ifBlank { "Nome da categoria" },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (state.name.isBlank()) colors.faint else colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        TextInput(state.name, { onAction(CategoryFormAction.SetName(it)) }, label = "Nome", placeholder = "Ex.: Mercado")
        Field("Tipo") {
            Segmented(
                options = CategoryTypes,
                selected = state.type,
                onSelect = { onAction(CategoryFormAction.SetType(it)) },
                label = { it.label() },
                selectedColor = { typeColors.getValue(it) },
            )
        }
        Field("Ícone") {
            FlowRow(
                modifier = Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CategoryIcon.entries.forEach { icon ->
                    val selected = icon == state.icon
                    IconTile(
                        icon = icon.drawable(),
                        tint = if (selected) Color(state.color) else colors.dim,
                        background = if (selected) Color(state.color).copy(alpha = 0.13f) else colors.surface,
                        size = 48.dp,
                        modifier = Modifier
                            .border(if (selected) 2.dp else 1.dp, if (selected) Color(state.color) else colors.border, MaterialTheme.shapes.small)
                            .selectable(selected = selected, role = Role.RadioButton) { onAction(CategoryFormAction.SetIcon(icon)) }
                            .semantics { contentDescription = icon.label() },
                    )
                }
            }
        }
        Field("Cor") {
            ColorSwatches(SwatchColors, state.color, { onAction(CategoryFormAction.SetColor(it)) })
        }
        if (onDelete != null) {
            DeleteButton(
                label = "Excluir categoria",
                confirmTitle = "Excluir ${state.name.trim()}?",
                confirmText = "Os $linkedTransactions lançamentos dela continuam, em \"Sem categoria\".",
                onDelete = onDelete,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp),
            )
        }
    }
}
