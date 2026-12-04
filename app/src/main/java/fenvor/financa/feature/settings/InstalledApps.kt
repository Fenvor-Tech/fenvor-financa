package fenvor.financa.feature.settings

import fenvor.financa.core.designsystem.component.PickerSheet
import fenvor.financa.core.designsystem.component.SearchInput
import fenvor.financa.core.designsystem.component.SheetEmpty
import fenvor.financa.core.designsystem.component.SheetRow
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.notification.searchKey
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** An app on the phone that has an icon in the launcher. */
data class InstalledApp(val packageName: String, val label: String)

/** The launcher apps, by name, without this one. Visible thanks to the manifest's `<queries>`. */
private suspend fun Context.launcherApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    packageManager.queryIntentActivities(intent, 0)
        .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(packageManager).toString()) }
        .filter { it.packageName != packageName }
        .distinctBy { it.packageName }
        .sortedBy { it.label.searchKey() }
}

/** The app's launcher icon, or a blank tile while it loads (or if the app was uninstalled). */
@Composable
fun AppIcon(packageName: String, size: Dp = 40.dp) {
    val context = LocalContext.current
    val sizePx = with(androidx.compose.ui.platform.LocalDensity.current) { size.roundToPx() }
    val icon by produceState<ImageBitmap?>(null, packageName) {
        value = withContext(Dispatchers.IO) {
            runCatching { context.packageManager.getApplicationIcon(packageName).toBitmap(sizePx, sizePx).asImageBitmap() }.getOrNull()
        }
    }
    val bitmap = icon
    if (bitmap != null) {
        Image(bitmap, contentDescription = null, modifier = Modifier.size(size))
    } else {
        Box(Modifier.size(size).background(FenvorTheme.colors.border, RoundedCornerShape(size / 4)))
    }
}

/** Sheet to pick one installed app, with a search field; [exclude] are hidden (already chosen). */
@Composable
fun InstalledAppSheet(exclude: Set<String>, onPick: (InstalledApp) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val apps by produceState<List<InstalledApp>?>(null) { value = context.launcherApps() }
    var query by rememberSaveable { mutableStateOf("") }
    PickerSheet("Escolher aplicativo", onDismiss) { close ->
        SearchInput(query, { query = it }, placeholder = "Buscar aplicativo")
        Spacer(Modifier.height(8.dp))
        val list = apps
        val shown = list.orEmpty().filter { it.packageName !in exclude && it.label.searchKey().contains(query.searchKey().trim()) }
        when {
            list == null -> SheetEmpty("Carregando aplicativos…")
            shown.isEmpty() -> SheetEmpty("Nenhum aplicativo encontrado.")
            else -> LazyColumn(Modifier.fillMaxWidth()) {
                items(shown, key = { it.packageName }) { app ->
                    SheetRow(
                        text = app.label,
                        selected = false,
                        onClick = {
                            onPick(app)
                            close()
                        },
                        divider = app != shown.last(),
                        leading = { AppIcon(app.packageName) },
                    )
                }
            }
        }
    }
}
