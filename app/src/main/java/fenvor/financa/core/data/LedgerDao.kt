package fenvor.financa.core.data

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {
    @Query("SELECT * FROM categories ORDER BY name COLLATE NOCASE")
    fun categories(): Flow<List<CategoryEntity>>

    /** Newest first. */
    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    fun transactions(): Flow<List<TransactionEntity>>

    /** Inserts (id 0) or updates; returns the new row id, or -1 when it updated. */
    @Upsert
    suspend fun upsertCategory(category: CategoryEntity): Long

    @Upsert
    suspend fun upsertTransactions(transactions: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransaction(id: Long)

    @Query("DELETE FROM transactions") suspend fun deleteAllTransactions()

    @Query("DELETE FROM cards") suspend fun deleteAllCards()

    @Query("DELETE FROM accounts") suspend fun deleteAllAccounts()

    @Query("DELETE FROM categories") suspend fun deleteAllCategories()

    /**
     * Every account, card, category and transaction, all or nothing. App settings stay; the
     * notification apps keep their rules but lose the account and card they were linked to.
     */
    @Transaction
    suspend fun deleteAllFinanceData() {
        deleteAllTransactions()
        deleteAllCards()
        deleteAllAccounts()
        deleteAllCategories()
    }
}
