package com.example.barcodewallet.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.barcodewallet.data.CodeItem
import com.example.barcodewallet.data.CodeRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CodeViewModel(private val repository: CodeRepository) : ViewModel() {

    /**
     * Hot StateFlow: emits whenever the Room table changes.
     * All screens collect from this single source of truth.
     */
    val allCodes: StateFlow<List<CodeItem>> = repository.allCodes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun insertCode(codeItem: CodeItem) {
        viewModelScope.launch { repository.insertCode(codeItem) }
    }

    fun deleteCode(codeItem: CodeItem) {
        viewModelScope.launch { repository.deleteCode(codeItem) }
    }
}

class CodeViewModelFactory(private val repository: CodeRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CodeViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CodeViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
