package fenvor.financa.feature.transactions

import fenvor.financa.core.designsystem.component.DeleteButton
import fenvor.financa.R
import fenvor.financa.core.designsystem.component.ChoiceChip
import fenvor.financa.core.designsystem.component.Field
import fenvor.financa.core.designsystem.component.FormScaffold
import fenvor.financa.core.designsystem.component.GenericAccountIcon
import fenvor.financa.core.designsystem.component.GenericCardIcon
import fenvor.financa.core.designsystem.component.InstitutionMark
import fenvor.financa.core.designsystem.component.SecondaryButton
import fenvor.financa.core.designsystem.component.Segmented
import fenvor.financa.core.designsystem.component.SwitchRow
import fenvor.financa.core.designsystem.component.TextInput
import fenvor.financa.core.designsystem.component.Tile
import fenvor.financa.core.designsystem.component.color
import fenvor.financa.core.designsystem.component.drawable
import fenvor.financa.core.designsystem.component.label
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.format.Dates
import fenvor.financa.core.format.Money
import fenvor.financa.core.model.CommitmentKind
import fenvor.financa.core.model.TransactionType
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun TransactionFormScreen(
    state: TransactionFormUiState,
    today: LocalDate,
    onAction: (TransactionFormAction) -> Unit,
    onAddAccount: () -> Unit,
    onAddCategory: (TransactionType) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    showTopBar: Boolean = true,
    onDelete: (() -> Unit)? = null,
) {
    val colors = FenvorTheme.colors
    val typeColors = TransactionType.entries.associateWith { it.color() }
    FormScaffold(
        title = if (state.editingId == null) "Novo lançamento" else "Editar lançamento",
        canSave = state.canSave,
        onSave = onSave,
        onClose = onClose,
        modifier = modifier,
        showTopBar = showTopBar,
    ) {
        Segmented(
            options = TransactionType.entries,
            selected = state.type,
            onSelect = { onAction(TransactionFormAction.SetType(it)) },
            label = { it.label() },
            selectedColor = { typeColors.getValue(it) },
        )
        AmountInput(
            label = when {
                state.amountIsTotal -> "VALOR TOTAL"
                state.repeats == Repeat.INSTALLMENTS -> "VALOR DA PARCELA"
                state.repeats == Repeat.MONTHLY -> "VALOR POR MÊS"
                else -> "VALOR"
            },
            cents = state.amountCents,
            color = typeColors.getValue(state.type),
            onCentsChange = { onAction(TransactionFormAction.SetAmount(it)) },
        )
        TextInput(
            value = state.description,
            onValueChange = { onAction(TransactionFormAction.SetDescription(it)) },
            label = "Descrição",
            placeholder = "Ex.: Mercado do mês",
        )

        val typeCategories = state.categories.filter { it.type == state.type }
        if (state.type != TransactionType.TRANSFER && typeCategories.isEmpty()) {
            Field("Categoria (opcional)") {
                Tile(Modifier.fillMaxWidth()) {
                    Text(
                        if (state.type == TransactionType.EXPENSE) "Nenhuma categoria de despesa" else "Nenhuma categoria de receita",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.text,
                    )
                    Text("Crie suas categorias para organizar os lançamentos.", style = MaterialTheme.typography.bodySmall, color = colors.faint)
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton("Criar categoria", { onAddCategory(state.type) }, icon = R.drawable.ic_add)
                }
            }
        } else if (state.type != TransactionType.TRANSFER) {
            Field("Categoria (opcional)") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    typeCategories.forEach { category ->
                        ChoiceChip(
                            label = category.name,
                            selected = category.id == state.categoryId,
                            // Tapping the selected one again leaves the transaction without a category.
                            onClick = { onAction(TransactionFormAction.SelectCategory(category.id.takeIf { it != state.categoryId })) },
                            icon = category.icon.drawable(),
                            iconTint = Color(category.color),
                        )
                    }
                }
            }
        }

        val sourceLabel = when (state.type) {
            TransactionType.EXPENSE -> "Pago com"
            TransactionType.INCOME -> "Recebido em"
            TransactionType.TRANSFER -> "De"
        }
        if (state.accounts.isEmpty() && (state.type != TransactionType.EXPENSE || state.cards.isEmpty())) {
            Field(sourceLabel) {
                Tile(Modifier.fillMaxWidth()) {
                    Text("Nenhuma conta cadastrada", style = MaterialTheme.typography.titleSmall, color = colors.text)
                    Text(
                        "Cadastre uma conta (ou um cartão, para despesas) para registrar lançamentos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.faint,
                    )
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton("Cadastrar conta", onAddAccount, icon = R.drawable.ic_add)
                }
            }
        } else {
            Field(sourceLabel) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Archived ones only while picked, so an old transaction still shows where it went.
                    state.accounts.filter { !it.archived || state.source == MoneySource.OfAccount(it.id) }.forEach { account ->
                        val source = MoneySource.OfAccount(account.id)
                        ChoiceChip(
                            label = account.name,
                            selected = state.source == source,
                            onClick = { onAction(TransactionFormAction.SelectSource(source)) },
                            leading = { InstitutionMark(account.institution, GenericAccountIcon, size = 20.dp) },
                        )
                    }
                    if (state.type == TransactionType.EXPENSE) {
                        state.cards.filter { !it.archived || state.source == MoneySource.OfCard(it.id) }.forEach { card ->
                            val source = MoneySource.OfCard(card.id)
                            ChoiceChip(
                                label = card.nickname,
                                selected = state.source == source,
                                onClick = { onAction(TransactionFormAction.SelectSource(source)) },
                                leading = { InstitutionMark(card.issuer, GenericCardIcon, size = 20.dp) },
                            )
                        }
                    }
                }
            }
        }

        if (state.type == TransactionType.TRANSFER && state.accounts.isNotEmpty()) {
            val toCard = state.destination is MoneySource.OfCard
            Field(
                "Para",
                hint = when {
                    toCard -> "Para um cartão, é o pagamento da fatura: sai do saldo da conta e libera o limite, sem contar como gasto."
                    state.accounts.size < 2 && state.cards.isEmpty() -> "Cadastre outra conta para transferir entre elas."
                    else -> null
                },
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.accounts.filter {
                        MoneySource.OfAccount(it.id) != state.source && (!it.archived || state.destination == MoneySource.OfAccount(it.id))
                    }.forEach { account ->
                        val destination = MoneySource.OfAccount(account.id)
                        ChoiceChip(
                            label = account.name,
                            selected = state.destination == destination,
                            onClick = { onAction(TransactionFormAction.SelectDestination(destination)) },
                            leading = { InstitutionMark(account.institution, GenericAccountIcon, size = 20.dp) },
                        )
                    }
                    state.cards.filter { !it.archived || state.destination == MoneySource.OfCard(it.id) }.forEach { card ->
                        val destination = MoneySource.OfCard(card.id)
                        ChoiceChip(
                            label = "Fatura ${card.nickname}",
                            selected = state.destination == destination,
                            onClick = { onAction(TransactionFormAction.SelectDestination(destination)) },
                            leading = { InstitutionMark(card.issuer, GenericCardIcon, size = 20.dp) },
                        )
                    }
                }
            }
        }

        Field(
            when (state.repeats) {
                Repeat.MONTHLY -> "Primeira vez"
                Repeat.INSTALLMENTS -> if (state.paidBefore > 0) "Vencimento da próxima parcela" else "Primeira parcela"
                Repeat.NONE -> "Data"
            },
            hint = if (state.repeats == Repeat.MONTHLY) "Repete todo dia ${state.date.dayOfMonth}." else null,
        ) {
            DateChips(state.date, today, onDateChange = { onAction(TransactionFormAction.SetDate(it)) })
        }

        SwitchRow(
            title = if (state.type == TransactionType.INCOME) "Já recebido" else "Já pago",
            description = "Desligue para lançamentos futuros ou pendentes.",
            checked = state.paid,
            onCheckedChange = { onAction(TransactionFormAction.SetPaid(it)) },
        )

        if (state.allowsRepeat) {
            RepeatFields(state, onAction)
        }

        if (onDelete != null) {
            DeleteButton(
                label = "Excluir lançamento",
                confirmTitle = "Excluir lançamento?",
                confirmText = "Ele sai do saldo e dos relatórios. Não dá para desfazer.",
                onDelete = onDelete,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp),
            )
        }
    }
}

