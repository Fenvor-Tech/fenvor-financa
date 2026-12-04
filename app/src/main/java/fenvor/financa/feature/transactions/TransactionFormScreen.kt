package fenvor.financa.feature.transactions

import fenvor.financa.R
import fenvor.financa.core.designsystem.component.ChoiceChip
import fenvor.financa.core.designsystem.component.Field
import fenvor.financa.core.designsystem.component.FormScaffold
import fenvor.financa.core.designsystem.component.GenericAccountIcon
import fenvor.financa.core.designsystem.component.GenericCardIcon
import fenvor.financa.core.designsystem.component.InstitutionMark
import fenvor.financa.core.designsystem.component.ScreenMargin
import fenvor.financa.core.designsystem.component.SecondaryButton
import fenvor.financa.core.designsystem.component.Segmented
import fenvor.financa.core.designsystem.component.Stepper
import fenvor.financa.core.designsystem.component.SwitchRow
import fenvor.financa.core.designsystem.component.TextInput
import fenvor.financa.core.designsystem.component.Tile
import fenvor.financa.core.designsystem.component.color
import fenvor.financa.core.designsystem.component.drawable
import fenvor.financa.core.designsystem.component.label
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.format.Dates
import fenvor.financa.core.format.Money
import fenvor.financa.core.model.TransactionType
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalLayoutApi::class)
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
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val typeColors = TransactionType.entries.associateWith { it.color() }
    val focusManager = LocalFocusManager.current
    // The amount keypad stays hidden until the amount is tapped.
    var keypadOpen by rememberSaveable { mutableStateOf(false) }
    val imeVisible = WindowInsets.isImeVisible
    // Typing the description brings up the system keyboard, which takes the keypad's place.
    LaunchedEffect(imeVisible) { if (imeVisible) keypadOpen = false }
    BackHandler(enabled = keypadOpen) { keypadOpen = false }
    FormScaffold(
        title = if (state.editingId == null) "Novo lançamento" else "Editar lançamento",
        canSave = state.canSave,
        onSave = onSave,
        onClose = onClose,
        modifier = modifier,
        showTopBar = showTopBar,
        bottomContent = {
            AnimatedVisibility(
                visible = keypadOpen && !imeVisible,
                enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
            ) {
                Column(Modifier.padding(horizontal = ScreenMargin)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { keypadOpen = false }) {
                            Text("Concluir", style = MaterialTheme.typography.labelLarge, color = colors.accent3)
                        }
                    }
                    AmountKeypad(
                        onDigit = { onAction(TransactionFormAction.Digit(it)) },
                        onBackspace = { onAction(TransactionFormAction.Backspace) },
                    )
                }
            }
        },
    ) {
        Segmented(
            options = TransactionType.entries,
            selected = state.type,
            onSelect = { onAction(TransactionFormAction.SetType(it)) },
            label = { it.label() },
            selectedColor = { typeColors.getValue(it) },
        )
        AmountDisplay(
            cents = state.amountCents,
            color = typeColors.getValue(state.type),
            editing = keypadOpen,
            onClick = {
                focusManager.clearFocus() // closes the system keyboard if it is up
                keypadOpen = !keypadOpen
            },
        )
        TextInput(
            value = state.description,
            onValueChange = { onAction(TransactionFormAction.SetDescription(it)) },
            label = "Descrição",
            placeholder = "Ex.: Mercado do mês",
        )

        val typeCategories = state.categories.filter { it.type == state.type }
        if (state.type != TransactionType.TRANSFER && typeCategories.isEmpty()) {
            Field("Categoria") {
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
            Field("Categoria") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    typeCategories.forEach { category ->
                        ChoiceChip(
                            label = category.name,
                            selected = category.id == state.categoryId,
                            onClick = { onAction(TransactionFormAction.SelectCategory(category.id)) },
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
                    state.accounts.forEach { account ->
                        val source = MoneySource.OfAccount(account.id)
                        ChoiceChip(
                            label = account.name,
                            selected = state.source == source,
                            onClick = { onAction(TransactionFormAction.SelectSource(source)) },
                            leading = { InstitutionMark(account.institution, GenericAccountIcon, size = 20.dp) },
                        )
                    }
                    if (state.type == TransactionType.EXPENSE) {
                        state.cards.forEach { card ->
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
            Field("Para", hint = if (state.accounts.size < 2) "Cadastre outra conta para transferir entre elas." else null) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.accounts.filter { it.id != state.source?.id }.forEach { account ->
                        ChoiceChip(
                            label = account.name,
                            selected = account.id == state.destinationAccountId,
                            onClick = { onAction(TransactionFormAction.SelectDestination(account.id)) },
                            leading = { InstitutionMark(account.institution, GenericAccountIcon, size = 20.dp) },
                        )
                    }
                }
            }
        }

        Field("Data") {
            DateChips(state.date, today, onDateChange = { onAction(TransactionFormAction.SetDate(it)) })
        }

        SwitchRow(
            title = if (state.type == TransactionType.INCOME) "Já recebido" else "Já pago",
            description = "Desligue para lançamentos futuros ou pendentes.",
            checked = state.paid,
            onCheckedChange = { onAction(TransactionFormAction.SetPaid(it)) },
        )

        if (state.allowsInstallments) {
            Field(
                "Parcelas",
                hint = if (state.installments > 1 && state.amountCents > 0) {
                    "${state.installments}x de ${Money.format(state.amountCents / state.installments)}"
                } else {
                    null
                },
            ) {
                Stepper(
                    value = state.installments,
                    onValueChange = { onAction(TransactionFormAction.SetInstallments(it)) },
                    range = 1..MAX_INSTALLMENTS,
                    format = { "${it}x" },
                    valueLabel = "parcelas",
                )
            }
        }

        if (onDelete != null) {
            TextButton(onClick = { confirmDelete = true }, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp)) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Excluir lançamento", style = MaterialTheme.typography.labelLarge, color = colors.danger)
            }
        }
    }
    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir lançamento?") },
            text = { Text("Ele sai do saldo e dos relatórios. Não dá para desfazer.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Excluir", color = colors.danger) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar", color = colors.dim) } },
            containerColor = colors.bg2,
            titleContentColor = colors.text,
            textContentColor = colors.dim,
        )
    }
}

