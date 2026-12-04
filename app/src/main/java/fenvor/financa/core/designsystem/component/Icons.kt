package fenvor.financa.core.designsystem.component

import fenvor.financa.R
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.model.Institution
import fenvor.financa.core.model.CategoryIcon
import fenvor.financa.core.model.CommitmentKind
import fenvor.financa.core.model.PaymentMethod
import fenvor.financa.core.model.TransactionType
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@DrawableRes
fun CategoryIcon.drawable(): Int = when (this) {
    CategoryIcon.FOOD -> R.drawable.ic_restaurant
    CategoryIcon.GROCERIES -> R.drawable.ic_shopping_cart
    CategoryIcon.TRANSPORT -> R.drawable.ic_directions_car
    CategoryIcon.HOME -> R.drawable.ic_house
    CategoryIcon.HEALTH -> R.drawable.ic_medical_services
    CategoryIcon.EDUCATION -> R.drawable.ic_school
    CategoryIcon.LEISURE -> R.drawable.ic_sports_esports
    CategoryIcon.CLOTHING -> R.drawable.ic_checkroom
    CategoryIcon.BILLS -> R.drawable.ic_bolt
    CategoryIcon.PETS -> R.drawable.ic_pets
    CategoryIcon.TRAVEL -> R.drawable.ic_flight
    CategoryIcon.SALARY -> R.drawable.ic_work
    CategoryIcon.FREELANCE -> R.drawable.ic_sell
    CategoryIcon.GIFT -> R.drawable.ic_redeem
    CategoryIcon.INVESTMENT -> R.drawable.ic_trending_up
    CategoryIcon.OTHER -> R.drawable.ic_more_horiz
}

/** Spoken name of each icon in the category icon picker. */
fun CategoryIcon.label(): String = when (this) {
    CategoryIcon.FOOD -> "Restaurante"
    CategoryIcon.GROCERIES -> "Carrinho de compras"
    CategoryIcon.TRANSPORT -> "Carro"
    CategoryIcon.HOME -> "Casa"
    CategoryIcon.HEALTH -> "Saúde"
    CategoryIcon.EDUCATION -> "Educação"
    CategoryIcon.LEISURE -> "Videogame"
    CategoryIcon.CLOTHING -> "Roupas"
    CategoryIcon.BILLS -> "Energia"
    CategoryIcon.PETS -> "Pets"
    CategoryIcon.TRAVEL -> "Avião"
    CategoryIcon.SALARY -> "Trabalho"
    CategoryIcon.FREELANCE -> "Etiqueta"
    CategoryIcon.GIFT -> "Presente"
    CategoryIcon.INVESTMENT -> "Gráfico em alta"
    CategoryIcon.OTHER -> "Outros"
}

fun Institution.label(): String = when (this) {
    Institution.GENERIC -> "Outra"
    Institution.NUBANK -> "Nubank"
    Institution.ITAU -> "Itaú"
    Institution.BRADESCO -> "Bradesco"
    Institution.BANCO_DO_BRASIL -> "Banco do Brasil"
    Institution.CAIXA -> "Caixa"
    Institution.SANTANDER -> "Santander"
    Institution.INTER -> "Inter"
    Institution.C6 -> "C6 Bank"
    Institution.VIACREDI -> "Viacredi"
}

/** The bank's name, or [genericLabel] ("Cartão", "Carteira") for the generic option. */
fun Institution.name(genericLabel: String): String = if (this == Institution.GENERIC) genericLabel else label()

fun TransactionType.label(): String = when (this) {
    TransactionType.EXPENSE -> "Despesa"
    TransactionType.INCOME -> "Receita"
    TransactionType.TRANSFER -> "Transferência"
}

fun PaymentMethod.label(): String = when (this) {
    PaymentMethod.PIX -> "Pix"
    PaymentMethod.TRANSFER -> "TED"
    PaymentMethod.DEBIT -> "Débito"
    PaymentMethod.CREDIT -> "Crédito"
    PaymentMethod.WITHDRAWAL -> "Saque"
    PaymentMethod.BOLETO -> "Boleto"
}

fun CommitmentKind.label(): String = when (this) {
    CommitmentKind.FIXED -> "Todo mês"
    CommitmentKind.PURCHASE -> "Compra"
    CommitmentKind.FINANCING -> "Financiamento"
    CommitmentKind.CONSORTIUM -> "Consórcio"
}

/** Color that tells income, expense and transfer apart (always paired with a sign or icon). */
@Composable
fun TransactionType.color(): Color = when (this) {
    TransactionType.EXPENSE -> FenvorTheme.colors.expense
    TransactionType.INCOME -> FenvorTheme.colors.income
    TransactionType.TRANSFER -> FenvorTheme.colors.transfer
}

/** Content on the app background, for previews. */
@Composable
internal fun PreviewSurface(content: @Composable () -> Unit) {
    FenvorTheme {
        Box(Modifier.background(FenvorTheme.colors.bg).padding(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
        }
    }
}
