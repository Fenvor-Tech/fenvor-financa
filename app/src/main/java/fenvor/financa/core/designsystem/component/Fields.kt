package fenvor.financa.core.designsystem.component

import fenvor.financa.R
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.designsystem.theme.TileShape
import fenvor.financa.core.format.Money
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * Label above the control, optional hint below (web: `Field`). With [info], an (i) after the label
 * shows or hides that explanation under it.
 */
@Composable
fun Field(
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    hintIsError: Boolean = false,
    info: String? = null,
    content: @Composable () -> Unit,
) {
    val colors = FenvorTheme.colors
    var showInfo by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxWidth().padding(top = 14.dp)) {
        Row(Modifier.padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.dim)
            if (info != null) InfoButton(showInfo) { showInfo = !showInfo }
        }
        if (info != null && showInfo) {
            Text(info, style = MaterialTheme.typography.bodySmall, color = colors.faint, modifier = Modifier.padding(bottom = 8.dp))
        }
        content()
        if (hint != null) {
            Text(
                hint,
                style = MaterialTheme.typography.bodySmall,
                color = if (hintIsError) colors.danger else colors.faint,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

/** The (i) after a label that shows or hides its explanation. */
@Composable
private fun InfoButton(showing: Boolean, onToggle: () -> Unit) {
    val colors = FenvorTheme.colors
    Icon(
        painterResource(R.drawable.ic_info),
        contentDescription = if (showing) "Ocultar explicação" else "O que é isso?",
        tint = if (showing) colors.accent2 else colors.faint,
        modifier = Modifier
            .padding(start = 4.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onToggle)
            .padding(4.dp)
            .size(18.dp),
    )
}

@Composable
private fun fieldColors() = FenvorTheme.colors.let { c ->
    OutlinedTextFieldDefaults.colors(
        unfocusedBorderColor = c.border,
        focusedBorderColor = c.accent,
        errorBorderColor = c.danger,
        unfocusedContainerColor = c.surface2,
        focusedContainerColor = c.surface,
        errorContainerColor = c.surface,
        cursorColor = c.accent2,
        focusedTextColor = c.text,
        unfocusedTextColor = c.text,
    )
}

/** Text input with the label above it (web: `Field` + `Input`). */
@Composable
fun TextInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    hint: String? = null,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    Field(label, modifier, hint = hint, hintIsError = isError) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder?.let { { Text(it, color = FenvorTheme.colors.faint) } },
            isError = isError,
            singleLine = true,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            textStyle = MaterialTheme.typography.bodyLarge,
            shape = MaterialTheme.shapes.small,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Amount input showing "R$ 1.234,56": typing pushes digits in from the right, so the
 * cursor always stays at the end. [cents] is the amount without sign; with [onNegativeChange] a
 * minus button at the end makes it negative ([negative]), shown in red with a "−".
 */
@Composable
fun CurrencyInput(
    cents: Long,
    onCentsChange: (Long) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    negative: Boolean = false,
    onNegativeChange: ((Boolean) -> Unit)? = null,
) {
    val colors = FenvorTheme.colors
    // The sign is drawn here, so it shows while the amount is still zero.
    val text = (if (negative) "−" else "") + Money.format(cents)
    Field(label, modifier, hint = hint) {
        OutlinedTextField(
            value = TextFieldValue(text, selection = TextRange(text.length)),
            onValueChange = { onCentsChange(Money.centsFromDigits(it.text)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            trailingIcon = onNegativeChange?.let { change ->
                {
                    IconButton(onClick = { change(!negative) }) {
                        Icon(
                            painterResource(R.drawable.ic_remove_circle),
                            contentDescription = if (negative) "Tornar positivo" else "Tornar negativo",
                            tint = if (negative) colors.danger else colors.dim,
                        )
                    }
                }
            },
            textStyle = MaterialTheme.typography.titleMedium.copy(color = if (negative) colors.danger else colors.text),
            shape = MaterialTheme.shapes.small,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Text input with a magnifier, for filtering a list. */
@Composable
fun SearchInput(value: String, onValueChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = FenvorTheme.colors.faint) },
        trailingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = FenvorTheme.colors.dim) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge,
        shape = MaterialTheme.shapes.small,
        colors = fieldColors(),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Looks like a text input but opens a picker: [text] is the current choice. */
@Composable
fun SelectBox(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, onClickLabel: String? = null) {
    val colors = FenvorTheme.colors
    val shape = MaterialTheme.shapes.small
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(colors.surface2)
            .border(1.dp, colors.border, shape)
            .clickable(role = Role.Button, onClickLabel = onClickLabel, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = colors.text)
    }
}

/**
 * A choice made in a picker: [leading] (the chosen item's badge) and its name, or a round + and
 * [placeholder] while nothing is chosen.
 */
@Composable
fun PickerRow(
    text: String?,
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: @Composable () -> Unit = {},
) {
    val colors = FenvorTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (text == null) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(colors.surface2), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = null, tint = colors.dim, modifier = Modifier.size(22.dp))
            }
        } else {
            leading()
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text ?: placeholder,
            style = MaterialTheme.typography.bodyLarge,
            color = if (text == null) colors.faint else colors.text,
            modifier = Modifier.weight(1f),
        )
        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = colors.faint, modifier = Modifier.size(20.dp))
    }
}

