package fenvor.financa.core.data

import fenvor.financa.core.notification.NotificationRules
import android.content.SharedPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** The notification-reading settings: which apps, their categories (channels) and the text rules. */
class NotificationRepository(private val dao: NotificationDao, private val prefs: SharedPreferences) {
    val apps: Flow<List<NotificationAppEntity>> = dao.apps()
    val channels: Flow<List<NotificationChannelEntity>> = dao.channels()
    val ruleRows: Flow<List<NotificationRuleEntity>> = dao.rules()
    val rules: Flow<NotificationRules> = ruleRows.map { it.toRules() }

    /**
     * Writes the default rules the first time the app runs. Only once: if the user later deletes
     * every rule, that choice stays.
     */
    suspend fun ensureDefaultRules() {
        if (prefs.getBoolean(KEY_SEEDED, false)) return
        if (ruleRows.first().isEmpty()) dao.insertRules(NotificationRules.Default.toRows())
        prefs.edit().putBoolean(KEY_SEEDED, true).apply()
    }

    suspend fun app(packageName: String): NotificationAppEntity? = dao.app(packageName)

    suspend fun saveApp(app: NotificationAppEntity) = dao.upsertApp(app)

    suspend fun removeApp(packageName: String) = dao.deleteApp(packageName)

    suspend fun seeChannel(packageName: String, channelId: String, example: String) =
        dao.seeChannel(packageName, channelId, example)

    suspend fun setChannelEnabled(packageName: String, channelId: String, enabled: Boolean) =
        dao.setChannelEnabled(packageName, channelId, enabled)

    suspend fun addRule(kind: NotificationRuleKind, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (ruleRows.first().any { it.kind == kind && it.text.equals(clean, ignoreCase = true) }) return
        dao.insertRules(listOf(NotificationRuleEntity(kind = kind, text = clean)))
    }

    suspend fun deleteRule(id: Long) = dao.deleteRule(id)

    suspend fun restoreDefaultRules() = dao.replaceRules(NotificationRules.Default.toRows())

    private companion object {
        const val KEY_SEEDED = "notification_rules_seeded"
    }
}

private fun List<NotificationRuleEntity>.toRules() = NotificationRules(
    transactionWords = filter { it.kind == NotificationRuleKind.TRANSACTION }.map { it.text },
    ignoreWords = filter { it.kind == NotificationRuleKind.IGNORE }.map { it.text },
    incomeWords = filter { it.kind == NotificationRuleKind.INCOME }.map { it.text },
)

private fun NotificationRules.toRows(): List<NotificationRuleEntity> =
    transactionWords.map { NotificationRuleEntity(kind = NotificationRuleKind.TRANSACTION, text = it) } +
        ignoreWords.map { NotificationRuleEntity(kind = NotificationRuleKind.IGNORE, text = it) } +
        incomeWords.map { NotificationRuleEntity(kind = NotificationRuleKind.INCOME, text = it) }
