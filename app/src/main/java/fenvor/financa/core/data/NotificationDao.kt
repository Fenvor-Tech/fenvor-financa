package fenvor.financa.core.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notification_apps ORDER BY label COLLATE NOCASE")
    fun apps(): Flow<List<NotificationAppEntity>>

    @Query("SELECT * FROM notification_apps WHERE packageName = :packageName")
    suspend fun app(packageName: String): NotificationAppEntity?

    @Upsert
    suspend fun upsertApp(app: NotificationAppEntity)

    @Query("DELETE FROM notification_apps WHERE packageName = :packageName")
    suspend fun deleteApp(packageName: String)

    @Query("SELECT * FROM notification_channels ORDER BY channelId")
    fun channels(): Flow<List<NotificationChannelEntity>>

    @Query("SELECT * FROM notification_channels WHERE packageName = :packageName AND channelId = :channelId")
    suspend fun channel(packageName: String, channelId: String): NotificationChannelEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChannel(channel: NotificationChannelEntity)

    @Query("UPDATE notification_channels SET example = :example WHERE packageName = :packageName AND channelId = :channelId")
    suspend fun updateExample(packageName: String, channelId: String, example: String)

    /** Records that [channelId] was seen, keeping its on/off choice, and returns it. */
    @Transaction
    suspend fun seeChannel(packageName: String, channelId: String, example: String): NotificationChannelEntity {
        insertChannel(NotificationChannelEntity(packageName, channelId, enabled = true, example = example))
        updateExample(packageName, channelId, example)
        return checkNotNull(channel(packageName, channelId))
    }

    @Query("UPDATE notification_channels SET enabled = :enabled WHERE packageName = :packageName AND channelId = :channelId")
    suspend fun setChannelEnabled(packageName: String, channelId: String, enabled: Boolean)

    @Query("SELECT * FROM notification_rules ORDER BY id")
    fun rules(): Flow<List<NotificationRuleEntity>>

    @Insert
    suspend fun insertRules(rules: List<NotificationRuleEntity>)

    @Query("DELETE FROM notification_rules WHERE id = :id")
    suspend fun deleteRule(id: Long)

    @Query("DELETE FROM notification_rules")
    suspend fun deleteAllRules()

    /** Replaces every rule with [rules] (restore defaults). */
    @Transaction
    suspend fun replaceRules(rules: List<NotificationRuleEntity>) {
        deleteAllRules()
        insertRules(rules)
    }
}
