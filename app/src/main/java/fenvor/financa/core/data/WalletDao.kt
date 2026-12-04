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
}