/**
 * The amount (shrinking to fit long values), as a tappable box that opens the keypad: outlined like a field, with a pencil and a
 * hint while the keypad is closed, and highlighted while it is open.
 */
@Composable
private fun AmountDisplay(cents: Long, color: Color, editing: Boolean, onClick: () -> Unit) {
    val colors = FenvorTheme.colors
    val text = Money.format(cents)
    val pencil by animateColorAsState(if (editing) colors.accent2 else colors.faint, label = "amountPencil")
    Column(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 4.dp)) {
        Text("VALOR", style = MaterialTheme.typography.labelSmall, color = colors.faint)
        // Just the amount, with a small pencil beside it as the hint that it can be tapped.
        Row(
            Modifier
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button, onClickLabel = if (editing) "Fechar teclado" else "Digitar valor", onClick = onClick)
                .padding(vertical = 4.dp)
                .semantics(mergeDescendants = true) { contentDescription = "Valor: $text" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = text,
                style = MaterialTheme.typography.displayMedium.copy(color = color),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = 44.sp),
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(10.dp))
            Icon(painterResource(R.drawable.ic_edit), contentDescription = null, tint = pencil, modifier = Modifier.size(18.dp))
        }
        if (!editing) {
            Text("Toque no valor para digitar", style = MaterialTheme.typography.bodySmall, color = colors.faint)
        }
    }
}

private val KEYPAD_ROWS = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9"),
    listOf("00", "0", "⌫"),
)

@Composable
private fun AmountKeypad(
    onDigit: (Int) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FenvorTheme.colors
    val haptic = LocalHapticFeedback.current
    val shape = MaterialTheme.shapes.small
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        KEYPAD_ROWS.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { key ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(shape)
                            .background(colors.surface)
                            .border(1.dp, colors.border, shape)
                            .clickable(role = Role.Button) {
                                haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                                when (key) {
                                    "⌫" -> onBackspace()
                                    "00" -> repeat(2) { onDigit(0) }
                                    else -> onDigit(key.toInt())
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (key == "⌫") {
                            Icon(painterResource(R.drawable.ic_backspace), contentDescription = "Apagar", tint = colors.slate)
                        } else {
                            Text(key, style = MaterialTheme.typography.titleLarge, color = colors.text, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
