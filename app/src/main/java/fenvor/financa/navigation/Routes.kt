package fenvor.financa.navigation

import fenvor.financa.R
import fenvor.financa.core.model.TransactionType
import androidx.annotation.DrawableRes
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

// Navigation 3 keys. @Serializable lets the back stack survive process death.

@Serializable data object HomeKey : NavKey

@Serializable data object TransactionsKey : NavKey

@Serializable data object WalletKey : NavKey

@Serializable data object ReportsKey : NavKey

@Serializable data object SettingsKey : NavKey

@Serializable data object CategoriesKey : NavKey

@Serializable data object NotificationSettingsKey : NavKey

@Serializable data object StorageKey : NavKey

/** Fixed incomes and expenses, and installment plans. */
@Serializable data object CommitmentsKey : NavKey

/** Settings of one monitored app, by package name. */
@Serializable data class NotificationAppKey(val packageName: String) : NavKey

/** The "Adicionar" screen: new transaction, account or card, one tab each, opening on [tab]. */
/**
 * [payCardId] opens the transaction form filled to pay that card's closed invoice; [fixedId] filled to
 * register that fixed item's occurrence due on epoch day [fixedDay].
 */
@Serializable
data class AddKey(
    val tab: AddTab = AddTab.TRANSACTION,
    val payCardId: Long? = null,
    val fixedId: Long? = null,
    val fixedDay: Long? = null,
) : NavKey

// Editing existing items (new ones go through AddKey).

@Serializable data class TransactionFormKey(val transactionId: Long) : NavKey

@Serializable data class AccountFormKey(val accountId: Long) : NavKey

@Serializable data class CardFormKey(val cardId: Long) : NavKey

/** [type] is the type of a new category; an existing one keeps its own. */
@Serializable data class CategoryFormKey(val categoryId: Long? = null, val type: TransactionType = TransactionType.EXPENSE) : NavKey

/** The tabs of the bottom bar, in order (the + button sits between the 2nd and 3rd). */
enum class TopLevelDestination(val key: NavKey, val label: String, @param:DrawableRes val icon: Int) {
    HOME(HomeKey, "Início", R.drawable.ic_home),
    TRANSACTIONS(TransactionsKey, "Lançamentos", R.drawable.ic_receipt_long),
    WALLET(WalletKey, "Carteira", R.drawable.ic_account_balance_wallet),
    REPORTS(ReportsKey, "Relatórios", R.drawable.ic_bar_chart),
    ;

    companion object {
        fun of(key: NavKey?): TopLevelDestination? = entries.firstOrNull { it.key == key }
    }
}
