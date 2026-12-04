package fenvor.financa.core.data

import fenvor.financa.core.model.Account
import fenvor.financa.core.model.CreditCard
import fenvor.financa.core.model.Institution
import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

/** Row of an [Account]. Id 0 means "not saved yet": the database assigns one. */
@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val institution: Institution,
    val initialBalanceCents: Long,
    val hideBalance: Boolean,
    val archived: Boolean,
)

/** Row of a [CreditCard]. Deleting its payment account just clears the link. */
@Entity(
    tableName = "cards",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["paymentAccountId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("paymentAccountId")],
)
data class CardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nickname: String,
    val issuer: Institution,
    val lastFourDigits: String?,
    val limitCents: Long,
    val closingDay: Int,
    val dueDay: Int,
    val paymentAccountId: Long?,
    val color: Long,
    @ColumnInfo(defaultValue = "0") val archived: Boolean,
)

fun AccountEntity.toModel() = Account(id, name, institution, initialBalanceCents, hideBalance, archived)

fun Account.toEntity() = AccountEntity(id, name, institution, initialBalanceCents, hideBalance, archived)

fun CardEntity.toModel() =
    CreditCard(id, nickname, issuer, lastFourDigits, limitCents, closingDay, dueDay, paymentAccountId, color, archived)

fun CreditCard.toEntity() =
    CardEntity(id, nickname, issuer, lastFourDigits, limitCents, closingDay, dueDay, paymentAccountId, color, archived)
