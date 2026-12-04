package fenvor.financa.feature.home

import fenvor.financa.R
import fenvor.financa.core.designsystem.component.FenvorCard
import fenvor.financa.core.designsystem.component.FenvorLogo
import fenvor.financa.core.designsystem.component.AmountText
import fenvor.financa.core.designsystem.component.DonutChart
import fenvor.financa.core.designsystem.component.DonutSlice
import fenvor.financa.core.designsystem.component.EmptyState
import fenvor.financa.core.designsystem.component.GenericAccountIcon
import fenvor.financa.core.designsystem.component.IconTile
import fenvor.financa.core.designsystem.component.InstitutionMark
import fenvor.financa.core.designsystem.component.LocalHideValues
import fenvor.financa.core.designsystem.component.OutlineButton
import fenvor.financa.core.designsystem.component.ScreenMargin
import fenvor.financa.core.designsystem.component.SectionTitle
import fenvor.financa.core.designsystem.component.drawable
import fenvor.financa.core.designsystem.component.label
import fenvor.financa.core.designsystem.component.name
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.designsystem.theme.TileShape
import fenvor.financa.core.format.Dates
import fenvor.financa.core.model.FinanceData
import fenvor.financa.feature.reports.CategorySpending
import fenvor.financa.feature.transactions.TransactionItem
import fenvor.financa.feature.transactions.TransactionRow
import fenvor.financa.feature.wallet.AccountSummary
import fenvor.financa.feature.wallet.CardSummary
import fenvor.financa.feature.wallet.CardVisual
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth

@Immutable
data class HomeUiState(
    val greeting: String,
    val month: YearMonth,
    val totalBalanceCents: Long,
    /** Balance expected at the end of [month]. */
    val forecastCents: Long,
    val monthExpenseCents: Long,
    val accounts: List<AccountSummary>,
    val cards: List<CardSummary>,
    val spending: List<CategorySpending>,
    val recent: List<TransactionItem>,
) {
    companion object {
        fun from(data: FinanceData, today: LocalDate, hour: Int): HomeUiState {
            val month = YearMonth.from(today)
            val accounts = AccountSummary.all(data).filter { !it.account.archived }
            return HomeUiState(
                greeting = when (hour) {
                    in 5..11 -> "Bom dia"
                    in 12..17 -> "Boa tarde"
                    else -> "Boa noite"
                },
                month = month,
                totalBalanceCents = accounts.filter { it.inTotal }.sumOf { it.balanceCents },
                forecastCents = data.forecastEndOfMonth(today),
                monthExpenseCents = data.totals(month).second,
                accounts = accounts,
                cards = CardSummary.all(data, today).filter { !it.card.archived },
                spending = CategorySpending.of(data, month),
                // Future installments and bills are not "recent": they show up in their own month.
                recent = data.transactions.filter { !it.date.isAfter(today) }.sortedByDescending { it.date }.take(5)
                    .map { TransactionItem.from(data, it) },
            )
        }
    }
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onToggleHideValues: () -> Unit,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWallet: () -> Unit,
    onAddAccount: () -> Unit,
    onAddCard: () -> Unit,
    onCardClick: (cardId: Long) -> Unit,
    onPayCard: (cardId: Long) -> Unit,
    onOpenCategories: () -> Unit,
    onOpenCommitments: () -> Unit,
    onOpenReports: () -> Unit,
    onSeeAllTransactions: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 24.dp),
    ) {
        item(key = "top") { TopRow(state.greeting, darkTheme, onToggleTheme, onOpenSettings) }
        item(key = "accounts") { BalanceAndAccountsCard(state, onToggleHideValues, onAddAccount, onOpenWallet) }
        item(key = "cards") { CardsCard(state.cards, onAddCard, onCardClick, onPayCard) }
        item(key = "commitments") {
            Shortcut(
                R.drawable.ic_calendar_today,
                "Fixos e parcelas",
                "Salário, serviços mensais, parcelamentos e financiamentos.",
                onOpenCommitments,
            )
        }
        item(key = "categories") {
            Shortcut(R.drawable.ic_category, "Personalizar categorias", "Toque aqui para criar e editar suas categorias.", onOpenCategories)
        }
        if (state.spending.isNotEmpty()) {
            item(key = "spending-title") {
                SectionTitle("Gastos de ${Dates.monthYearTitle(state.month).substringBefore(' ').lowercase()}", icon = R.drawable.ic_category, actionLabel = "Relatórios", onAction = onOpenReports)
            }
            item(key = "spending") { SpendingCard(state.spending, state.monthExpenseCents) }
        }
        if (state.recent.isNotEmpty()) {
            item(key = "recent-title") {
                SectionTitle("Últimos lançamentos", icon = R.drawable.ic_receipt_long, actionLabel = "Ver tudo", onAction = onSeeAllTransactions)
            }
            item(key = "recent") {
                val colors = FenvorTheme.colors
                FenvorCard(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin), cornerMark = false, contentPadding = PaddingValues(vertical = 4.dp)) {
                    state.recent.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))
                        TransactionRow(item, onClick = { onTransactionClick(item.id) })
                    }
                }
            }
        }
    }
}

