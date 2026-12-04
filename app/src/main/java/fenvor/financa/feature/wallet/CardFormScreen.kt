package fenvor.financa.feature.wallet

import fenvor.financa.R
import fenvor.financa.core.designsystem.component.ColorSwatches
import fenvor.financa.core.designsystem.component.CurrencyInput
import fenvor.financa.core.designsystem.component.Field
import fenvor.financa.core.designsystem.component.FormScaffold
import fenvor.financa.core.designsystem.component.GenericAccountIcon
import fenvor.financa.core.designsystem.component.GenericCardIcon
import fenvor.financa.core.designsystem.component.IconTile
import fenvor.financa.core.designsystem.component.InstitutionMark
import fenvor.financa.core.designsystem.component.OutlineButton
import fenvor.financa.core.designsystem.component.PickerRow
import fenvor.financa.core.designsystem.component.PickerSheet
import fenvor.financa.core.designsystem.component.SearchInput
import fenvor.financa.core.designsystem.component.SelectBox
import fenvor.financa.core.designsystem.component.SheetEmpty
import fenvor.financa.core.designsystem.component.SheetRow
import fenvor.financa.core.designsystem.component.TextInput
import fenvor.financa.core.designsystem.component.drawable
import fenvor.financa.core.designsystem.component.label
import fenvor.financa.core.designsystem.component.name
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.designsystem.theme.SwatchColors
import fenvor.financa.core.model.Account
import fenvor.financa.core.model.CreditCard
import fenvor.financa.core.model.FinanceData
import fenvor.financa.core.model.Institution
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.text.Normalizer

@Immutable
data class CardFormUiState(
    val editingId: Long? = null,
    val nickname: String = "",
    val issuer: Institution? = null,
    /** Digits only, 0 to 4 of them; empty means "not informed". */
    val lastFourDigits: String = "",
    val limitCents: Long = 0,
    val closingDay: Int = 1,
    val dueDay: Int = 5,
    val paymentAccountId: Long? = null,
    val color: Long = SwatchColors.first(),
    val accounts: List<Account> = emptyList(),
) {
    val lastFourValid: Boolean get() = lastFourDigits.isEmpty() || lastFourDigits.length == 4
    val canSave: Boolean get() = nickname.isNotBlank() && lastFourValid

    /** The card to save: a new one (id 0) unless editing. */
    fun toCard() = CreditCard(
        id = editingId ?: 0,
        nickname = nickname.trim(),
        issuer = issuer ?: Institution.GENERIC,
        lastFourDigits = lastFourDigits.ifEmpty { null },
        limitCents = limitCents,
        closingDay = closingDay,
        dueDay = dueDay,
        paymentAccountId = paymentAccountId,
        color = color,
    )

    companion object {
        /** Empty form, or the form filled with card [id] when it exists. */
        fun from(data: FinanceData, id: Long?): CardFormUiState {
            val c = data.card(id) ?: return CardFormUiState(accounts = data.accounts)
            return CardFormUiState(
                editingId = c.id,
                nickname = c.nickname,
                issuer = c.issuer,
                lastFourDigits = c.lastFourDigits.orEmpty(),
                limitCents = c.limitCents,
                closingDay = c.closingDay,
                dueDay = c.dueDay,
                paymentAccountId = c.paymentAccountId,
                color = c.color,
                accounts = data.accounts,
            )
        }
    }
}

sealed interface CardFormAction {
    data class SetNickname(val text: String) : CardFormAction
    data class SetIssuer(val issuer: Institution) : CardFormAction
    data class SetLastFour(val text: String) : CardFormAction
    data class SetLimit(val cents: Long) : CardFormAction
    data class SetClosingDay(val day: Int) : CardFormAction
    data class SetDueDay(val day: Int) : CardFormAction
    data class SetPaymentAccount(val accountId: Long?) : CardFormAction
    data class SetColor(val color: Long) : CardFormAction
}

private const val MAX_NAME = 40

fun CardFormUiState.reduce(action: CardFormAction): CardFormUiState = when (action) {
    is CardFormAction.SetNickname -> copy(nickname = action.text.take(MAX_NAME))
    is CardFormAction.SetIssuer -> copy(issuer = action.issuer)
    is CardFormAction.SetLastFour -> copy(lastFourDigits = action.text.filter(Char::isDigit).take(4))
    is CardFormAction.SetLimit -> copy(limitCents = action.cents)
    is CardFormAction.SetClosingDay -> copy(closingDay = action.day.coerceIn(1, 31))
    is CardFormAction.SetDueDay -> copy(dueDay = action.day.coerceIn(1, 31))
    is CardFormAction.SetPaymentAccount -> copy(paymentAccountId = action.accountId)
    is CardFormAction.SetColor -> copy(color = action.color)
}

/** Which picker sheet of the card form is open. */
private enum class CardSheet { ISSUER, CLOSING_DAY, DUE_DAY, ACCOUNT }

