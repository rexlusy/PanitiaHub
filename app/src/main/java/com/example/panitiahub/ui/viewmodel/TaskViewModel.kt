package com.example.panitiahub.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.panitiahub.data.TaskItem
import com.example.panitiahub.data.featureError
import com.example.panitiahub.data.repository.TaskRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TaskViewModel : ViewModel() {
    private val repository = TaskRepository
    private val _tasks = MutableStateFlow<List<TaskItem>>(emptyList())
    val tasks = _tasks.asStateFlow()
    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()
    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()
    private val _savedTaskId = MutableStateFlow<String?>(null)
    val savedTaskId = _savedTaskId.asStateFlow()
    private val _deletedTaskId = MutableStateFlow<String?>(null)
    val deletedTaskId = _deletedTaskId.asStateFlow()
    private var loadJob: Job? = null

    init { loadTasks() }

    fun consumeSavedTask(id: String) = _savedTaskId.compareAndSet(id, null)
    fun consumeDeletedTask(id: String) = _deletedTaskId.compareAndSet(id, null)
    fun clearError() { _errorMessage.value = null }

    fun loadTasks() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _isLoading.value = true
            clearError()
            try {
                _tasks.value = repository.getTasks()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _tasks.value = emptyList()
                _errorMessage.value = featureError(e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun saveTask(task: TaskItem) = mutate {
        val saved = repository.saveTask(task)
        _tasks.value = listOf(saved) + _tasks.value.filterNot { it.id == saved.id }
        _savedTaskId.value = saved.id
    }

    fun toggleTask(task: TaskItem) = mutate {
        val updated = repository.updateTask(task.copy(isCompleted = !task.isCompleted))
        _tasks.value = _tasks.value.map { if (it.id == updated.id) updated else it }
    }

    fun deleteTask(id: String) = mutate {
        repository.deleteTask(id)
        _tasks.value = _tasks.value.filterNot { it.id == id }
        _deletedTaskId.value = id
    }

    private fun mutate(write: suspend () -> Unit) {
        if (!_isSaving.compareAndSet(false, true)) return
        clearError()
        viewModelScope.launch {
            try {
                write()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = featureError(e)
            } finally {
                _isSaving.value = false
            }
        }
    }
}