/** Logo, greeting and app name, then the light/dark toggle and the settings button. */
@Composable
private fun TopRow(greeting: String, darkTheme: Boolean, onToggleTheme: () -> Unit, onOpenSettings: () -> Unit) {
    val colors = FenvorTheme.colors
    val haptic = LocalHapticFeedback.current
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = ScreenMargin, end = 8.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FenvorLogo(Modifier.height(42.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("$greeting,", style = MaterialTheme.typography.bodyMedium, color = colors.dim)
            Text("Fenvor Finança", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.text)
        }
        IconButton(onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.ToggleOn)
            onToggleTheme()
        }) {
            // Shows the mode a tap switches to.
            Crossfade(darkTheme, label = "themeIcon") { dark ->
                Icon(
                    painterResource(if (dark) R.drawable.ic_light_mode else R.drawable.ic_dark_mode),
                    contentDescription = if (dark) "Usar tema claro" else "Usar tema escuro",
                    tint = colors.slate,
                )
            }
        }
        IconButton(onClick = onOpenSettings) {
            Icon(painterResource(R.drawable.ic_settings), contentDescription = "Configurações", tint = colors.slate)
        }
    }
}

private val HomeCardModifier = Modifier
    .fillMaxWidth()
    .padding(horizontal = ScreenMargin, vertical = 8.dp)

/** "Saldo geral" and the end-of-month forecast beside it, with the hide-values eye, then "Minhas contas". */
@Composable
private fun BalanceAndAccountsCard(
    state: HomeUiState,
    onToggleHideValues: () -> Unit,
    onAddAccount: () -> Unit,
    onOpenWallet: () -> Unit,
) {
    val colors = FenvorTheme.colors
    val hidden = LocalHideValues.current
    val haptic = LocalHapticFeedback.current
    FenvorCard(HomeCardModifier, contentPadding = PaddingValues(start = 20.dp, end = 12.dp, top = 22.dp, bottom = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Saldo geral", style = MaterialTheme.typography.bodyMedium, color = colors.dim)
                AmountText(state.totalBalanceCents, style = MaterialTheme.typography.displaySmall, color = colors.text, countUp = true, shrinkTo = 18.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text("PREVISÃO", style = MaterialTheme.typography.labelSmall, color = colors.faint)
                AmountText(
                    state.forecastCents,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (state.forecastCents < 0) colors.danger else colors.accent,
                    countUp = true,
                )
                Text("fim de ${Dates.monthShort(state.month).lowercase()}", style = MaterialTheme.typography.bodySmall, color = colors.faint)
            }
            IconButton(onClick = {
                haptic.performHapticFeedback(if (hidden) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onToggleHideValues()
            }) {
                Icon(
                    painterResource(if (hidden) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                    contentDescription = if (hidden) "Mostrar valores" else "Ocultar valores",
                    tint = colors.dim,
                )
            }
        }
        Column(Modifier.padding(end = 8.dp)) {
            HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 18.dp))
            CardTitle("Minhas contas")
            if (state.accounts.isEmpty()) {
                EmptyState(
                    title = "Acompanhe suas contas",
                    message = "Cadastre suas contas para ver o saldo de cada uma em um só lugar.",
                    icon = R.drawable.ic_account_balance,
                    bordered = false,
                )
            } else {
                Column(Modifier.padding(vertical = 8.dp)) {
                    state.accounts.forEach { summary ->
                        val account = summary.account
                        ListRow(
                            leading = { InstitutionMark(account.institution, GenericAccountIcon, size = 38.dp) },
                            title = account.name,
                            subtitle = account.institution.name("Carteira"),
                            cents = summary.balanceCents,
                            onClick = onOpenWallet,
                            hideAmount = account.hideBalance,
                        )
                    }
                }
            }
            OutlineButton("Adicionar conta", onAddAccount)
        }
    }
}

