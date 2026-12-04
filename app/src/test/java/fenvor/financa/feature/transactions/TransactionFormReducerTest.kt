package fenvor.financa.feature.transactions

import fenvor.financa.core.model.Category
import fenvor.financa.core.model.CategoryIcon
import fenvor.financa.core.model.CommitmentKind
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
            TransactionFormAction.SetAmount(5),
            TransactionFormAction.SelectCategory(food.id),
            TransactionFormAction.SelectSource(MoneySource.OfAccount(1)),
        )
        assertTrue(state.canSave)
        // The category is optional, and tapping it again clears it.
        assertTrue(state.reduce(TransactionFormAction.SelectCategory(null)).canSave)
    }

    @Test
    fun `switching to income drops the expense category, the card and the installments`() {
        val state = base
            .apply(
                TransactionFormAction.SelectCategory(food.id),
                TransactionFormAction.SelectSource(MoneySource.OfCard(7)),
                TransactionFormAction.SetRepeat(Repeat.INSTALLMENTS),
            )
            .reduce(TransactionFormAction.SetType(TransactionType.INCOME))
        assertNull(state.categoryId)
        assertNull(state.source)
        assertEquals(Repeat.MONTHLY, state.repeats)
    }

    @Test
    fun `installments need at least two and one still to pay`() {
        val plan = base.apply(
            TransactionFormAction.SetAmount(9),
            TransactionFormAction.SelectCategory(food.id),
            TransactionFormAction.SelectSource(MoneySource.OfAccount(1)),
            TransactionFormAction.SetRepeat(Repeat.INSTALLMENTS),
            TransactionFormAction.SetPlanKind(CommitmentKind.FINANCING),
        )
        assertEquals(2, plan.installments)
        assertTrue(plan.canSave)
        assertFalse(plan.apply(TransactionFormAction.SetPaidBefore(1), TransactionFormAction.SetAnticipated(1)).canSave)
        assertEquals(MAX_INSTALLMENTS, plan.reduce(TransactionFormAction.SetInstallments(5_000)).installments)
        // A transfer never repeats.
        assertEquals(Repeat.NONE, plan.reduce(TransactionFormAction.SetType(TransactionType.TRANSFER)).repeats)
    }

    @Test
    fun `a transfer needs a different destination account`() {
        val transfer = base.apply(
            TransactionFormAction.SetType(TransactionType.TRANSFER),
            TransactionFormAction.SetAmount(1),
            TransactionFormAction.SelectSource(MoneySource.OfAccount(1)),
        )
        assertFalse(transfer.canSave)
        assertTrue(transfer.reduce(TransactionFormAction.SelectDestination(MoneySource.OfAccount(2))).canSave)
        // Picking the destination account as the source clears the destination.
        val same = transfer
            .reduce(TransactionFormAction.SelectDestination(MoneySource.OfAccount(2)))
            .reduce(TransactionFormAction.SelectSource(MoneySource.OfAccount(2)))
        assertNull(same.destination)
    }
}
