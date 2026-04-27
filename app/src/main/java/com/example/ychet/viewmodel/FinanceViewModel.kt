package com.example.ychet.viewmodel

import androidx.lifecycle.*
import com.example.ychet.data.local.Transaction
import com.example.ychet.data.repository.FinanceRepository
import kotlinx.coroutines.launch
import java.util.Calendar

class FinanceViewModel(private val repository: FinanceRepository) : ViewModel() {

    private val searchQuery = MutableLiveData("")
    private val minDate = MutableLiveData(0L)
    private val sortOrder = MutableLiveData("DATE_DESC")
    private val categoryFilter = MutableLiveData("Все")
    private val typeFilter = MutableLiveData("Все")

    private val _editingTransaction = MutableLiveData<Transaction?>()
    val editingTransaction: LiveData<Transaction?> = _editingTransaction

    private val filterTrigger = MediatorLiveData<Unit>().apply {
        addSource(searchQuery) { value = Unit }
        addSource(minDate) { value = Unit }
        addSource(sortOrder) { value = Unit }
        addSource(categoryFilter) { value = Unit }
        addSource(typeFilter) { value = Unit }
    }

    val allTransactions: LiveData<List<Transaction>> = filterTrigger.switchMap {
        repository.getFilteredTransactions("%${searchQuery.value ?: ""}%", minDate.value ?: 0L).asLiveData()
    }.map { list ->
        var filteredList = list

        //фильтр по категориям
        val currentCategory = categoryFilter.value ?: "Все"
        if (currentCategory != "Все") {
            filteredList = filteredList.filter { it.category == currentCategory }
        }

        // фильтр по типу
        val currentType = typeFilter.value ?: "Все"
        if (currentType != "Все") {
            filteredList = filteredList.filter { it.type == currentType }
        }

        // сортировка
        when (sortOrder.value ?: "DATE_DESC") {
            "DATE_ASC" -> filteredList.sortedBy { it.date }
            "DATE_DESC" -> filteredList.sortedByDescending { it.date }
            "AMOUNT_ASC" -> filteredList.sortedBy { it.amount }
            "AMOUNT_DESC" -> filteredList.sortedByDescending { it.amount }
            "INCOME_FIRST" -> filteredList.sortedByDescending { it.type == "Доход" }
            "EXPENSE_FIRST" -> filteredList.sortedByDescending { it.type == "Расход" }
            else -> filteredList.sortedByDescending { it.date }
        }
    }
    fun setSearchQuery(query: String) { searchQuery.value = query }
    fun setSortOrder(order: String) { sortOrder.value = order }
    fun setCategoryFilter(category: String) { categoryFilter.value = category }
    fun setTypeFilter(type: String) { typeFilter.value = type }

    fun setDateFilter(days: Int) {
        if (days == 0) {
            minDate.value = 0L
        } else {
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, -days)
            minDate.value = calendar.timeInMillis
        }
    }
    fun loadTransaction(id: Long) = viewModelScope.launch {
        _editingTransaction.value = repository.getTransactionById(id)
    }

    fun updateTransaction(transaction: Transaction) = viewModelScope.launch {
        repository.updateTransaction(transaction)
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
        }
    }

    fun addTransaction(type: String, category: String, amount: Double, date: Long, comment: String?) {
        viewModelScope.launch {
            val transaction = Transaction(
                type = type,
                category = category,
                amount = amount,
                date = date,
                comment = comment,
                userId = ""
            )
            repository.addTransaction(transaction)
        }
    }
}

class FinanceViewModelFactory(private val repository: FinanceRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FinanceViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return FinanceViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}