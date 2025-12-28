package com.cngamau.mpesaledgerbook.ui.screen.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cngamau.mpesaledgerbook.data.database.Transaction
import com.cngamau.mpesaledgerbook.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * UI state for Transaction Detail screen
 */
data class TransactionDetailUiState(
    val transaction: Transaction? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

/**
 * ViewModel for Transaction Detail screen
 * Loads and manages a single transaction by ID
 */
@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    private val repository: TransactionRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    
    private val transactionId: Long = savedStateHandle.get<Long>("transactionId") ?: -1L
    
    private val _uiState = MutableStateFlow(TransactionDetailUiState(isLoading = true))
    val uiState: StateFlow<TransactionDetailUiState> = _uiState.asStateFlow()
    
    init {
        loadTransaction()
    }
    
    /**
     * Load transaction by ID
     */
    private fun loadTransaction() {
        if (transactionId == -1L) {
            _uiState.value = TransactionDetailUiState(
                error = "Invalid transaction ID"
            )
            return
        }
        
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            try {
                val transaction = repository.getTransactionById(transactionId)
                if (transaction != null) {
                    _uiState.value = TransactionDetailUiState(
                        transaction = transaction,
                        isLoading = false,
                        error = null
                    )
                } else {
                    _uiState.value = TransactionDetailUiState(
                        isLoading = false,
                        error = "Transaction not found"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = TransactionDetailUiState(
                    isLoading = false,
                    error = e.message ?: "Failed to load transaction"
                )
            }
        }
    }
    
    /**
     * Refresh transaction
     */
    fun refresh() {
        loadTransaction()
    }
    
    /**
     * Save notes for the current transaction
     * Formats notes to sentence case before saving
     */
    fun saveNotes(notes: String?) {
        val currentTransaction = _uiState.value.transaction ?: return
        
        viewModelScope.launch {
            try {
                val formattedNotes = notes?.takeIf { it.isNotBlank() }?.let { formatSentenceCase(it) }
                val updatedTransaction = currentTransaction.copy(notes = formattedNotes)
                repository.updateTransaction(updatedTransaction)
                // Reload to get updated transaction
                loadTransaction()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Failed to save notes"
                )
            }
        }
    }
    
    /**
     * Format text to sentence case
     * Capitalizes the first letter and ensures proper sentence formatting
     */
    private fun formatSentenceCase(text: String): String {
        if (text.isBlank()) return text
        
        // Trim and capitalize first letter, lowercase the rest
        val trimmed = text.trim()
        
        // Capitalize first letter and lowercase the rest
        val firstChar = trimmed.first().uppercaseChar()
        val rest = trimmed.substring(1).lowercase()
        
        return firstChar + rest
    }
}
