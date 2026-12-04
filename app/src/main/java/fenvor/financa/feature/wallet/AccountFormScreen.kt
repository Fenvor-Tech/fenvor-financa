package fenvor.financa.feature.wallet

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import fenvor.financa.core.designsystem.component.DeleteButton
import fenvor.financa.core.designsystem.component.CurrencyInput
import fenvor.financa.core.designsystem.component.Field
import fenvor.financa.core.designsystem.component.FormScaffold
import fenvor.financa.core.designsystem.component.GenericAccountIcon
import fenvor.financa.core.designsystem.component.InstitutionMark
import fenvor.financa.core.designsystem.component.PickerRow
import fenvor.financa.core.designsystem.component.SwitchRow
import fenvor.financa.core.designsystem.component.TextInput
import fenvor.financa.core.designsystem.component.name
import fenvor.financa.core.model.Account
import fenvor.financa.core.model.FinanceData
import fenvor.financa.core.model.Institution
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** What the generic option is called for accounts. */
private const val GENERIC_ACCOUNT = "Carteira"

@Immutable
data class AccountFormUiState(
    val editingId: Long? = null,
    val name: String = "",
    val institution: Institution? = null,
    /** Without sign; [negative] says whether the account is overdrawn. */
    val balanceCents: Long = 0,
    val negative: Boolean = false,
    val hideBalance: Boolean = false,
    val archived: Boolean = false,
) {
    val canSave: Boolean get() = name.isNotBlank()
    val initialBalanceCents: Long get() = if (negative) -balanceCents else balanceCents

    /** The account to save: a new one (id 0) unless editing. */
    fun toAccount() = Account(
        id = editingId ?: 0,
        name = name.trim(),
        institution = institution ?: Institution.GENERIC,
        initialBalanceCents = initialBalanceCents,
        hideBalance = hideBalance,
        archived = archived,
    )

    companion object {
        /** Empty form, or the form filled with account [id] when it exists. */
        fun from(data: FinanceData, id: Long?): AccountFormUiState {
            val a = data.account(id) ?: return AccountFormUiState()
            return AccountFormUiState(
                editingId = a.id,
                name = a.name,
                institution = a.institution,
                balanceCents = kotlin.math.abs(a.initialBalanceCents),
                negative = a.initialBalanceCents < 0,
                hideBalance = a.hideBalance,
                archived = a.archived,
            )
        }
    }
}

sealed interface AccountFormAction {
    data class SetName(val text: String) : AccountFormAction
    data class SetInstitution(val institution: Institution) : AccountFormAction
    data class SetBalance(val cents: Long) : AccountFormAction
    data class SetNegative(val negative: Boolean) : AccountFormAction
    data class SetHideBalance(val hide: Boolean) : AccountFormAction
    data class SetArchived(val archived: Boolean) : AccountFormAction
}

private const val MAX_NAME = 40

fun AccountFormUiState.reduce(action: AccountFormAction): AccountFormUiState = when (action) {
    is AccountFormAction.SetName -> copy(name = action.text.take(MAX_NAME))
    is AccountFormAction.SetInstitution -> copy(institution = action.institution)
    is AccountFormAction.SetBalance -> copy(balanceCents = action.cents)
    is AccountFormAction.SetNegative -> copy(negative = action.negative)
    is AccountFormAction.SetHideBalance -> copy(hideBalance = action.hide)
    is AccountFormAction.SetArchived -> copy(archived = action.archived)
}

@Composable
fun AccountFormScreen(
    state: AccountFormUiState,
    onAction: (AccountFormAction) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    showTopBar: Boolean = true,
    /** Editing only: deletes the account and its [linkedTransactions] transactions. */
    onDelete: (() -> Unit)? = null,
    linkedTransactions: Int = 0,
) {
    var pickingIcon by rememberSaveable { mutableStateOf(false) }
    val creating = state.editingId == null
    FormScaffold(
        title = if (creating) "Nova conta" else "Editar conta",
        canSave = state.canSave,
        onSave = onSave,
        onClose = onClose,
        modifier = modifier,
        showTopBar = showTopBar,
        saveLabel = if (creating) "Criar conta" else "Salvar",
    ) {
        TextInput(state.name, { onAction(AccountFormAction.SetName(it)) }, label = "Nome da conta", placeholder = "Digite o nome da conta")
        Field("Escolha um ícone") {
            PickerRow(
                text = state.institution?.name(GENERIC_ACCOUNT),
                placeholder = "Selecione um ícone",
                onClick = { pickingIcon = true },
                leading = { state.institution?.let { InstitutionMark(it, GenericAccountIcon, size = 44.dp) } },
            )
        }
        CurrencyInput(
            cents = state.balanceCents,
            onCentsChange = { onAction(AccountFormAction.SetBalance(it)) },
            label = "Saldo da conta",
            negative = state.negative,
            onNegativeChange = { onAction(AccountFormAction.SetNegative(it)) },
        )
        SwitchRow(
            title = "Esconder saldo da conta",
            checked = state.hideBalance,
            onCheckedChange = { onAction(AccountFormAction.SetHideBalance(it)) },
            info = "O saldo desta conta aparece como •••• e não entra no Saldo geral. Bom para reservas.",
        )
        if (!creating) {
            SwitchRow(
                title = "Arquivar conta",
                description = "Some do Saldo geral, da Home e das escolhas. Os lançamentos continuam no histórico.",
                checked = state.archived,
                onCheckedChange = { onAction(AccountFormAction.SetArchived(it)) },
            )
        }
        if (onDelete != null) {
            DeleteButton(
                label = "Excluir conta",
                confirmTitle = "Excluir ${state.name.trim()}?",
                confirmText = "$linkedTransactions lançamentos (incluindo transferências de e para ela) serão apagados junto, " +
                    "e os fixos e parcelas dela também, o que muda o saldo das outras contas. Para só esconder, use \"Arquivar\". Não dá para desfazer.",
                onDelete = onDelete,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp),
            )
        }
    }
    if (pickingIcon) {
        InstitutionSheet(
            selected = state.institution,
            genericLabel = GENERIC_ACCOUNT,
            genericIcon = GenericAccountIcon,
            onSelect = { onAction(AccountFormAction.SetInstitution(it)) },
            onDismiss = { pickingIcon = false },
        )
    }
}
