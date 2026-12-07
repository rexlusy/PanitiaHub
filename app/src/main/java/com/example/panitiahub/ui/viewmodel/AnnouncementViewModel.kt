package com.example.panitiahub.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.panitiahub.data.NoticeDraft
import com.example.panitiahub.data.NoticeItem
import com.example.panitiahub.data.featureError
import com.example.panitiahub.data.repository.AnnouncementRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AnnouncementViewModel : ViewModel() {
    private val _announcements = MutableStateFlow<List<NoticeItem>>(emptyList())
    val announcements = _announcements.asStateFlow()
    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()
    private val _listError = MutableStateFlow<String?>(null)
    val listError = _listError.asStateFlow()
    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()
    private val _saveError = MutableStateFlow<String?>(null)
    val saveError = _saveError.asStateFlow()
    private val _publishedId = MutableStateFlow<String?>(null)
    val publishedId = _publishedId.asStateFlow()
    private val _deletedId = MutableStateFlow<String?>(null)
    val deletedId = _deletedId.asStateFlow()
    private var loadingJob: Job? = null

    fun loadAnnouncements() {
        loadingJob?.cancel()
        loadingJob = viewModelScope.launch {
            _isLoading.value = true
            _listError.value = null
            try {
                _announcements.value = AnnouncementRepository.getAnnouncements()
                _isLoading.value = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _announcements.value = emptyList()
                _listError.value = featureError(e)
                _isLoading.value = false
            }
        }
    }

    fun clearSaveError() {
        _saveError.value = null
    }

    fun consumePublished(id: String): Boolean = _publishedId.compareAndSet(id, null)

    fun consumeDeleted(id: String): Boolean = _deletedId.compareAndSet(id, null)

    fun saveAnnouncement(draft: NoticeDraft, editId: String?) = mutate {
        val saved = AnnouncementRepository.saveAnnouncement(draft, editId)
        _announcements.value = if (editId == null) {
            listOf(saved) + _announcements.value.filterNot { it.id == saved.id }
        } else {
            _announcements.value.map { if (it.id == saved.id) saved else it }
        }
        _publishedId.value = draft.id
    }

    fun deleteAnnouncement(id: String) = mutate {
        AnnouncementRepository.deleteAnnouncement(id)
        _announcements.value = _announcements.value.filterNot { it.id == id }
        _deletedId.value = id
    }

    private fun mutate(write: suspend () -> Unit) {
        if (!_isSaving.compareAndSet(false, true)) return
        loadingJob?.cancel()
        _isLoading.value = false
        _saveError.value = null
        viewModelScope.launch {
            try {
                write()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _saveError.value = featureError(e)
            } finally {
                _isSaving.value = false
            }
        }
    }
}
