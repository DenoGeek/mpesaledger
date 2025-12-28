package com.cngamau.mpesaledgerbook.ui.screen.summary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cngamau.mpesaledgerbook.data.model.Summary
import com.cngamau.mpesaledgerbook.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * UI state for Summary screen
 */
data class SummaryUiState(
    val summary: Summary = Summary(),
    val isLoading: Boolean = false,
    val error: String? = null
)

/**
 * ViewModel for Summary screen
 * Manages summary statistics and calculations
 */
@HiltViewModel
class SummaryViewModel @Inject constructor(
    private val repository: TransactionRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(SummaryUiState())
    val uiState: StateFlow<SummaryUiState> = _uiState.asStateFlow()
    
    init {
        loadSummary()
    }
    
    /**
     * Load summary statistics
     */
    private fun loadSummary() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            repository.getSummary()
                .catch { exception ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = exception.message ?: "Failed to load summary"
                    )
                }
                .collect { summary ->
                    _uiState.value = _uiState.value.copy(
                        summary = summary,
                        isLoading = false,
                        error = null
                    )
                }
        }
    }
    
    /**
     * Refresh summary
     */
    fun refresh() {
        loadSummary()
    }
}
