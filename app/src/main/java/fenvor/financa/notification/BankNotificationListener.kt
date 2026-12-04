package fenvor.financa.notification

import fenvor.financa.FenvorApp
import fenvor.financa.core.notification.IncomingNotification
import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.launch

/**
 * Receives every notification once the user grants notification access, and hands those of other
 * apps to [FenvorApp.notificationProcessor], which keeps only the monitored apps. Nothing leaves the phone.
 */
class BankNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName || sbn.isOngoing) return
        val notification = sbn.notification
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val extras = notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return
        val incoming = IncomingNotification(
            packageName = sbn.packageName,
            channelId = notification.channelId ?: DEFAULT_CHANNEL,
            title = title,
            text = text,
            postedAtMillis = sbn.postTime,
            key = sbn.key,
        )
        val app = application as FenvorApp
        app.scope.launch { app.notificationProcessor.handle(incoming) }
    }

    companion object {
        /** Channel name for apps that post without one (old apps). */
        const val DEFAULT_CHANNEL = "miscellaneous"

        fun component(context: Context) = ComponentName(context, BankNotificationListener::class.java)

        /** Whether the user has granted this app notification access. */
        fun isEnabled(context: Context): Boolean =
            context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
    }
}
