package fenvor.financa.core.designsystem.component

import fenvor.financa.R
import fenvor.financa.core.model.Institution
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Plain icons for [Institution.GENERIC]: a card, or a wallet for accounts. */
@DrawableRes val GenericCardIcon = R.drawable.ic_credit_card
@DrawableRes val GenericAccountIcon = R.drawable.ic_account_balance_wallet

/**
 * Round badge for an account's or card's bank: its logo (res/drawable-nodpi/issuer_*.png, made from
 * public-domain logos on Wikimedia Commons and Viacredi's own site), or [genericIcon] on a light disc.
 */
@Composable
fun InstitutionMark(
    institution: Institution,
    @DrawableRes genericIcon: Int,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    val logo = institution.logo()
    if (logo != null) {
        Image(painterResource(logo), contentDescription = null, modifier = modifier.size(size).clip(CircleShape))
    } else {
        Box(modifier.size(size).clip(CircleShape).background(Color(0xFFF1F1EE)), contentAlignment = Alignment.Center) {
            Icon(painterResource(genericIcon), contentDescription = null, tint = Color(0xFF1C1C1C), modifier = Modifier.size(size * 0.5f))
        }
    }
}

@DrawableRes
private fun Institution.logo(): Int? = when (this) {
    Institution.GENERIC -> null
    Institution.NUBANK -> R.drawable.issuer_nubank
    Institution.ITAU -> R.drawable.issuer_itau
    Institution.BRADESCO -> R.drawable.issuer_bradesco
    Institution.BANCO_DO_BRASIL -> R.drawable.issuer_banco_do_brasil
    Institution.CAIXA -> R.drawable.issuer_caixa
    Institution.SANTANDER -> R.drawable.issuer_santander
    Institution.INTER -> R.drawable.issuer_inter
    Institution.C6 -> R.drawable.issuer_c6
    Institution.VIACREDI -> R.drawable.issuer_viacredi
}
