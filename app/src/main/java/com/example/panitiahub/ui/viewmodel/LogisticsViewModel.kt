package com.example.panitiahub.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.panitiahub.data.LogisticsItem
import com.example.panitiahub.data.featureError
import com.example.panitiahub.data.repository.LoanDraft
import com.example.panitiahub.data.repository.LogisticsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

data class LogisticsResult(val owner: String, val message: String, val success: Boolean)

class LogisticsViewModel : ViewModel() {
    var items by mutableStateOf(emptyList<LogisticsItem>())
        private set
    var isLoading by mutableStateOf(false)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var isSaving by mutableStateOf(false)
        private set
    var result by mutableStateOf<LogisticsResult?>(null)
        private set

    private var loadJob: Job? = null

    fun loadItems() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            isLoading = true
            loadError = null
            try {
                items = LogisticsRepository.getLogisticsItems()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                loadError = featureError(e)
            } finally {
                if (coroutineContext[Job]?.isCancelled != true) isLoading = false
            }
        }
    }

    fun addLogistics(draft: LoanDraft) = mutate(draft.id, "Peminjaman berhasil disimpan.") {
        val saved = LogisticsRepository.insertLogistics(draft)
        items = listOf(saved) + items.filterNot { it.id == saved.id }
    }

    suspend fun loadDraft(id: String) = LogisticsRepository.loadDraft(id)

    fun updateLogistics(draft: LoanDraft, owner: String) = mutate(owner, "Perubahan peminjaman tersimpan.") {
        val saved = LogisticsRepository.updateLogistics(draft)
        items = items.map { if (it.id == saved.id) saved else it }
    }

    fun markAsReturned(id: String, owner: String) = mutate(owner, "Pengembalian barang berhasil disimpan.") {
        val saved = LogisticsRepository.markAsReturned(id)
        items = items.map { if (it.id == saved.id) saved else it }
    }

    fun deleteLogistics(id: String, owner: String) = mutate(owner, "Catatan peminjaman berhasil dihapus.") {
        LogisticsRepository.deleteLogistics(id)
        items = items.filterNot { it.id == id }
    }

    fun clearResult() {
        result = null
    }

    private fun mutate(owner: String, message: String, write: suspend () -> Unit) {
        if (isSaving) return
        isSaving = true
        result = null
        viewModelScope.launch {
            try {
                write()
                result = LogisticsResult(owner, message, true)
                loadItems()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                result = LogisticsResult(owner, featureError(e), false)
            } finally {
                isSaving = false
            }
        }
    }
}
