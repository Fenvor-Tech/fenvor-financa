package fenvor.financa.feature.settings

import fenvor.financa.R
import fenvor.financa.core.designsystem.component.FenvorCard
import fenvor.financa.core.designsystem.component.Badge
import fenvor.financa.core.designsystem.component.BadgeTone
import fenvor.financa.core.designsystem.component.IconTile
import fenvor.financa.core.designsystem.component.ScreenMargin
import fenvor.financa.core.designsystem.component.SectionTitle
import fenvor.financa.core.designsystem.component.TopBar
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.update.UpdateState
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(
    versionName: String,
    update: UpdateState,
    onUpdate: () -> Unit,
    onBack: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenStorage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        TopBar("Configurações", navigationIcon = R.drawable.ic_arrow_back, navigationLabel = "Voltar", onNavigationClick = onBack)
        LazyColumn(Modifier.navigationBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item { SectionTitle("Organização") }
            item {
                Group {
                    SettingsRow(R.drawable.ic_category, "Categorias", "Crie e edite suas categorias", onClick = onOpenCategories)
                }
            }
            item { SectionTitle("Automação e segurança") }
            item {
                Group {
                    SettingsRow(
                        R.drawable.ic_notifications,
                        "Leitura de notificações",
                        "Registrar compras a partir dos avisos do banco",
                        onClick = onOpenNotifications,
                    )
                    Divider()
                    SettingsRow(R.drawable.ic_lock, "Bloqueio do app", "Biometria ou PIN ao abrir", soon = true)
                }
            }
            item { SectionTitle("Dados") }
            item {
                Group {
                    SettingsRow(
                        R.drawable.ic_info,
                        "Armazenamento local",
                        "Seus dados ficam só neste aparelho. Veja e exclua seus dados financeiros",
                        onClick = onOpenStorage,
                    )
                }
            }
            item { SectionTitle("Sobre") }
            item {
                Group {
                    SettingsRow(R.drawable.ic_download, "Atualizações", update.label(), onClick = onUpdate)
                    Divider()
                    SettingsRow(
                        R.drawable.ic_info,
                        "Fenvor Finança $versionName",
                        "Ícones Material Symbols (Apache 2.0)",
                    )
                }
            }
        }
    }
}

/** What the update row says, which is also what a tap on it does next. */
private fun UpdateState.label(): String = when (this) {
    UpdateState.Idle -> "Toque para procurar uma versão nova"
    UpdateState.Checking -> "Procurando…"
    UpdateState.UpToDate -> "Você já tem a versão mais recente"
    is UpdateState.Available -> "Versão ${release.versionName} disponível. Toque para baixar"
    is UpdateState.Downloading -> "Baixando a versão ${release.versionName}… ${percent?.let { "$it%" }.orEmpty()}"
    is UpdateState.Ready -> "Toque para instalar a versão ${release.versionName}"
    UpdateState.Failed -> "Não deu certo. Confira a internet e toque para tentar de novo"
}

@Composable
private fun SettingsRow(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String,
    soon: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = FenvorTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, tint = colors.accent2, background = colors.accentSoft, size = 36.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.faint)
        }
        if (soon) {
            Spacer(Modifier.width(10.dp))
            Badge("Em breve", BadgeTone.Neutral)
        } else if (onClick != null) {
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = colors.faint2)
        }
    }
}
