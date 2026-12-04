package fenvor.financa.navigation

import fenvor.financa.FenvorApp
import fenvor.financa.core.data.FinanceRepository
import fenvor.financa.core.model.Account
import fenvor.financa.core.model.Category
import fenvor.financa.core.model.CreditCard
import fenvor.financa.core.model.FinanceData
import fenvor.financa.core.notification.linkFixed
import fenvor.financa.core.model.Transaction
import fenvor.financa.feature.transactions.FormSave
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The app's data for every screen, and the saves. Saves run in [viewModelScope], so closing the
 * form right after "Salvar" doesn't cancel them.
 */
class FinanceViewModel(private val repository: FinanceRepository) : ViewModel() {
    /** Null until the database has answered for the first time. */
    val data: StateFlow<FinanceData?> =
        repository.data.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun saveAccount(account: Account, onSaved: (id: Long) -> Unit = {}) {
        viewModelScope.launch { onSaved(repository.saveAccount(account)) }
    }

    fun saveCard(card: CreditCard, onSaved: (id: Long) -> Unit = {}) {
        viewModelScope.launch { onSaved(repository.saveCard(card)) }
    }

    fun saveCategory(category: Category, onSaved: (id: Long) -> Unit = {}) {
        viewModelScope.launch { onSaved(repository.saveCategory(category)) }
    }

    fun saveTransactions(transactions: List<Transaction>) {
        viewModelScope.launch { repository.saveTransactions(transactions) }
    }

    /** Saves the transaction form: its transactions, and the commitment they belong to when it repeats. */
    fun save(form: FormSave) {
        viewModelScope.launch {
            if (form.commitment == null) {
                // A new one-off transaction that is a fixed item's occurrence typed by hand counts as it.
                val one = form.transactions.singleOrNull()?.takeIf { it.id == 0L }
                val data = data.value
                repository.saveTransactions(if (one != null && data != null) listOf(data.linkFixed(one)) else form.transactions)
            } else {
                repository.saveCommitment(form.commitment, form.transactions)
            }
        }
    }

    fun deleteCommitment(id: Long, unpaidIds: List<Long>) {
        viewModelScope.launch { repository.deleteCommitment(id, unpaidIds) }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch { repository.deleteTransaction(id) }
    }

    fun deleteAccount(id: Long) {
        viewModelScope.launch { repository.deleteAccount(id) }
    }

    fun deleteCard(id: Long) {
        viewModelScope.launch { repository.deleteCard(id) }
    }

    fun deleteCategory(id: Long) {
        viewModelScope.launch { repository.deleteCategory(id) }
    }

    fun deleteAllFinanceData() {
        viewModelScope.launch { repository.deleteAllFinanceData() }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { FinanceViewModel((this[APPLICATION_KEY] as FenvorApp).repository) }
        }
    }
}
