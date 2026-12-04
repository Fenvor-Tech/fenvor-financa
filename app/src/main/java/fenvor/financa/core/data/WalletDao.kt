package fenvor.financa.core.data

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface WalletDao {
    @Query("SELECT * FROM accounts ORDER BY name COLLATE NOCASE")
    fun accounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM cards ORDER BY nickname COLLATE NOCASE")
    fun cards(): Flow<List<CardEntity>>

    /** Inserts (id 0) or updates; returns the new row id, or -1 when it updated. */
    @Upsert
    suspend fun upsertAccount(account: AccountEntity): Long

    /** Inserts (id 0) or updates; returns the new row id, or -1 when it updated. */
    @Upsert
    suspend fun upsertCard(card: CardEntity): Long

    /** Its transactions, transfers to it and commitments go too; cards paid from it and linked apps just lose the link. */
    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteAccount(id: Long)

    /** Its purchases, invoice payments and commitments go too; linked apps just lose the link. */
    @Query("DELETE FROM cards WHERE id = :id")
    suspend fun deleteCard(id: Long)
}
