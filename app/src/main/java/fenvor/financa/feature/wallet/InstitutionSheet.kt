package fenvor.financa.feature.wallet

import fenvor.financa.core.designsystem.component.InstitutionMark
import fenvor.financa.core.designsystem.component.PickerSheet
import fenvor.financa.core.designsystem.component.SearchInput
import fenvor.financa.core.designsystem.component.SheetEmpty
import fenvor.financa.core.designsystem.component.SheetRow
import fenvor.financa.core.designsystem.component.SheetSection
import fenvor.financa.core.designsystem.component.label
import fenvor.financa.core.designsystem.component.name
import fenvor.financa.core.model.Institution
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.Normalizer

/**
 * Picks the bank behind an account or card: the generic option (shown as [genericLabel] with
 * [genericIcon]) and the banks, filtered by name as the user types.
 */
@Composable
fun InstitutionSheet(
    selected: Institution?,
    genericLabel: String,
    @DrawableRes genericIcon: Int,
    onSelect: (Institution) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val groups = remember(query) {
        val q = query.searchKey()
        Institution.entries
            .filter { q.isEmpty() || it.name(genericLabel).searchKey().contains(q) }
            .partition { it == Institution.GENERIC }
            .let { (generic, banks) -> listOf("Ícone genérico" to generic, "Instituições bancárias" to banks) }
            .filter { it.second.isNotEmpty() }
    }
    PickerSheet("Selecionar um ícone", onDismiss) { close ->
        SearchInput(query, { query = it }, placeholder = "Buscar um ícone")
        LazyColumn(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp)) {
            groups.forEach { (title, issuers) ->
                item(key = title) { SheetSection(title) }
                items(issuers, key = { it }) { issuer ->
                    SheetRow(
                        text = issuer.name(genericLabel),
                        selected = issuer == selected,
                        onClick = { onSelect(issuer); close() },
                        divider = issuer != issuers.last(),
                        leading = { InstitutionMark(issuer, genericIcon) },
                    )
                }
            }
            if (groups.isEmpty()) {
                item { SheetEmpty("Nenhum ícone encontrado.") }
            }
        }
    }
}

/** Lowercase without accents, so "itau" finds "Itaú". */
private fun String.searchKey(): String =
    Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
