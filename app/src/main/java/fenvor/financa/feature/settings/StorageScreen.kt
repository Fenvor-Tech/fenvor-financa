package fenvor.financa.feature.settings

import fenvor.financa.core.designsystem.component.DeleteButton
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fenvor.financa.R
import fenvor.financa.core.designsystem.component.ScreenMargin
import fenvor.financa.core.designsystem.component.SectionTitle
import fenvor.financa.core.designsystem.component.TopBar
import fenvor.financa.core.designsystem.theme.FenvorTheme
import java.util.Locale

/** What the app keeps on this phone, counted only when the storage screen opens. */
data class StorageSummary(
    val accounts: Int,
    val cards: Int,
    val categories: Int,
    val transactions: Int,
    /** The app's private folder without its caches: database and preferences. */
    val bytes: Long,
)

/** Shows the money data on this phone and deletes it. [summary] is null while it is being counted. */
@Composable
fun StorageScreen(
    summary: StorageSummary?,
    onBack: () -> Unit,
    onDeleteAllData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FenvorTheme.colors
    val context = LocalContext.current
    Column(modifier.fillMaxSize()) {
        TopBar("Armazenamento local", navigationIcon = R.drawable.ic_arrow_back, navigationLabel = "Voltar", onNavigationClick = onBack)
        LazyColumn(Modifier.navigationBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Text(
                    "Seus dados ficam só neste aparelho, sem backup na nuvem. Excluir apaga os dados abaixo; as configurações do app continuam.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.dim,
                    modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 8.dp),
                )
            }
            item { SectionTitle("Seus dados") }
            item {
                Group {
                    val counts = listOf(
                        "Contas" to summary?.accounts,
                        "Cartões" to summary?.cards,
                        "Categorias" to summary?.categories,
                        "Lançamentos" to summary?.transactions,
                    )
                    counts.forEachIndexed { i, (label, count) ->
                        if (i > 0) Divider()
                        DataRow(label, count?.let { "%,d".format(Locale.forLanguageTag("pt-BR"), it) })
                    }
                }
            }
            item { Spacer(Modifier.size(12.dp)) }
            item {
                Group {
                    DataRow("Espaço ocupado", summary?.let { Formatter.formatShortFileSize(context, it.bytes) })
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.Center) {
                    DeleteButton(
                        label = "Excluir todos os dados",
                        confirmTitle = "Excluir todos os dados?",
                        confirmText = "Contas, cartões, categorias, lançamentos, fixos e parcelas serão apagados deste aparelho. " +
                            "O tema e a leitura de notificações continuam, mas os aplicativos lidos perdem a conta e o cartão ligados. " +
                            "Não existe backup, então não dá para desfazer.",
                        onDelete = onDeleteAllData,
                        confirmLabel = "Excluir tudo",
                    )
                }
            }
        }
    }
}

/** A label and its value; "…" while [value] is still being counted. */
@Composable
private fun DataRow(label: String, value: String?) {
    val colors = FenvorTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.text, modifier = Modifier.weight(1f))
        Text(value ?: "…", style = MaterialTheme.typography.titleSmall, color = colors.slate)
    }
}
