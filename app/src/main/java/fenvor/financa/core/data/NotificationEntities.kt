package fenvor.financa.core.data

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * An app whose notifications become transactions, and where they are recorded: purchases that
 * name a card's last digits go to that card; otherwise credit purchases go to [cardId] and the rest
 * to [accountId].
 */
@Entity(
    tableName = "notification_apps",
    foreignKeys = [
        ForeignKey(entity = AccountEntity::class, parentColumns = ["id"], childColumns = ["accountId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = CardEntity::class, parentColumns = ["id"], childColumns = ["cardId"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("accountId"), Index("cardId")],
)
data class NotificationAppEntity(
    @PrimaryKey val packageName: String,
    val label: String,
    val accountId: Long?,
    val cardId: Long?,
)

/**
 * A notification category (Android channel) seen from a monitored app, e.g. purchases or offers.
 * Turning one off makes the app ignore everything that arrives on it. [example] is the last
 * notification seen there, so the user can tell the categories apart.
 */
@Entity(
    tableName = "notification_channels",
    primaryKeys = ["packageName", "channelId"],
    foreignKeys = [
        ForeignKey(entity = NotificationAppEntity::class, parentColumns = ["packageName"], childColumns = ["packageName"], onDelete = ForeignKey.CASCADE),
    ],
)
data class NotificationChannelEntity(
    val packageName: String,
    val channelId: String,
    val enabled: Boolean,
    val example: String,
)

enum class NotificationRuleKind {
    /** At least one must appear for a notification to count as a transaction. */
    TRANSACTION,

    /** Any of them makes the notification be ignored (a reminder, an offer, a refused purchase). */
    IGNORE,

    /** Any of them makes the transaction an income instead of an expense. */
    INCOME,
}

@Entity(tableName = "notification_rules")
data class NotificationRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: NotificationRuleKind,
    val text: String,
)
