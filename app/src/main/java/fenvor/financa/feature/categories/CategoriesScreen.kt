package fenvor.financa.feature.categories

import fenvor.financa.R
import fenvor.financa.core.designsystem.component.FenvorCard
import fenvor.financa.core.designsystem.component.EmptyState
import fenvor.financa.core.designsystem.component.IconTile
import fenvor.financa.core.designsystem.component.PrimaryButton
import fenvor.financa.core.designsystem.component.ScreenMargin
import fenvor.financa.core.designsystem.component.Segmented
import fenvor.financa.core.designsystem.component.TopBar
import fenvor.financa.core.designsystem.component.color
import fenvor.financa.core.designsystem.component.drawable
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.model.Category
import fenvor.financa.core.model.TransactionType
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Category types the user can create (transfers have no category). */
internal val CategoryTypes = listOf(TransactionType.EXPENSE, TransactionType.INCOME)

/** The user's own categories, by type. There are none until the user creates them. */
@Composable
fun CategoriesScreen(
    categories: List<Category>,
    onBack: () -> Unit,
    onAdd: (TransactionType) -> Unit,
    onEdit: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FenvorTheme.colors
    var type by rememberSaveable { mutableStateOf(TransactionType.EXPENSE) }
    val shown = categories.filter { it.type == type }.sortedBy { it.name.lowercase() }
    val typeColors = CategoryTypes.associateWith { it.color() }
    Column(
        modifier
            .fillMaxSize()
            .background(colors.bg)
            .navigationBarsPadding(),
    ) {
        TopBar("Categorias", navigationIcon = R.drawable.ic_arrow_back, navigationLabel = "Voltar", onNavigationClick = onBack)
        Segmented(
            options = CategoryTypes,
            selected = type,
            onSelect = { type = it },
            label = { if (it == TransactionType.EXPENSE) "Despesas" else "Receitas" },
            selectedColor = { typeColors.getValue(it) },
            modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 8.dp),
        )
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = ScreenMargin, vertical = 8.dp)) {
            if (shown.isEmpty()) {
                item(key = "empty-$type") {
                    EmptyState(
                        title = if (type == TransactionType.EXPENSE) "Nenhuma categoria de despesa" else "Nenhuma categoria de receita",
                        message = if (type == TransactionType.EXPENSE) {
                            "Crie categorias do seu jeito, como Mercado ou Transporte, para organizar seus gastos."
                        } else {
                            "Crie categorias do seu jeito, como Salário ou Freelance, para organizar suas entradas."
                        },
                        icon = R.drawable.ic_category,
                    )
                }
            } else {
                item(key = "list-$type") {
                    FenvorCard(Modifier.fillMaxWidth(), cornerMark = false, contentPadding = PaddingValues(vertical = 4.dp)) {
                        shown.forEachIndexed { index, category ->
                            if (index > 0) HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))
                            CategoryRow(category, onClick = { onEdit(category.id) })
                        }
                    }
                }
            }
        }
        PrimaryButton(
            text = "Nova categoria",
            onClick = { onAdd(type) },
            icon = R.drawable.ic_add,
            modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 12.dp),
        )
    }
}

@Composable
private fun CategoryRow(category: Category, onClick: () -> Unit) {
    val colors = FenvorTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Editar categoria", onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(category.icon.drawable(), Color(category.color), size = 38.dp)
        Spacer(Modifier.width(14.dp))
        Text(
            category.name,
            style = MaterialTheme.typography.titleSmall,
            color = colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = colors.faint2)
    }
}
