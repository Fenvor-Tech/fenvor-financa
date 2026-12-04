package fenvor.financa

import fenvor.financa.core.data.FenvorDatabase
import fenvor.financa.core.data.FinanceRepository
import fenvor.financa.core.data.NotificationRepository
import fenvor.financa.core.notification.NotificationProcessor
import fenvor.financa.core.update.AppUpdater
import android.app.Application
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Holds the single database and what uses it, for the whole process; opened on first use. */
class FenvorApp : Application() {
    /** Work that must finish even when no screen is open (notifications arrive in the background). */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database by lazy { FenvorDatabase.open(this) }
    val repository by lazy { FinanceRepository(database.walletDao(), database.ledgerDao()) }
    val notifications by lazy {
        NotificationRepository(database.notificationDao(), getSharedPreferences("notifications", Context.MODE_PRIVATE))
    }
    val notificationProcessor by lazy { NotificationProcessor(repository, notifications) }
    val updater by lazy { AppUpdater(this, scope) }

    override fun onCreate() {
        super.onCreate()
        scope.launch { notifications.ensureDefaultRules() }
    }
}