/** Grey track with the selected option raised in white and outlined in accent (web: `Segmented`). */
@Composable
fun <T> Segmented(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    selectedColor: (T) -> Color? = { null },
) {
    val colors = FenvorTheme.colors
    val haptic = LocalHapticFeedback.current
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.bg, MaterialTheme.shapes.small)
            .border(1.dp, colors.border, MaterialTheme.shapes.small)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val textColor by animateColorAsState(
                if (isSelected) selectedColor(option) ?: colors.accent3 else colors.faint,
                label = "segmentText",
            )
            val shape = RoundedCornerShape(8.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .then(
                        if (isSelected) {
                            Modifier
                                .shadow(3.dp, shape, spotColor = colors.shadow.copy(alpha = 0.3f))
                                .background(colors.surface, shape)
                                .border(1.dp, (selectedColor(option) ?: colors.accent).copy(alpha = 0.5f), shape)
                        } else {
                            Modifier
                        },
                    )
                    .clip(shape)
                    .selectable(selected = isSelected, role = Role.Tab) {
                        if (!isSelected) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSelect(option)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(label(option), style = MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize), color = textColor, maxLines = 1)
            }
        }
    }
}

/** Single-choice pill (category, account, brand...). */
@Composable
fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    iconTint: Color? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors = FenvorTheme.colors
    val border by animateColorAsState(if (selected) colors.accent else colors.border, label = "chipBorder")
    val shape = MaterialTheme.shapes.small
    Row(
        modifier
            .height(38.dp)
            .clip(shape)
            .background(if (selected) colors.accentSoft else colors.surface)
            .border(1.dp, border, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(7.dp))
        } else if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, tint = iconTint ?: colors.dim, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) colors.accent3 else colors.slate, maxLines = 1)
    }
}

/** Title + description + accent switch inside a grey tile (web: `SwitchRow`). */
@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    info: String? = null,
) {
    val colors = FenvorTheme.colors
    var showInfo by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .clip(TileShape)
            .background(colors.surface2)
            .border(1.dp, colors.border, TileShape)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.labelMedium.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize), color = colors.text)
                if (info != null) InfoButton(showInfo) { showInfo = !showInfo }
            }
            if (description != null) {
                Text(description, style = MaterialTheme.typography.bodySmall, color = colors.faint)
            }
            if (info != null && showInfo) {
                Text(info, style = MaterialTheme.typography.bodySmall, color = colors.faint, modifier = Modifier.padding(top = 2.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = colors.accent2,
                checkedThumbColor = Color.White,
                checkedBorderColor = Color.Transparent,
                uncheckedTrackColor = colors.border2,
                uncheckedThumbColor = Color.White,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

/** "−  03  +" with small bordered buttons (web: `Stepper`). */
@Composable
fun Stepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    modifier: Modifier = Modifier,
    format: (Int) -> String = { it.toString().padStart(2, '0') },
    valueLabel: String = "",
) {
    val colors = FenvorTheme.colors
    val haptic = LocalHapticFeedback.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        StepButton("−", "Diminuir $valueLabel", enabled = value > range.first) {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onValueChange(value - 1)
        }
        Text(
            format(value),
            style = MaterialTheme.typography.titleMedium,
            color = colors.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(52.dp),
        )
        StepButton("+", "Aumentar $valueLabel", enabled = value < range.last) {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onValueChange(value + 1)
        }
    }
}

@Composable
private fun StepButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = FenvorTheme.colors
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .size(40.dp)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.border, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, style = MaterialTheme.typography.titleLarge, color = if (enabled) colors.slate else colors.faint2)
    }
}

/** Round color swatches that wrap; the selected one gets an accent ring. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSwatches(
    colors: List<Long>,
    selected: Long,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = FenvorTheme.colors
    FlowRow(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        colors.forEachIndexed { index, argb ->
            val isSelected = argb == selected
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(argb) }
                    .semantics { contentDescription = "Cor ${index + 1}" }
                    .padding(5.dp)
                    .border(2.dp, if (isSelected) tokens.accent else Color.Transparent, CircleShape)
                    .padding(4.dp)
                    .background(Color(argb), CircleShape),
            )
        }
    }
}

@Preview
@Composable
private fun FieldsPreview() = PreviewSurface {
    Segmented(listOf("Despesa", "Receita", "Transferência"), "Receita", {}, { it })
    TextInput("", {}, "Nome da conta", placeholder = "Ex.: Nubank")
    CurrencyInput(123456, {}, "Saldo atual")
    SwitchRow("Somar no saldo geral", true, {}, description = "Inclui esta conta no total.")
    Row { ChoiceChip("Mercado", true, {}); Spacer(Modifier.width(8.dp)); ChoiceChip("Lazer", false, {}) }
    Stepper(3, {}, 1..31)
}
