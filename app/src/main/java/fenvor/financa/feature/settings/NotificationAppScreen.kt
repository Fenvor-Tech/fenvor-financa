package fenvor.financa.feature.settings

import fenvor.financa.R
import fenvor.financa.core.data.NotificationAppEntity
import fenvor.financa.core.data.NotificationChannelEntity
import fenvor.financa.core.designsystem.component.Field
import fenvor.financa.core.designsystem.component.GenericAccountIcon
import fenvor.financa.core.designsystem.component.GenericCardIcon
import fenvor.financa.core.designsystem.component.InstitutionMark
import fenvor.financa.core.designsystem.component.PickerRow
import fenvor.financa.core.designsystem.component.PickerSheet
import fenvor.financa.core.designsystem.component.ScreenMargin
import fenvor.financa.core.designsystem.component.SectionTitle
import fenvor.financa.core.designsystem.component.SheetEmpty
import fenvor.financa.core.designsystem.component.SheetRow
import fenvor.financa.core.designsystem.component.SwitchRow
import fenvor.financa.core.designsystem.component.TopBar
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.model.Account
import fenvor.financa.core.model.CreditCard
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

private enum class Picking { ACCOUNT, CARD }

/**
 * One monitored app: where its transactions go, and which of its notification categories
 * (Android channels) are read. Categories show up as notifications arrive on them.
 */
@Composable
fun NotificationAppScreen(
    app: NotificationAppEntity,
    channels: List<NotificationChannelEntity>,
    accounts: List<Account>,
    cards: List<CreditCard>,
    onChange: (NotificationAppEntity) -> Unit,
    onChannelToggle: (channelId: String, enabled: Boolean) -> Unit,
    onRemove: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FenvorTheme.colors
    var picking by rememberSaveable { mutableStateOf<Picking?>(null) }
    val account = accounts.firstOrNull { it.id == app.accountId }
    val card = cards.firstOrNull { it.id == app.cardId }
    Column(modifier.fillMaxSize()) {
        TopBar(app.label, navigationIcon = R.drawable.ic_arrow_back, navigationLabel = "Voltar", onNavigationClick = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Column(Modifier.padding(horizontal = ScreenMargin)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                    AppIcon(app.packageName, size = 48.dp)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(app.label, style = MaterialTheme.typography.titleMedium, color = colors.text)
                        Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = colors.faint)
                    }
                }
                Field("Conta", info = "Pix, débito, transferências e receitas deste app entram nesta conta.") {
                    PickerRow(
                        text = account?.name,
                        placeholder = "Escolher conta",
                        onClick = { picking = Picking.ACCOUNT },
                        leading = { account?.let { InstitutionMark(it.institution, GenericAccountIcon, size = 40.dp) } },
                    )
                }
                Field(
                    "Cartão de crédito",
                    info = "Compras no crédito entram neste cartão. Se a notificação citar o final de outro cartão seu, ela vai para aquele cartão.",
                ) {
                    PickerRow(
                        text = card?.nickname,
                        placeholder = "Escolher cartão",
                        onClick = { picking = Picking.CARD },
                        leading = { card?.let { InstitutionMark(it.issuer, GenericCardIcon, size = 40.dp) } },
                    )
                }
                if (account == null && card == null) {
                    Text(
                        "Escolha uma conta ou um cartão: sem isso as notificações deste app não viram lançamento.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.danger,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
            SectionTitle("Categorias de notificação", icon = R.drawable.ic_category, count = channels.size)
            if (channels.isEmpty()) {
                Text(
                    "Nenhuma notificação deste app chegou ainda. Cada tipo de aviso (compras, ofertas, lembretes…) aparece aqui quando chegar, e você pode desligar os que não são compras.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.faint,
                    modifier = Modifier.padding(horizontal = ScreenMargin),
                )
            } else {
                Group {
                    channels.forEachIndexed { i, channel ->
                        if (i > 0) Divider()
                        Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            SwitchRow(
                                title = channel.channelId.readable(),
                                description = "Última: ${channel.example}",
                                checked = channel.enabled,
                                onCheckedChange = { onChannelToggle(channel.channelId, it) },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            TextButton(onClick = onRemove, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Parar de ler este aplicativo", style = MaterialTheme.typography.labelLarge, color = colors.danger)
            }
        }
    }
    when (picking) {
        Picking.ACCOUNT -> PickerSheet("Conta", onDismiss = { picking = null }) { close ->
            if (accounts.isEmpty()) SheetEmpty("Nenhuma conta cadastrada ainda.")
            SheetRow("Nenhuma", selected = app.accountId == null, onClick = { onChange(app.copy(accountId = null)); close() }, divider = accounts.isNotEmpty()) {
                InstitutionMark(fenvor.financa.core.model.Institution.GENERIC, GenericAccountIcon)
            }
            accounts.forEach { a ->
                SheetRow(a.name, selected = a.id == app.accountId, onClick = { onChange(app.copy(accountId = a.id)); close() }, divider = a != accounts.last()) {
                    InstitutionMark(a.institution, GenericAccountIcon)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Picking.CARD -> PickerSheet("Cartão de crédito", onDismiss = { picking = null }) { close ->
            if (cards.isEmpty()) SheetEmpty("Nenhum cartão cadastrado ainda.")
            SheetRow("Nenhum", selected = app.cardId == null, onClick = { onChange(app.copy(cardId = null)); close() }, divider = cards.isNotEmpty()) {
                InstitutionMark(fenvor.financa.core.model.Institution.GENERIC, GenericCardIcon)
            }
            cards.forEach { c ->
                SheetRow(c.nickname, selected = c.id == app.cardId, onClick = { onChange(app.copy(cardId = c.id)); close() }, divider = c != cards.last()) {
                    InstitutionMark(c.issuer, GenericCardIcon)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        null -> Unit
    }
}

/** "purchase_alerts" → "Purchase alerts": Android only gives other apps' category ids. */
private fun String.readable(): String =
    replace(Regex("[_.\\-]+"), " ").trim().ifEmpty { this }.replaceFirstChar { it.titlecase() }
