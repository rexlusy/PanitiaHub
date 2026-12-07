package com.example.panitiahub.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.panitiahub.data.ExpenseItem
import com.example.panitiahub.data.featureError
import com.example.panitiahub.data.repository.ExpenseDraft
import com.example.panitiahub.data.repository.ExpenseRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ExpenseViewModel : ViewModel() {
    private val repository = ExpenseRepository
    private val _expenses = MutableStateFlow<List<ExpenseItem>>(emptyList())
    val expenses = _expenses.asStateFlow()
    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()
    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()
    private val _savedFormId = MutableStateFlow<String?>(null)
    val savedFormId = _savedFormId.asStateFlow()
    private val _deletedExpenseId = MutableStateFlow<String?>(null)
    val deletedExpenseId = _deletedExpenseId.asStateFlow()
    private var refresh: Job? = null

    fun consumeSavedForm(id: String) = _savedFormId.compareAndSet(id, null)
    fun consumeDeletedExpense(id: String) = _deletedExpenseId.compareAndSet(id, null)

    fun clearError() { _errorMessage.value = null }

    fun loadExpenses() {
        refresh?.cancel()
        _isLoading.value = true
        refresh = viewModelScope.launch {
            try {
                clearError()
                _expenses.value = repository.getExpenses()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _expenses.value = emptyList()
                _errorMessage.value = featureError(e)
            } finally {
                if (isActive) _isLoading.value = false
            }
        }
    }

    suspend fun loadReceiptPhoto(path: String): String = repository.signedUrl(path)

    fun saveExpense(draft: ExpenseDraft) = mutate {
        val saved = repository.save(draft)
        _expenses.value = listOf(saved) + _expenses.value.filter { it.id != saved.id }
        _savedFormId.value = draft.formId
    }

    fun deleteExpense(id: String) = mutate {
        repository.deleteExpense(id)
        _expenses.value = _expenses.value.filter { it.id != id }
        _deletedExpenseId.value = id
    }

    private fun mutate(write: suspend () -> Unit) {
        if (!_isSaving.compareAndSet(false, true)) return
        clearError()
        refresh?.cancel()
        _isLoading.value = false
        viewModelScope.launch {
            try {
                write()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = featureError(e)
                return@launch
            } finally {
                _isSaving.value = false
            }
            loadExpenses()
        }
    }
}

