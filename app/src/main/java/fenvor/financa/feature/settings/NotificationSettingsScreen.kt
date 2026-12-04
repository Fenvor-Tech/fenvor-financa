package fenvor.financa.feature.settings

import fenvor.financa.R
import fenvor.financa.core.data.NotificationAppEntity
import fenvor.financa.core.data.NotificationRuleEntity
import fenvor.financa.core.data.NotificationRuleKind
import fenvor.financa.core.designsystem.component.FenvorCard
import fenvor.financa.core.designsystem.component.EmptyState
import fenvor.financa.core.designsystem.component.IconTile
import fenvor.financa.core.designsystem.component.PrimaryButton
import fenvor.financa.core.designsystem.component.ScreenMargin
import fenvor.financa.core.designsystem.component.SecondaryButton
import fenvor.financa.core.designsystem.component.SectionTitle
import fenvor.financa.core.designsystem.component.TextInput
import fenvor.financa.core.designsystem.component.TopBar
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.model.Account
import fenvor.financa.core.model.CreditCard
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * "Leitura de notificações": the system permission, the apps whose notifications become
 * transactions, and the text rules that tell a purchase from a reminder.
 */
@Composable
fun NotificationSettingsScreen(
    accessGranted: Boolean,
    onGrantAccess: () -> Unit,
    apps: List<NotificationAppEntity>,
    accounts: List<Account>,
    cards: List<CreditCard>,
    rules: List<NotificationRuleEntity>,
    onAddApp: (InstalledApp) -> Unit,
    onAppClick: (packageName: String) -> Unit,
    onAddRule: (NotificationRuleKind, String) -> Unit,
    onDeleteRule: (id: Long) -> Unit,
    onRestoreRules: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickingApp by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxSize()) {
        TopBar("Leitura de notificações", navigationIcon = R.drawable.ic_arrow_back, navigationLabel = "Voltar", onNavigationClick = onBack)
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item(key = "access") { AccessCard(accessGranted, onGrantAccess) }
            item(key = "apps-title") {
                SectionTitle("Aplicativos", icon = R.drawable.ic_notifications, count = apps.size, actionLabel = "Adicionar", onAction = { pickingApp = true })
            }
            item(key = "apps") {
                if (apps.isEmpty()) {
                    EmptyState(
                        title = "Nenhum aplicativo",
                        message = "Escolha os apps do seu banco. Só as notificações deles são lidas.",
                        icon = R.drawable.ic_notifications,
                        modifier = Modifier.padding(horizontal = ScreenMargin),
                    ) {
                        Spacer(Modifier.height(14.dp))
                        SecondaryButton("Escolher aplicativo", { pickingApp = true }, icon = R.drawable.ic_add)
                    }
                } else {
                    Group {
                        apps.forEachIndexed { i, app ->
                            if (i > 0) Divider()
                            AppRow(app, accounts, cards, onClick = { onAppClick(app.packageName) })
                        }
                    }
                }
            }
            item(key = "rules-title") {
                SectionTitle("Regras de texto", icon = R.drawable.ic_sell, actionLabel = "Restaurar padrão", onAction = onRestoreRules)
            }
            item(key = "rules-help") {
                Text(
                    "Uma notificação vira lançamento quando tem um valor em R$, alguma palavra de transação e nenhuma palavra de ignorar. Maiúsculas e acentos não importam.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FenvorTheme.colors.faint,
                    modifier = Modifier.padding(horizontal = ScreenMargin).padding(bottom = 12.dp),
                )
            }
            RuleKinds.forEach { (kind, title, description) ->
                item(key = "rules-$kind") {
                    RuleGroup(
                        title = title,
                        description = description,
                        rules = rules.filter { it.kind == kind },
                        onAdd = { onAddRule(kind, it) },
                        onDelete = onDeleteRule,
                    )
                }
            }
        }
    }
    if (pickingApp) {
        InstalledAppSheet(exclude = apps.map { it.packageName }.toSet(), onPick = onAddApp, onDismiss = { pickingApp = false })
    }
}

private data class RuleKindInfo(val kind: NotificationRuleKind, val title: String, val description: String)

