package fenvor.financa.feature.wallet

import fenvor.financa.R
import fenvor.financa.core.designsystem.component.FenvorCard
import fenvor.financa.core.designsystem.component.AmountText
import fenvor.financa.core.designsystem.component.EmptyState
import fenvor.financa.core.designsystem.component.GenericAccountIcon
import fenvor.financa.core.designsystem.component.InstitutionMark
import fenvor.financa.core.designsystem.component.LocalHideValues
import fenvor.financa.core.designsystem.component.PageHeader
import fenvor.financa.core.designsystem.component.ScreenMargin
import fenvor.financa.core.designsystem.component.SecondaryButton
import fenvor.financa.core.designsystem.component.SectionTitle
import fenvor.financa.core.designsystem.component.drawable
import fenvor.financa.core.designsystem.component.name
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.model.FinanceData
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Immutable
data class WalletUiState(
    val totalBalanceCents: Long,
    val accounts: List<AccountSummary>,
    val cards: List<CardSummary>,
) {
    companion object {
        fun from(data: FinanceData, today: LocalDate): WalletUiState {
            val accounts = AccountSummary.all(data)
            return WalletUiState(
                totalBalanceCents = accounts.filter { !it.account.hideBalance }.sumOf { it.balanceCents },
                accounts = accounts,
                cards = CardSummary.all(data, today),
            )
        }
    }
}

@Composable
fun WalletScreen(
    state: WalletUiState,
    onAccountClick: (Long) -> Unit,
    onCardClick: (Long) -> Unit,
    onAddAccount: () -> Unit,
    onAddCard: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colors = FenvorTheme.colors
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 24.dp),
    ) {
        item(key = "header") {
            PageHeader("Patrimônio", "Carteira", description = "Suas contas e cartões")
            FenvorCard(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin)) {
                Text("SALDO EM CONTAS", style = MaterialTheme.typography.labelSmall, color = colors.faint, modifier = Modifier.padding(start = 14.dp))
                Spacer(Modifier.height(4.dp))
                AmountText(state.totalBalanceCents, style = MaterialTheme.typography.displaySmall, color = colors.text, countUp = true)
                Text(
                    "${state.accounts.size} ${if (state.accounts.size == 1) "conta" else "contas"} · " +
                        "${state.cards.size} ${if (state.cards.size == 1) "cartão" else "cartões"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.faint,
                )
            }
        }
        item(key = "accounts-title") {
            SectionTitle("Contas", icon = R.drawable.ic_account_balance_wallet, count = state.accounts.size, actionLabel = "Nova conta", onAction = onAddAccount)
        }
        item(key = "accounts") {
            if (state.accounts.isEmpty()) {
                EmptyState(
                    title = "Nenhuma conta",
                    message = "Cadastre sua conta corrente, poupança ou o dinheiro da carteira.",
                    icon = R.drawable.ic_account_balance,
                    modifier = Modifier.padding(horizontal = ScreenMargin),
                ) {
                    Spacer(Modifier.height(14.dp))
                    SecondaryButton("Cadastrar conta", onAddAccount, icon = R.drawable.ic_add)
                }
            } else {
                FenvorCard(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin), cornerMark = false, contentPadding = PaddingValues(vertical = 4.dp)) {
                    state.accounts.forEachIndexed { index, summary ->
                        if (index > 0) HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))
                        AccountRow(summary, onClick = { onAccountClick(summary.account.id) })
                    }
                }
            }
        }
        item(key = "cards-title") {
            SectionTitle("Cartões", icon = R.drawable.ic_credit_card, count = state.cards.size, actionLabel = "Novo cartão", onAction = onAddCard)
        }
        if (state.cards.isEmpty()) {
            item(key = "cards-empty") {
                EmptyState(
                    title = "Nenhum cartão",
                    message = "Cadastre um cartão para acompanhar a fatura e o limite. Não pedimos o número do cartão.",
                    icon = R.drawable.ic_add_card,
                    modifier = Modifier.padding(horizontal = ScreenMargin),
                ) {
                    Spacer(Modifier.height(14.dp))
                    SecondaryButton("Cadastrar cartão", onAddCard, icon = R.drawable.ic_add)
                }
            }
        }
        items(state.cards, key = { "card-${it.card.id}" }, contentType = { "card" }) { summary ->
            val card = summary.card
            CardVisual(
                nickname = card.nickname,
                issuer = card.issuer,
                lastFourDigits = card.lastFourDigits,
                dueDay = card.dueDay,
                color = card.color,
                invoice = summary,
                onClick = { onCardClick(card.id) },
                modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun AccountRow(summary: AccountSummary, onClick: () -> Unit) {
    val account = summary.account
    val colors = FenvorTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Editar conta", onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InstitutionMark(account.institution, GenericAccountIcon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(account.name, style = MaterialTheme.typography.titleSmall, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(
                    account.institution.name("Carteira"),
                    "saldo oculto".takeIf { account.hideBalance },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = colors.faint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        CompositionLocalProvider(LocalHideValues provides (account.hideBalance || LocalHideValues.current)) {
            AmountText(summary.balanceCents, style = MaterialTheme.typography.titleSmall, color = colors.text)
        }
    }
}
