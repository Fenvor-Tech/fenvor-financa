package fenvor.financa.core.data

import fenvor.financa.core.model.Category
import fenvor.financa.core.model.CategoryIcon
import fenvor.financa.core.model.Commitment
import fenvor.financa.core.model.CommitmentKind
import fenvor.financa.core.model.Installment
import fenvor.financa.core.model.PaymentMethod
import fenvor.financa.core.model.Transaction
import fenvor.financa.core.model.TransactionSource
import fenvor.financa.core.model.TransactionType
import androidx.room3.ColumnTypeConverter
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.time.LocalDate
import java.time.YearMonth

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: CategoryIcon,
    val color: Long,
    val type: TransactionType,
)

/**
 * Row of a [Transaction]. Deleting its account or card deletes it too; deleting its category just
 * leaves it without one.
 */
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = AccountEntity::class, parentColumns = ["id"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = CardEntity::class, parentColumns = ["id"], childColumns = ["cardId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = AccountEntity::class, parentColumns = ["id"], childColumns = ["destinationAccountId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = CommitmentEntity::class, parentColumns = ["id"], childColumns = ["commitmentId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = CardEntity::class, parentColumns = ["id"], childColumns = ["destinationCardId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [
        Index("categoryId"), Index("accountId"), Index("cardId"), Index("destinationAccountId"), Index("date"), Index("commitmentId"),
        Index("destinationCardId"),
    ],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val description: String,
    val amountCents: Long,
    val type: TransactionType,
    val date: LocalDate,
    val categoryId: Long?,
    val accountId: Long?,
    val cardId: Long?,
    val destinationAccountId: Long?,
    val paid: Boolean,
    val invoiceMonth: YearMonth?,
    val installmentNumber: Int?,
    val installmentTotal: Int?,
    val installmentGroup: Long?,
    val notes: String?,
    val source: TransactionSource,
    val commitmentId: Long?,
    val destinationCardId: Long?,
    val method: PaymentMethod?,
)

/**
 * Row of a [Commitment]. Deleting its account or card deletes it too; deleting it leaves its
 * transactions without one.
 */
@Entity(
    tableName = "commitments",
    foreignKeys = [
        ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = AccountEntity::class, parentColumns = ["id"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = CardEntity::class, parentColumns = ["id"], childColumns = ["cardId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("categoryId"), Index("accountId"), Index("cardId")],
)
data class CommitmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: CommitmentKind,
    val type: TransactionType,
    val description: String,
    val keyword: String,
    val amountCents: Long,
    val dayOfMonth: Int,
    val categoryId: Long?,
    val accountId: Long?,
    val cardId: Long?,
    val startMonth: YearMonth,
    val totalInstallments: Int?,
    val paidBefore: Int,
    val anticipated: Int,
)

/** Dates as day numbers and months as "2026-12", so both sort correctly as stored. */
class LedgerConverters {
    @ColumnTypeConverter fun dateToDay(date: LocalDate?): Long? = date?.toEpochDay()

    @ColumnTypeConverter fun dayToDate(day: Long?): LocalDate? = day?.let(LocalDate::ofEpochDay)

    @ColumnTypeConverter fun monthToText(month: YearMonth?): String? = month?.toString()

    @ColumnTypeConverter fun textToMonth(text: String?): YearMonth? = text?.let(YearMonth::parse)
}

fun CategoryEntity.toModel() = Category(id, name, icon, color, type)

fun Category.toEntity() = CategoryEntity(id, name, icon, color, type)

fun TransactionEntity.toModel() = Transaction(
    id = id,
    description = description,
    amountCents = amountCents,
    type = type,
    date = date,
    categoryId = categoryId,
    accountId = accountId,
    cardId = cardId,
    destinationAccountId = destinationAccountId,
    paid = paid,
    invoiceMonth = invoiceMonth,
    installment = if (installmentNumber != null && installmentTotal != null && installmentGroup != null) {
        Installment(installmentNumber, installmentTotal, installmentGroup)
    } else {
        null
    },
    notes = notes,
    source = source,
    commitmentId = commitmentId,
    destinationCardId = destinationCardId,
    method = method,
)

fun Transaction.toEntity() = TransactionEntity(
    id = id,
    description = description,
    amountCents = amountCents,
    type = type,
    date = date,
    categoryId = categoryId,
    accountId = accountId,
    cardId = cardId,
    destinationAccountId = destinationAccountId,
    paid = paid,
    invoiceMonth = invoiceMonth,
    installmentNumber = installment?.number,
    installmentTotal = installment?.total,
    installmentGroup = installment?.groupId,
    notes = notes,
    source = source,
    commitmentId = commitmentId,
    destinationCardId = destinationCardId,
    method = method,
)

fun CommitmentEntity.toModel() = Commitment(
    id, kind, type, description, keyword, amountCents, dayOfMonth, categoryId, accountId, cardId, startMonth,
    totalInstallments, paidBefore, anticipated,
)

fun Commitment.toEntity() = CommitmentEntity(
    id, kind, type, description, keyword, amountCents, dayOfMonth, categoryId, accountId, cardId, startMonth,
    totalInstallments, paidBefore, anticipated,
)