private val RuleKinds = listOf(
    RuleKindInfo(NotificationRuleKind.TRANSACTION, "Palavras de transação", "Pelo menos uma precisa aparecer."),
    RuleKindInfo(NotificationRuleKind.IGNORE, "Ignorar quando tiver", "Avisos, lembretes e ofertas: a notificação é descartada."),
    RuleKindInfo(NotificationRuleKind.INCOME, "É receita quando tiver", "O lançamento entra como receita em vez de despesa."),
)

@Composable
private fun AccessCard(granted: Boolean, onGrantAccess: () -> Unit) {
    val colors = FenvorTheme.colors
    FenvorCard(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(
                if (granted) R.drawable.ic_check else R.drawable.ic_notifications,
                tint = if (granted) colors.income else colors.accent2,
                background = if (granted) colors.income.copy(alpha = 0.14f) else colors.accentSoft,
                size = 44.dp,
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(if (granted) "Leitura ativada" else "Permita o acesso às notificações", style = MaterialTheme.typography.titleSmall, color = colors.text)
                Text(
                    if (granted) {
                        "As compras dos apps abaixo entram sozinhas. Nada sai do aparelho."
                    } else {
                        "Sem isso o app não vê os avisos do banco. Ative \"Fenvor Finança\" na tela que vai abrir."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.faint,
                )
            }
        }
        if (!granted) {
            Spacer(Modifier.height(14.dp))
            PrimaryButton("Permitir acesso", onGrantAccess)
        }
    }
}

@Composable
private fun AppRow(app: NotificationAppEntity, accounts: List<Account>, cards: List<CreditCard>, onClick: () -> Unit) {
    val colors = FenvorTheme.colors
    val targets = listOfNotNull(
        accounts.firstOrNull { it.id == app.accountId }?.name,
        cards.firstOrNull { it.id == app.cardId }?.nickname,
    )
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Configurar", onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app.packageName)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(app.label, style = MaterialTheme.typography.titleSmall, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (targets.isEmpty()) "Escolha onde lançar" else "Lança em ${targets.joinToString(" · ")}",
                style = MaterialTheme.typography.bodySmall,
                color = if (targets.isEmpty()) colors.danger else colors.faint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = colors.faint2)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RuleGroup(
    title: String,
    description: String,
    rules: List<NotificationRuleEntity>,
    onAdd: (String) -> Unit,
    onDelete: (Long) -> Unit,
) {
    val colors = FenvorTheme.colors
    var draft by rememberSaveable(title) { mutableStateOf("") }
    val add = {
        onAdd(draft)
        draft = ""
    }
    FenvorCard(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin, vertical = 6.dp), cornerMark = false) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = colors.text)
        Text(description, style = MaterialTheme.typography.bodySmall, color = colors.faint)
        Spacer(Modifier.height(12.dp))
        if (rules.isEmpty()) {
            Text("Nenhuma palavra.", style = MaterialTheme.typography.bodySmall, color = colors.faint)
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rules.forEach { RuleChip(it.text, onDelete = { onDelete(it.id) }) }
            }
        }
        Row(verticalAlignment = Alignment.Bottom) {
            TextInput(
                value = draft,
                onValueChange = { draft = it.take(40) },
                label = "Nova palavra",
                placeholder = "Ex.: compra aprovada",
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
            )
            IconButton(onClick = add, enabled = draft.isNotBlank(), modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = "Adicionar palavra", tint = if (draft.isNotBlank()) colors.accent2 else colors.faint2)
            }
        }
    }
}

@Composable
private fun RuleChip(text: String, onDelete: () -> Unit) {
    val colors = FenvorTheme.colors
    Row(
        Modifier
            .background(colors.bg2, CircleShape)
            .clickable(onClickLabel = "Remover $text", onClick = onDelete)
            .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = colors.text)
        Spacer(Modifier.width(6.dp))
        Icon(painterResource(R.drawable.ic_close), contentDescription = null, tint = colors.faint, modifier = Modifier.size(16.dp))
    }
}

@Composable
internal fun Group(content: @Composable () -> Unit) {
    FenvorCard(
        Modifier.fillMaxWidth().padding(horizontal = ScreenMargin),
        cornerMark = false,
        contentPadding = PaddingValues(vertical = 4.dp),
    ) { content() }
}

@Composable
internal fun Divider() {
    HorizontalDivider(color = FenvorTheme.colors.border, modifier = Modifier.padding(horizontal = 16.dp))
}