@Composable
private fun CardsCard(cards: List<CardSummary>, onAddCard: () -> Unit, onCardClick: (Long) -> Unit, onPayCard: (Long) -> Unit) {
    FenvorCard(HomeCardModifier, contentPadding = PaddingValues(20.dp)) {
        CardTitle("Meus cartões")
        if (cards.isEmpty()) {
            EmptyState(
                title = "Acompanhe suas faturas",
                message = "Cadastre seus cartões de crédito para acompanhar fatura e limite.",
                icon = R.drawable.ic_credit_card,
                bordered = false,
            )
        } else {
            CardsColumn(cards, onCardClick, onPayCard, Modifier.padding(top = 14.dp, bottom = 18.dp))
        }
        OutlineButton("Adicionar cartão", onAddCard)
    }
}

/** The cards one below the other, each showing its open invoice, as in Carteira. */
@Composable
private fun CardsColumn(cards: List<CardSummary>, onCardClick: (Long) -> Unit, onPayCard: (Long) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        cards.forEach { summary ->
            CardVisual(summary, onClick = { onCardClick(summary.card.id) }, onPay = { onPayCard(summary.card.id) })
        }
    }
}

@Composable
private fun Shortcut(icon: Int, title: String, text: String, onClick: () -> Unit) {
    val colors = FenvorTheme.colors
    FenvorCard(
        HomeCardModifier,
        onClick = onClick,
        onClickLabel = "Abrir $title",
        cornerMark = false,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, tint = colors.accent2, background = colors.accentSoft, size = 46.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = colors.text)
                Text(text, style = MaterialTheme.typography.bodySmall, color = colors.faint)
            }
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = colors.accent2)
        }
    }
}

@Composable
private fun CardTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = FenvorTheme.colors.text,
        modifier = Modifier.semantics { heading() },
    )
}

/** Account or card line: colored icon, name and detail, amount. */
@Composable
private fun ListRow(
    leading: @Composable () -> Unit,
    title: String,
    subtitle: String,
    cents: Long,
    onClick: () -> Unit,
    hideAmount: Boolean = false,
) {
    val colors = FenvorTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(TileShape)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.faint, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        // An account with its balance hidden stays masked even when the eye is open.
        CompositionLocalProvider(LocalHideValues provides (hideAmount || LocalHideValues.current)) {
            AmountText(cents, style = MaterialTheme.typography.titleSmall, color = colors.text)
        }
    }
}

@Composable
private fun SpendingCard(spending: List<CategorySpending>, totalCents: Long) {
    val colors = FenvorTheme.colors
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    FenvorCard(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DonutChart(
                slices = spending.map { DonutSlice(it.cents, Color(it.category.color)) },
                selectedIndex = selected,
                onSelect = { selected = it },
                contentDescription = "Gráfico de gastos por categoria",
                size = 124.dp,
                thickness = 12.dp,
            ) {
                val focus = selected?.let(spending::getOrNull)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (focus != null) "${(focus.fraction * 100).toInt()}%" else "TOTAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = focus?.let { Color(it.category.color) } ?: colors.faint,
                    )
                    AmountText(focus?.cents ?: totalCents, style = MaterialTheme.typography.labelMedium, color = colors.text)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                spending.take(5).forEachIndexed { index, item ->
                    val dim = selected != null && selected != index
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).background(Color(item.category.color).copy(alpha = if (dim) 0.3f else 1f), CircleShape))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            item.category.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (dim) colors.faint else colors.slate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text("${(item.fraction * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = colors.faint)
                    }
                }
            }
        }
    }
}
