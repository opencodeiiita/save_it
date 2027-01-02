package com.phi.nance.ui.screens.budget

import androidx.lifecycle.viewModelScope
import com.phi.nance.domain.model.Budget
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.repository.BudgetRepository
import com.phi.nance.domain.repository.DuplicateBudgetException
import com.phi.nance.domain.repository.TransactionRepository
import com.phi.nance.domain.usecase.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val budgets = TestBudgetRepository()
    private val transactions = TestTransactionRepository()
    private lateinit var vm: BudgetViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)

        vm = BudgetViewModel(
            GetMonthlyBudgetProgressUseCase(budgets, transactions),
            AddBudgetUseCase(budgets),
            UpdateBudgetUseCase(budgets),
            DeleteBudgetUseCase(budgets),
            flowOf("INR")
        )
    }

    @After
    fun cleanup() {
        vm.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `month change clears previous budget`() = runTest(dispatcher) {
        runCurrent()

        val month = vm.uiState.value.selectedMonth

        vm.saveBudget(month, "10000", null)
        runCurrent()

        assertNotNull(vm.uiState.value.progress?.overall)

        vm.nextMonth()

        assertTrue(vm.uiState.value.isLoading)
        assertNull(vm.uiState.value.progress)

        runCurrent()

        assertFalse(vm.uiState.value.isLoading)
        assertNull(vm.uiState.value.progress?.overall)

        vm.previousMonth()
        runCurrent()

        assertEquals(month, vm.uiState.value.selectedMonth)
        assertNotNull(vm.uiState.value.progress?.overall)
    }

    @Test
    fun `expense updates both budgets without double counting`() =
        runTest(dispatcher) {

            runCurrent()
            val month = vm.uiState.value.selectedMonth

            vm.saveBudget(month, "10000", null)
            runCurrent()

            vm.saveBudget(month, "3000", Category.FOOD)
            runCurrent()

            val expense = Transaction(
                amount = 500.0,
                title = "Lunch",
                category = "food"
            )

            val id = transactions.addTransaction(expense)
            runCurrent()

            val progress = vm.uiState.value.progress!!

            assertEquals(
                Money.fromDouble(500.0),
                progress.totalExpensesThisMonth
            )

            assertEquals(
                Money.fromDouble(9500.0),
                progress.overall!!.remaining
            )

            assertEquals(
                Money.fromDouble(2500.0),
                progress.categoryProgress.single().remaining
            )

            transactions.updateTransaction(
                expense.copy(id = id, amount = 750.0)
            )
            runCurrent()

            assertEquals(
                Money.fromDouble(9250.0),
                vm.uiState.value.progress!!.overall!!.remaining
            )

            transactions.deleteTransaction(expense.copy(id = id))
            runCurrent()

            assertEquals(
                Money.ZERO,
                vm.uiState.value.progress!!.totalExpensesThisMonth
            )
        }

    @Test
    fun `invalid and duplicate budgets are rejected`() =
        runTest(dispatcher) {

            runCurrent()
            val month = vm.uiState.value.selectedMonth

            vm.saveBudget(month, "0", null)
            assertNotNull(vm.uiState.value.actionError)

            vm.saveBudget(month, "1000", null)
            runCurrent()
            assertNull(vm.uiState.value.actionError)

            vm.saveBudget(month, "2000", null)
            runCurrent()

            assertNotNull(vm.uiState.value.actionError)
            assertEquals(1, budgets.data.value.size)
        }

    @Test
    fun `edit and delete update budget progress`() =
        runTest(dispatcher) {

            runCurrent()
            val month = vm.uiState.value.selectedMonth

            vm.saveBudget(month, "1000", Category.FOOD)
            runCurrent()

            val budget = budgets.data.value.single()

            vm.saveBudget(
                month,
                "1500.50",
                Category.FOOD,
                budget.id
            )
            runCurrent()

            assertEquals(
                Money.fromDouble(1500.50),
                vm.uiState.value.progress!!
                    .categoryProgress.single().totalBudget
            )

            vm.deleteBudget(budgets.data.value.single())
            runCurrent()

            assertTrue(
                vm.uiState.value.progress!!
                    .categoryProgress.isEmpty()
            )
        }
}

private class TestBudgetRepository : BudgetRepository {

    val data = MutableStateFlow<List<Budget>>(emptyList())
    private var nextId = 1L

    override fun observeBudgetsForMonth(
        year: Int,
        month: Int
    ): Flow<List<Budget>> = data.map { list ->
        list.filter { it.year == year && it.month == month }
    }

    override suspend fun getBudget(id: Long): Budget? {
        return data.value.find { it.id == id }
    }

    override suspend fun addBudget(budget: Budget): Long {
        if (data.value.any {
                it.year == budget.year &&
                it.month == budget.month &&
                it.category == budget.category
            }) {
            throw DuplicateBudgetException()
        }

        val id = nextId++
        data.value = data.value + budget.copy(id = id)
        return id
    }

    override suspend fun updateBudget(budget: Budget): Boolean {
        if (getBudget(budget.id) == null) return false

        if (data.value.any {
                it.id != budget.id &&
                it.year == budget.year &&
                it.month == budget.month &&
                it.category == budget.category
            }) {
            throw DuplicateBudgetException()
        }

        data.value = data.value.map {
            if (it.id == budget.id) budget else it
        }
        return true
    }

    override suspend fun deleteBudget(id: Long): Boolean {
        if (getBudget(id) == null) return false

        data.value = data.value.filter { it.id != id }
        return true
    }
}

private class TestTransactionRepository : TransactionRepository {

    private val data =
        MutableStateFlow<List<Transaction>>(emptyList())

    private var nextId = 1L

    override fun getAllTransactions(): Flow<List<Transaction>> = data

    override fun getTransactionsByDateRange(
        start: Long,
        end: Long
    ): Flow<List<Transaction>> = data.map { list ->
        list.filter {
            it.timestamp >= start && it.timestamp < end
        }
    }

    override suspend fun addTransaction(
        transaction: Transaction
    ): Long {
        val id = nextId++
        data.value = data.value + transaction.copy(id = id)
        return id
    }

    override suspend fun updateTransaction(
        transaction: Transaction
    ) {
        data.value = data.value.map {
            if (it.id == transaction.id) transaction else it
        }
    }

    override suspend fun deleteTransaction(
        transaction: Transaction
    ) {
        data.value = data.value.filter {
            it.id != transaction.id
        }
    }

    override suspend fun processRecurringTransactions() = Unit
}