@Composable
fun CardFormScreen(
    state: CardFormUiState,
    onAction: (CardFormAction) -> Unit,
    onAddAccount: () -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    showTopBar: Boolean = true,
) {
    var sheet by rememberSaveable { mutableStateOf<CardSheet?>(null) }
    val creating = state.editingId == null
    FormScaffold(
        title = if (creating) "Novo cartão" else "Editar cartão",
        canSave = state.canSave,
        onSave = onSave,
        onClose = onClose,
        modifier = modifier,
        showTopBar = showTopBar,
        saveLabel = if (creating) "Criar cartão" else "Salvar",
    ) {
        // Live preview: the card updates as the fields are filled in.
        Spacer(Modifier.height(4.dp))
        CardVisual(
            nickname = state.nickname,
            issuer = state.issuer ?: Institution.GENERIC,
            lastFourDigits = state.lastFourDigits,
            dueDay = state.dueDay,
            color = state.color,
        )
        TextInput(state.nickname, { onAction(CardFormAction.SetNickname(it)) }, label = "Nome do cartão", placeholder = "Digite o nome do cartão")
        Field("Escolha um ícone") {
            PickerRow(
                text = state.issuer?.name("Cartão"),
                placeholder = "Selecione um ícone",
                onClick = { sheet = CardSheet.ISSUER },
                leading = { state.issuer?.let { InstitutionMark(it, GenericCardIcon, size = 44.dp) } },
            )
        }
        CurrencyInput(state.limitCents, { onAction(CardFormAction.SetLimit(it)) }, label = "Limite do cartão")
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Field("Fechamento", Modifier.weight(1f)) {
                SelectBox(dayLabel(state.closingDay), { sheet = CardSheet.CLOSING_DAY }, onClickLabel = "Escolher dia de fechamento")
            }
            Field("Vencimento", Modifier.weight(1f)) {
                SelectBox(dayLabel(state.dueDay), { sheet = CardSheet.DUE_DAY }, onClickLabel = "Escolher dia de vencimento")
            }
        }
        val account = state.accounts.firstOrNull { it.id == state.paymentAccountId }
        Field("Conta de pagamento", info = "A conta de onde sai o dinheiro para pagar a fatura deste cartão.") {
            PickerRow(
                text = account?.name,
                placeholder = "Selecione uma conta",
                onClick = { sheet = CardSheet.ACCOUNT },
                leading = { account?.let { AccountBadge(it) } },
            )
        }
        TextInput(
            value = state.lastFourDigits,
            onValueChange = { onAction(CardFormAction.SetLastFour(it)) },
            label = "Últimos 4 dígitos (opcional)",
            placeholder = "0000",
            hint = if (state.lastFourValid) {
                "Só os 4 finais, para reconhecer as notificações do banco. Nunca o número completo."
            } else {
                "Informe os 4 dígitos ou deixe vazio."
            },
            isError = !state.lastFourValid,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        )
        Field("Cor") {
            ColorSwatches(SwatchColors, state.color, { onAction(CardFormAction.SetColor(it)) })
        }
    }

    val dismiss = { sheet = null }
    when (sheet) {
        CardSheet.ISSUER -> InstitutionSheet(state.issuer, "Cartão", GenericCardIcon, { onAction(CardFormAction.SetIssuer(it)) }, dismiss)
        CardSheet.CLOSING_DAY -> DaySheet("Dia de fechamento", state.closingDay, { onAction(CardFormAction.SetClosingDay(it)) }, dismiss)
        CardSheet.DUE_DAY -> DaySheet("Dia de vencimento", state.dueDay, { onAction(CardFormAction.SetDueDay(it)) }, dismiss)
        CardSheet.ACCOUNT -> AccountSheet(
            accounts = state.accounts,
            selectedId = state.paymentAccountId,
            onSelect = { onAction(CardFormAction.SetPaymentAccount(it)) },
            onAddAccount = onAddAccount,
            onDismiss = dismiss,
        )
        null -> Unit
    }
}

private fun dayLabel(day: Int) = "Dia ${day.toString().padStart(2, '0')}"

@Composable
private fun AccountBadge(account: Account, size: Dp = 44.dp) {
    InstitutionMark(account.institution, GenericAccountIcon, size = size)
}

@Composable
private fun AccountSheet(
    accounts: List<Account>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    onAddAccount: () -> Unit,
    onDismiss: () -> Unit,
) {
    PickerSheet("Selecionar uma conta", onDismiss) { close ->
        if (accounts.isEmpty()) {
            SheetEmpty("Nenhuma conta cadastrada ainda.")
            OutlineButton(
                "Cadastrar conta",
                onClick = { close(); onAddAccount() },
                icon = R.drawable.ic_add,
                modifier = Modifier.padding(bottom = 24.dp),
            )
        } else {
            LazyColumn(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                item(key = "none") {
                    SheetRow(
                        text = "Nenhuma",
                        selected = selectedId == null,
                        onClick = { onSelect(null); close() },
                        divider = true,
                        leading = {
                            Box(Modifier.size(40.dp).border(1.dp, FenvorTheme.colors.border, CircleShape))
                        },
                    )
                }
                items(accounts, key = { it.id }) { account ->
                    SheetRow(
                        text = account.name,
                        selected = account.id == selectedId,
                        onClick = { onSelect(account.id); close() },
                        divider = account != accounts.last(),
                        leading = { AccountBadge(account, size = 40.dp) },
                    )
                }
            }
        }
    }
}

/** Days 1 to 31 in rows of seven; the chosen one is filled in orange. */
@Composable
private fun DaySheet(title: String, selected: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    val colors = FenvorTheme.colors
    PickerSheet(title, onDismiss) { close ->
        Column(
            Modifier.padding(top = 8.dp, bottom = 24.dp).selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            (1..31).chunked(7).forEach { week ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    week.forEach { day ->
                        val isSelected = day == selected
                        Box(
                            Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(if (isSelected) colors.accent else colors.surface2)
                                .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(day); close() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                day.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSelected) Color.White else colors.text,
                            )
                        }
                    }
                    // Keeps the last, shorter row's cells the same width as the others.
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
