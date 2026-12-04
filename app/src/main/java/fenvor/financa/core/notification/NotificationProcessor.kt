package fenvor.financa.core.notification

import fenvor.financa.core.data.FinanceRepository
import fenvor.financa.core.data.NotificationRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId

/** A notification another app posted, reduced to what matters here. */
data class IncomingNotification(
    val packageName: String,
    val channelId: String,
    val title: String,
    val text: String,
    val postedAtMillis: Long,
    /** Android's id of this notification: the same when the app re-posts or updates it, new for a new one. */
    val key: String = "",
) {
    /**
     * What makes it the same notification: a re-post has the same key and text; two equal purchases
     * are two notifications with different keys.
     * shortcut: a bank that reuses one notification id for everything still loses an identical purchase
     * within the window; add the amount's time if a bank does that.
     */
    val dedupKey: String get() = "$packageName|$key|$title|$text"
}

/** Notifications recorded in the last [windowMs], so a re-posted one isn't recorded twice. */
internal class RecentNotifications(private val windowMs: Long) {
    private val seen = LinkedHashMap<String, Long>()

    /** Whether [key] was recorded within the window before [at]; forgets the older ones. */
    fun contains(key: String, at: Long): Boolean {
        seen.entries.removeAll { at - it.value > windowMs }
        return key in seen
    }

    fun add(key: String, at: Long) {
        seen[key] = at
    }
}

/**
 * Turns notifications of the monitored apps into transactions, on its own: the app must be
 * monitored, the notification's category turned on, and its text must pass the rules. One that is
 * a registered fixed item or installment is booked as that item's occurrence. A Pix or TED out of one
 * account and the same amount into another one soon after become one transfer between them.
 */
class NotificationProcessor(
    private val finance: FinanceRepository,
    private val settings: NotificationRepository,
) {
    private val lock = Mutex()

    private val recent = RecentNotifications(DUPLICATE_WINDOW_MS)

    /**
     * Pix and TED transactions recorded lately (id → when), waiting for the other half of a move between
     * the user's accounts.
     * shortcut: kept in memory, so a half recorded before the app's process restarted never pairs.
     */
    private val moves = LinkedHashMap<Long, Long>()

    suspend fun handle(n: IncomingNotification) = lock.withLock {
        val app = settings.app(n.packageName) ?: return@withLock
        val example = listOf(n.title, n.text).filter { it.isNotBlank() }.joinToString(" — ").take(MAX_EXAMPLE)
        val channel = settings.seeChannel(n.packageName, n.channelId, example)
        if (!channel.enabled) return@withLock

        val parsed = NotificationParser.parse(n.title, n.text, settings.rules.first()) ?: return@withLock
        if (recent.contains(n.dedupKey, n.postedAtMillis)) return@withLock

        val date = Instant.ofEpochMilli(n.postedAtMillis).atZone(ZoneId.systemDefault()).toLocalDate()
        val data = finance.data.first()
        // A registered salary, bill or installment first; otherwise a new transaction.
        val transaction = data.bookCommitment(parsed, "${n.title}\n${n.text}", date)
            ?: parsed.toTransaction(
                date,
                // An archived account or card is no longer where this app's money goes.
                data.account(app.accountId)?.takeIf { !it.archived }?.id,
                data.card(app.cardId)?.takeIf { !it.archived }?.id,
                data.activeCards,
                fallbackDescription = app.label,
            )?.let { data.linkFixed(it, itemDescription = true) }
            ?: return@withLock
        moves.entries.removeAll { n.postedAtMillis - it.value > MOVE_WINDOW_MS }
        // Looked up again: the user may have edited or deleted the first half meanwhile.
        val transfer = moves.keys.firstNotNullOfOrNull { id -> data.transactions.firstOrNull { it.id == id }?.let { ownTransfer(it, transaction) } }
        if (transfer != null) {
            finance.saveTransaction(transfer)
            moves.remove(transfer.id)
        } else {
            val id = finance.saveTransaction(transaction)
            if (isMoveHalf(transaction)) moves[id] = n.postedAtMillis
        }
        recent.add(n.dedupKey, n.postedAtMillis)
    }

    private companion object {
        const val MAX_EXAMPLE = 140
        const val DUPLICATE_WINDOW_MS = 10 * 60 * 1000L
        const val MOVE_WINDOW_MS = 10 * 60 * 1000L
    }
}
