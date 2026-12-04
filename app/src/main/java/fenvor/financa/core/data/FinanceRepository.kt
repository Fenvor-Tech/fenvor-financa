package fenvor.financa.core.data

import fenvor.financa.core.model.Account
import fenvor.financa.core.model.Category
import fenvor.financa.core.model.Commitment
import fenvor.financa.core.model.CreditCard
import fenvor.financa.core.model.FinanceData
import fenvor.financa.core.model.Transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Reads and writes what the user registers. [data] emits a fresh [FinanceData] after every change. */
class FinanceRepository(private val wallet: WalletDao, private val ledger: LedgerDao) {
    val data: Flow<FinanceData> = combine(
        wallet.accounts(),
        wallet.cards(),
        ledger.categories(),
        ledger.transactions(),
        ledger.commitments(),
    ) { accounts, cards, categories, transactions, commitments ->
        FinanceData(
            accounts = accounts.map { it.toModel() },
            cards = cards.map { it.toModel() },
            categories = categories.map { it.toModel() },
            transactions = transactions.map { it.toModel() },
            commitments = commitments.map { it.toModel() },
        )
    }

    /** Saves a new (id 0) or edited account and returns its id. */
    suspend fun saveAccount(account: Account): Long =
        wallet.upsertAccount(account.toEntity()).let { if (account.id == 0L) it else account.id }

    /** Saves a new (id 0) or edited card and returns its id. */
    suspend fun saveCard(card: CreditCard): Long =
        wallet.upsertCard(card.toEntity()).let { if (card.id == 0L) it else card.id }

    /** Saves a new (id 0) or edited category and returns its id. */
    suspend fun saveCategory(category: Category): Long =
        ledger.upsertCategory(category.toEntity()).let { if (category.id == 0L) it else category.id }

    /** Saves new (id 0) or edited transactions, all at once (the installments of one purchase). */
    suspend fun saveTransactions(transactions: List<Transaction>) =
        ledger.upsertTransactions(transactions.map { it.toEntity() })

    /** Saves a new (id 0) or edited transaction and returns its id. */
    suspend fun saveTransaction(transaction: Transaction): Long =
        ledger.upsertTransaction(transaction.toEntity()).let { if (transaction.id == 0L) it else transaction.id }

    suspend fun deleteTransaction(id: Long) = ledger.deleteTransaction(id)

    suspend fun deleteAccount(id: Long) = wallet.deleteAccount(id)

    suspend fun deleteCard(id: Long) = wallet.deleteCard(id)

    suspend fun deleteCategory(id: Long) = ledger.deleteCategory(id)

    /** Saves a new commitment with its first transactions (a plan's installments, or this month's fixed one). */
    suspend fun saveCommitment(commitment: Commitment, transactions: List<Transaction>): Long =
        ledger.insertCommitment(commitment.toEntity(), transactions.map { it.toEntity() })

    /** Ends a commitment: it and the transactions [unpaidIds] still to come go; the past ones stay. */
    suspend fun deleteCommitment(id: Long, unpaidIds: List<Long>) = ledger.deleteCommitment(id, unpaidIds)

    suspend fun deleteAllFinanceData() = ledger.deleteAllFinanceData()
}
