package fenvor.financa.core.data

import fenvor.financa.core.model.Account
import fenvor.financa.core.model.Category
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
    ) { accounts, cards, categories, transactions ->
        FinanceData(
            accounts = accounts.map { it.toModel() },
            cards = cards.map { it.toModel() },
            categories = categories.map { it.toModel() },
            transactions = transactions.map { it.toModel() },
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

    suspend fun deleteTransaction(id: Long) = ledger.deleteTransaction(id)

    suspend fun deleteAllFinanceData() = ledger.deleteAllFinanceData()
}
