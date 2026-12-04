package fenvor.financa.core.data

import androidx.room3.Dao
import androidx.room3.Insert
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

    /** Inserts (id 0) or updates; returns the new row id, or -1 when it updated. */
    @Upsert
    suspend fun upsertTransaction(transaction: TransactionEntity): Long

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransaction(id: Long)

    /** Its transactions and commitments stay, without a category. */
    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategory(id: Long)

    @Query("SELECT * FROM commitments ORDER BY description COLLATE NOCASE")
    fun commitments(): Flow<List<CommitmentEntity>>

    @Insert
    suspend fun insertCommitmentRow(commitment: CommitmentEntity): Long

    /** Saves [commitment] and its [transactions] (linked to it), all or nothing; returns its id. */
    @Transaction
    suspend fun insertCommitment(commitment: CommitmentEntity, transactions: List<TransactionEntity>): Long {
        val id = insertCommitmentRow(commitment)
        upsertTransactions(transactions.map { it.copy(commitmentId = id) })
        return id
    }

    @Query("DELETE FROM transactions WHERE id IN (:ids)")
    suspend fun deleteTransactions(ids: List<Long>)

    @Query("DELETE FROM commitments WHERE id = :id")
    suspend fun deleteCommitmentRow(id: Long)

    /** Deletes commitment [id] and the transactions [unpaidIds] of it still to come; the past ones stay. */
    @Transaction
    suspend fun deleteCommitment(id: Long, unpaidIds: List<Long>) {
        deleteTransactions(unpaidIds)
        deleteCommitmentRow(id)
    }

    @Query("DELETE FROM commitments") suspend fun deleteAllCommitments()

    @Query("DELETE FROM transactions") suspend fun deleteAllTransactions()

    @Query("DELETE FROM cards") suspend fun deleteAllCards()

    @Query("DELETE FROM accounts") suspend fun deleteAllAccounts()

    @Query("DELETE FROM categories") suspend fun deleteAllCategories()

    /**
     * Every account, card, category, transaction and commitment, all or nothing. App settings stay; the
     * notification apps keep their rules but lose the account and card they were linked to.
     */
    @Transaction
    suspend fun deleteAllFinanceData() {
        deleteAllTransactions()
        deleteAllCommitments()
        deleteAllCards()
        deleteAllAccounts()
        deleteAllCategories()
    }
}
