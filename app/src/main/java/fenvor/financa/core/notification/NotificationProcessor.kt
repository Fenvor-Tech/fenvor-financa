package fenvor.financa.core.notification

import fenvor.financa.core.data.FinanceRepository
import fenvor.financa.core.data.NotificationRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** A notification another app posted, reduced to what matters here. */
data class IncomingNotification(
    val packageName: String,
    val channelId: String,
    val title: String,
    val text: String,
    val postedAtMillis: Long,
)

/**
 * Turns notifications of the monitored apps into transactions, on its own: the app must be
 * monitored, the notification's category turned on, and its text must pass the rules.
 */
class NotificationProcessor(
    private val finance: FinanceRepository,
    private val settings: NotificationRepository,
) {
    private val lock = Mutex()

    /** Text of recently recorded notifications → when, so a re-posted notification isn't recorded twice. */
    private val recent = LinkedHashMap<String, Long>()

    suspend fun handle(n: IncomingNotification) = lock.withLock {
        val app = settings.app(n.packageName) ?: return@withLock
        val example = listOf(n.title, n.text).filter { it.isNotBlank() }.joinToString(" — ").take(MAX_EXAMPLE)
        val channel = settings.seeChannel(n.packageName, n.channelId, example)
        if (!channel.enabled) return@withLock

        val parsed = NotificationParser.parse(n.title, n.text, settings.rules.first()) ?: return@withLock
        val key = "${n.packageName}|${n.title}|${n.text}"
        recent.entries.removeAll { n.postedAtMillis - it.value > DUPLICATE_WINDOW_MS }
        if (key in recent) return@withLock

        val date = Instant.ofEpochMilli(n.postedAtMillis).atZone(ZoneId.systemDefault()).toLocalDate() ?: LocalDate.now()
        val cards = finance.data.first().cards
        val transaction = parsed.toTransaction(date, app.accountId, app.cardId, cards, fallbackDescription = app.label)
            ?: return@withLock
        finance.saveTransactions(listOf(transaction))
        recent[key] = n.postedAtMillis
    }

    private companion object {
        const val MAX_EXAMPLE = 140
        const val DUPLICATE_WINDOW_MS = 10 * 60 * 1000L
    }
}
