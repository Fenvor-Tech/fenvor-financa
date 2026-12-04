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
 * v3: commitments (fixed monthly items and installment plans), linked from transactions.
 * v4: transfers to a card (invoice payments) and archived cards.
 * v5: how a transaction was paid (Pix, TED, débito…).
 */
@Database(
    entities = [
        AccountEntity::class,
        CardEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        CommitmentEntity::class,
        NotificationAppEntity::class,
        NotificationChannelEntity::class,
        NotificationRuleEntity::class,
    ],
    version = 5,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5)],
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
