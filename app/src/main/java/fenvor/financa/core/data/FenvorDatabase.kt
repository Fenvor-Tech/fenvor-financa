package fenvor.financa.core.data

import android.content.Context
import androidx.room3.AutoMigration
import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase

/**
 * The app's only storage: a SQLite file inside the app's private folder, never backed up
 * (allowBackup=false). Bump [version] with a migration whenever a table changes; the schema of
 * each version is exported to app/schemas.
 *
 * v2: categories, transactions and the notification-reading settings.
 */
@Database(
    entities = [
        AccountEntity::class,
        CardEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        NotificationAppEntity::class,
        NotificationChannelEntity::class,
        NotificationRuleEntity::class,
    ],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@ColumnTypeConverters(LedgerConverters::class)
abstract class FenvorDatabase : RoomDatabase() {
    abstract fun walletDao(): WalletDao

    abstract fun ledgerDao(): LedgerDao

    abstract fun notificationDao(): NotificationDao

    companion object {
        fun open(context: Context): FenvorDatabase =
            Room.databaseBuilder(context, FenvorDatabase::class.java, "fenvor.db").build()
    }
}