/**
 * The amount, typed on the phone's number keyboard: digits push in from the right, so no comma is needed.
 * A pencil beside it and a hint below show it can be tapped; while typing, the pencil lights up and the hint hides.
 */
@Composable
private fun AmountInput(label: String, cents: Long, color: Color, onCentsChange: (Long) -> Unit) {
    val colors = FenvorTheme.colors
    val text = Money.format(cents)
    var editing by remember { mutableStateOf(false) }
    val pencil by animateColorAsState(if (editing) colors.accent2 else colors.faint, label = "amountPencil")
    // shortcut: text fields can't auto-size, so the size steps down by length; enough up to R$ 999.999.999,99.
    val size = when {
        text.length <= 10 -> 44.sp
        text.length <= 13 -> 36.sp
        else -> 28.sp
    }
    Column(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.faint)
        BasicTextField(
            value = TextFieldValue(text, selection = TextRange(text.length)),
            onValueChange = { onCentsChange(Money.centsFromDigits(it.text)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            textStyle = MaterialTheme.typography.displayMedium.copy(color = color, fontSize = size),
            cursorBrush = SolidColor(color),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .onFocusChanged { editing = it.isFocused }
                .semantics { contentDescription = label },
            decorationBox = { field ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f, fill = false)) { field() }
                    Spacer(Modifier.width(10.dp))
                    Icon(painterResource(R.drawable.ic_edit), contentDescription = null, tint = pencil, modifier = Modifier.size(18.dp))
                }
            },
        )
        if (!editing) {
            Text("Toque no valor para digitar", style = MaterialTheme.typography.bodySmall, color = colors.faint)
        }
    }
}

