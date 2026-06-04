package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.Transaction
import com.example.data.TransactionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Calendar

data class MonthlyExpenseBar(
    val label: String,
    val amount: Double,
    val percentage: Float
)

data class CategoryShare(
    val name: String,
    val amount: Double,
    val percentage: Float,
    val count: Int
)

data class FinanceUiState(
    val transactions: List<Transaction> = emptyList(),
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val balance: Double = 0.0,
    val monthlyExpenses: List<MonthlyExpenseBar> = emptyList(),
    val categoryShares: List<CategoryShare> = emptyList()
)

class FinanceViewModel(private val repository: TransactionRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(FinanceUiState())
    val uiState: StateFlow<FinanceUiState> = _uiState.asStateFlow()

    init {
        observeTransactions()
    }

    private fun observeTransactions() {
        viewModelScope.launch {
            repository.allTransactions.collectLatest { transactions ->
                if (transactions.isEmpty()) {
                    prepopulateDatabase()
                } else {
                    processTransactions(transactions)
                }
            }
        }
    }

    private fun processTransactions(list: List<Transaction>) {
        var income = 0.0
        var expense = 0.0
        for (t in list) {
            if (t.type == "INCOME") {
                income += t.amount
            } else {
                expense += t.amount
            }
        }
        val balance = income - expense

        // Process monthly expenses for the last 6 months
        val months = generateLast6Months()
        val monthlyMap = months.map { it.first to 0.0 }.toMap().toMutableMap()

        for (t in list) {
            if (t.type == "EXPENSE") {
                val key = getYearMonthKey(t.date)
                if (monthlyMap.containsKey(key)) {
                    monthlyMap[key] = (monthlyMap[key] ?: 0.0) + t.amount
                }
            }
        }

        val maxExpense = monthlyMap.values.maxOrNull() ?: 1.0
        val maxVal = if (maxExpense == 0.0) 1.0 else maxExpense

        val monthlyExpenses = months.map { (key, label) ->
            val amt = monthlyMap[key] ?: 0.0
            MonthlyExpenseBar(
                label = label,
                amount = amt,
                percentage = (amt / maxVal).toFloat()
            )
        }

        // Process category shares (expenses only)
        val categoryTotals = list.filter { it.type == "EXPENSE" }
            .groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }

        val totalCatExpense = categoryTotals.values.sum()
        val totalCatExpenseVal = if (totalCatExpense == 0.0) 1.0 else totalCatExpense

        val categoryShares = categoryTotals.map { (cat, amt) ->
            val count = list.count { it.type == "EXPENSE" && it.category == cat }
            CategoryShare(
                name = cat,
                amount = amt,
                percentage = (amt / totalCatExpenseVal).toFloat(),
                count = count
            )
        }.sortedByDescending { it.amount }

        _uiState.value = FinanceUiState(
            transactions = list,
            totalIncome = income,
            totalExpense = expense,
            balance = balance,
            monthlyExpenses = monthlyExpenses,
            categoryShares = categoryShares
        )
    }

    fun addTransaction(amount: Double, type: String, category: String, date: Long, note: String) {
        viewModelScope.launch {
            repository.insert(
                Transaction(
                    amount = amount,
                    type = type,
                    category = category,
                    date = date,
                    note = note
                )
            )
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.delete(transaction)
        }
    }

    fun deleteTransactionById(id: Int) {
        viewModelScope.launch {
            repository.deleteById(id)
        }
    }

    private fun prepopulateDatabase() {
        viewModelScope.launch {
            val mockData = listOf(
                // Jun 2026 (Month index 5)
                Transaction(amount = 8500000.0, type = "INCOME", category = "Gaji", date = getMockTimestamp(2026, 5, 1), note = "Gaji Bulanan Juni"),
                Transaction(amount = 1200000.0, type = "EXPENSE", category = "Belanja", date = getMockTimestamp(2026, 5, 2), note = "Belanja Supermarket"),
                Transaction(amount = 350000.0, type = "EXPENSE", category = "Makanan", date = getMockTimestamp(2026, 5, 3), note = "Makan di Luar"),
                Transaction(amount = 150000.0, type = "EXPENSE", category = "Transportasi", date = getMockTimestamp(2026, 5, 4), note = "Bensin & Tol"),

                // Mei 2026 (Month index 4)
                Transaction(amount = 8500000.0, type = "INCOME", category = "Gaji", date = getMockTimestamp(2026, 4, 1), note = "Gaji Bulanan Mei"),
                Transaction(amount = 1500000.0, type = "EXPENSE", category = "Utilitas", date = getMockTimestamp(2026, 4, 2), note = "Biaya Sewa Kontrakan"),
                Transaction(amount = 450000.0, type = "EXPENSE", category = "Utilitas", date = getMockTimestamp(2026, 4, 5), note = "Listrik & Internet"),
                Transaction(amount = 250000.0, type = "EXPENSE", category = "Hiburan", date = getMockTimestamp(2026, 4, 12), note = "Nonton Bioskop & Kopi"),

                // Apr 2026 (Month index 3)
                Transaction(amount = 8000000.0, type = "INCOME", category = "Gaji", date = getMockTimestamp(2026, 3, 1), note = "Gaji Bulanan April"),
                Transaction(amount = 900000.0, type = "EXPENSE", category = "Belanja", date = getMockTimestamp(2026, 3, 5), note = "Beli Baju & Sepatu"),
                Transaction(amount = 300000.0, type = "EXPENSE", category = "Transportasi", date = getMockTimestamp(2026, 3, 10), note = "Servis Motor Bulanan"),

                // Mar 2026 (Month index 2)
                Transaction(amount = 8000000.0, type = "INCOME", category = "Gaji", date = getMockTimestamp(2026, 2, 1), note = "Gaji Bulanan Maret"),
                Transaction(amount = 2000000.0, type = "EXPENSE", category = "Lainnya", date = getMockTimestamp(2026, 2, 15), note = "Kirim Uang ke Orang Tua"),
                Transaction(amount = 550000.0, type = "EXPENSE", category = "Makanan", date = getMockTimestamp(2026, 2, 18), note = "Makan Malam Bersama"),

                // Feb 2026 (Month index 1)
                Transaction(amount = 8000000.0, type = "INCOME", category = "Gaji", date = getMockTimestamp(2026, 1, 1), note = "Gaji Bulanan Februari"),
                Transaction(amount = 1100000.0, type = "EXPENSE", category = "Belanja", date = getMockTimestamp(2026, 1, 8), note = "Keperluan Rumah Tangga"),

                // Jan 2026 (Month index 0)
                Transaction(amount = 9000000.0, type = "INCOME", category = "Gaji", date = getMockTimestamp(2026, 0, 1), note = "Gaji Jan & Bonus Tahunan"),
                Transaction(amount = 2500000.0, type = "EXPENSE", category = "Hiburan", date = getMockTimestamp(2026, 0, 5), note = "Liburan Tahun Baru")
            )
            for (mock in mockData) {
                repository.insert(mock)
            }
        }
    }

    private fun getMockTimestamp(year: Int, month0Based: Int, day: Int): Long {
        val cal = Calendar.getInstance()
        cal.set(year, month0Based, day, 12, 0, 0)
        return cal.timeInMillis
    }

    private fun getYearMonthKey(timestamp: Long): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = timestamp
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        return String.format("%04d-%02d", year, month)
    }

    private fun generateLast6Months(): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, -5)
        for (i in 0..5) {
            val year = cal.get(Calendar.YEAR)
            val monthNum = cal.get(Calendar.MONTH) + 1
            val key = String.format("%04d-%02d", year, monthNum)
            val monthLabel = when(cal.get(Calendar.MONTH)) {
                Calendar.JANUARY -> "Jan"
                Calendar.FEBRUARY -> "Feb"
                Calendar.MARCH -> "Mar"
                Calendar.APRIL -> "Apr"
                Calendar.MAY -> "Mei"
                Calendar.JUNE -> "Jun"
                Calendar.JULY -> "Jul"
                Calendar.AUGUST -> "Agt"
                Calendar.SEPTEMBER -> "Sep"
                Calendar.OCTOBER -> "Okt"
                Calendar.NOVEMBER -> "Nov"
                Calendar.DECEMBER -> "Des"
                else -> ""
            }
            val label = "$monthLabel ${year.toString().takeLast(2)}"
            result.add(Pair(key, label))
            cal.add(Calendar.MONTH, 1)
        }
        return result
    }
}

class FinanceViewModelFactory(private val repository: TransactionRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FinanceViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return FinanceViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
