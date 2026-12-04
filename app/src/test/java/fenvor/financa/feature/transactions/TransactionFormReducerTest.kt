package fenvor.financa.feature.transactions

import fenvor.financa.core.model.Category
import fenvor.financa.core.model.CategoryIcon
import fenvor.financa.core.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TransactionFormReducerTest {
    private val food = Category(1, "Alimentação", CategoryIcon.FOOD, 0, TransactionType.EXPENSE)
    private val salary = Category(2, "Salário", CategoryIcon.SALARY, 0, TransactionType.INCOME)
    private val base = TransactionFormUiState(date = LocalDate.of(2026, 12, 2), categories = listOf(food, salary))

    private fun TransactionFormUiState.apply(vararg actions: TransactionFormAction) =
        actions.fold(this) { state, action -> state.reduce(action) }

    @Test
    fun `an expense with amount, category and source can be saved`() {
        val state = base.apply(
            TransactionFormAction.Digit(5),
            TransactionFormAction.SelectCategory(food.id),
            TransactionFormAction.SelectSource(MoneySource.OfAccount(1)),
        )
        assertTrue(state.canSave)
    }

    @Test
    fun `switching to income drops the expense category and the card`() {
        val state = base
            .apply(
                TransactionFormAction.SelectCategory(food.id),
                TransactionFormAction.SelectSource(MoneySource.OfCard(7)),
                TransactionFormAction.SetInstallments(6),
            )
            .reduce(TransactionFormAction.SetType(TransactionType.INCOME))
        assertNull(state.categoryId)
        assertNull(state.source)
        assertEquals(1, state.installments)
    }

    @Test
    fun `installments survive only on card expenses`() {
        val onCard = base.apply(TransactionFormAction.SelectSource(MoneySource.OfCard(7)), TransactionFormAction.SetInstallments(10))
        assertTrue(onCard.allowsInstallments)
        assertEquals(10, onCard.installments)
        assertEquals(1, onCard.reduce(TransactionFormAction.SelectSource(MoneySource.OfAccount(1))).installments)
        assertEquals(MAX_INSTALLMENTS, onCard.reduce(TransactionFormAction.SetInstallments(500)).installments)
    }

    @Test
    fun `a transfer needs a different destination account`() {
        val transfer = base.apply(
            TransactionFormAction.SetType(TransactionType.TRANSFER),
            TransactionFormAction.Digit(1),
            TransactionFormAction.SelectSource(MoneySource.OfAccount(1)),
        )
        assertFalse(transfer.canSave)
        assertTrue(transfer.reduce(TransactionFormAction.SelectDestination(2)).canSave)
        // Picking the destination account as the source clears the destination.
        val same = transfer
            .reduce(TransactionFormAction.SelectDestination(2))
            .reduce(TransactionFormAction.SelectSource(MoneySource.OfAccount(2)))
        assertNull(same.destinationAccountId)
    }
}