/**
 * The "Fixo ou parcelado" switch and, when on, how it repeats: every month (salary, a service) or in
 * installments (purchase, financing, consortium: how many, how many already paid or paid off early),
 * plus the text that tells its bank notification apart.
 */
@Composable
private fun RepeatFields(state: TransactionFormUiState, onAction: (TransactionFormAction) -> Unit) {
    val colors = FenvorTheme.colors
    SwitchRow(
        title = if (state.type == TransactionType.INCOME) "Receita fixa" else "Fixo ou parcelado",
        description = if (state.type == TransactionType.INCOME) {
            "Salário ou outro ganho que entra todo mês."
        } else {
            "Serviço pago todo mês, compra parcelada, financiamento ou consórcio."
        },
        checked = state.repeats != Repeat.NONE,
        onCheckedChange = { onAction(TransactionFormAction.SetRepeat(if (it) Repeat.MONTHLY else Repeat.NONE)) },
    )
    AnimatedVisibility(
        visible = state.repeats != Repeat.NONE,
        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
    ) {
        Column {
            if (state.type == TransactionType.EXPENSE) {
                Segmented(
                    options = listOf(Repeat.MONTHLY, Repeat.INSTALLMENTS),
                    selected = state.repeats,
                    onSelect = { onAction(TransactionFormAction.SetRepeat(it)) },
                    label = { if (it == Repeat.MONTHLY) "Todo mês" else "Parcelado" },
                    modifier = Modifier.padding(top = 14.dp),
                )
            }
            if (state.repeats == Repeat.INSTALLMENTS) {
                Field("Tag", hint = if (state.amountIsTotal) "Compra: digite o valor total, o app divide." else "Digite o valor de cada parcela.") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlanKinds.forEach { kind ->
                            ChoiceChip(kind.label(), selected = state.planKind == kind, onClick = { onAction(TransactionFormAction.SetPlanKind(kind)) })
                        }
                    }
                }
                val total = state.installmentCents * state.installments
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CountInput("Parcelas", state.installments, { onAction(TransactionFormAction.SetInstallments(it)) }, Modifier.weight(1f))
                    CountInput("Já pagas", state.paidBefore, { onAction(TransactionFormAction.SetPaidBefore(it)) }, Modifier.weight(1f))
                    CountInput("Adiantadas", state.anticipated, { onAction(TransactionFormAction.SetAnticipated(it)) }, Modifier.weight(1f))
                }
                val remaining = state.remainingInstallments
                Text(
                    when {
                        state.installments < 2 -> "Informe pelo menos 2 parcelas."
                        remaining < 1 -> "Já pagas e adiantadas somam todas as parcelas: não falta nenhuma."
                        state.amountCents == 0L -> "Faltam $remaining parcelas."
                        else -> "${state.installments}x de ${Money.format(state.installmentCents)} · total ${Money.format(total)}. " +
                            "Faltam $remaining, que aparecem nos próximos meses."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.installments < 2 || remaining < 1) colors.danger else colors.faint,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            TextInput(
                value = state.keyword,
                onValueChange = { onAction(TransactionFormAction.SetKeyword(it)) },
                label = "Palavra na notificação",
                placeholder = state.description.trim().ifEmpty { "Ex.: Netflix" },
                hint = "Um trecho que aparece na notificação do banco, como o nome da empresa ou do serviço. " +
                    "Quando ela chegar com um valor parecido, o app dá baixa neste item em vez de criar outro lançamento.",
            )
        }
    }
}

private val PlanKinds = listOf(CommitmentKind.PURCHASE, CommitmentKind.FINANCING, CommitmentKind.CONSORTIUM)

/** A count typed with the number keyboard; empty reads as 0. */
@Composable
private fun CountInput(label: String, value: Int, onValueChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    TextInput(
        value = if (value == 0) "" else value.toString(),
        onValueChange = { text -> onValueChange(text.filter(Char::isDigit).take(3).toIntOrNull() ?: 0) },
        label = label,
        placeholder = "0",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}

@Composable
private fun DateChips(date: LocalDate, today: LocalDate, onDateChange: (LocalDate) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val yesterday = today.minusDays(1)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChoiceChip("Hoje", selected = date == today, onClick = { onDateChange(today) })
        ChoiceChip("Ontem", selected = date == yesterday, onClick = { onDateChange(yesterday) })
        val other = date != today && date != yesterday
        ChoiceChip(
            label = if (other) Dates.short(date) else "Outra data",
            selected = other,
            onClick = { picking = true },
            icon = R.drawable.ic_calendar_today,
        )
    }
    if (picking) {
        // The Material date picker works in UTC midnight milliseconds.
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        onDateChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    picking = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Cancelar") } },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
