package com.cngamau.mpesaledgerbook.ui.screen.home

import android.content.ContentResolver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cngamau.mpesaledgerbook.data.database.Transaction
import com.cngamau.mpesaledgerbook.data.repository.TransactionRepository
import com.cngamau.mpesaledgerbook.data.sms.SmsSyncService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * UI state for Home screen
 */
data class HomeUiState(
    val loadedTransactions: List<Transaction> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val currentOffset: Int = 0,
    val pageSize: Int = 200,
    val error: String? = null,
    val searchQuery: String = "",
    val selectedFilterType: String? = null // null means "All"
)

/**
 * ViewModel for Home screen
 * Manages transaction list state and search functionality
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val smsSyncService: SmsSyncService
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
    
    init {
        loadTransactions()
    }
    
    /**
     * Load initial transactions (first page)
     */
    private fun loadTransactions() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                error = null,
                currentOffset = 0,
                loadedTransactions = emptyList()
            )
            
            try {
                val state = _uiState.value
                val transactionsFlow = when {
                    state.searchQuery.isNotEmpty() -> {
                        repository.searchTransactionsPaginated(
                            state.searchQuery,
                            state.pageSize,
                            0
                        )
                    }
                    state.selectedFilterType != null -> {
                        repository.getTransactionsByTypePaginated(
                            state.selectedFilterType,
                            state.pageSize,
                            0
                        )
                    }
                    else -> {
                        repository.getTransactionsPaginated(state.pageSize, 0)
                    }
                }
                
                transactionsFlow
                    .catch { exception ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = exception.message ?: "Failed to load transactions"
                        )
                    }
                    .collect { transactions ->
                        // If we got a full page, assume there might be more
                        // If we got less than a full page, we know there are no more
                        val hasMore = transactions.size >= state.pageSize
                        
                        _uiState.value = _uiState.value.copy(
                            loadedTransactions = transactions,
                            isLoading = false,
                            error = null,
                            currentOffset = transactions.size,
                            hasMore = hasMore
                        )
                    }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load transactions"
                )
            }
        }
    }
    
    /**
     * Load more transactions (next page)
     */
    fun loadMoreTransactions() {
        val state = _uiState.value
        if (state.isLoadingMore || !state.hasMore) {
            return
        }
        
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingMore = true)
            
            try {
                val transactionsFlow = when {
                    state.searchQuery.isNotEmpty() -> {
                        repository.searchTransactionsPaginated(
                            state.searchQuery,
                            state.pageSize,
                            state.currentOffset
                        )
                    }
                    state.selectedFilterType != null -> {
                        repository.getTransactionsByTypePaginated(
                            state.selectedFilterType,
                            state.pageSize,
                            state.currentOffset
                        )
                    }
                    else -> {
                        repository.getTransactionsPaginated(state.pageSize, state.currentOffset)
                    }
                }
                
                transactionsFlow
                    .catch { exception ->
                        _uiState.value = _uiState.value.copy(
                            isLoadingMore = false,
                            error = exception.message ?: "Failed to load more transactions"
                        )
                    }
                    .collect { newTransactions ->
                        if (newTransactions.isEmpty()) {
                            _uiState.value = _uiState.value.copy(
                                isLoadingMore = false,
                                hasMore = false
                            )
                        } else {
                            // If we got a full page, assume there might be more
                            // If we got less than a full page, we know there are no more
                            val hasMore = newTransactions.size >= state.pageSize
                            val updatedTransactions = state.loadedTransactions + newTransactions
                            val newOffset = state.currentOffset + newTransactions.size
                            
                            _uiState.value = _uiState.value.copy(
                                loadedTransactions = updatedTransactions,
                                isLoadingMore = false,
                                currentOffset = newOffset,
                                hasMore = hasMore
                            )
                        }
                    }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoadingMore = false,
                    error = e.message ?: "Failed to load more transactions"
                )
            }
        }
    }
    
    /**
     * Search transactions
     * Note: Search clears the filter to show all matching results
     * Resets pagination to load from the beginning
     */
    fun search(query: String) {
        _uiState.value = _uiState.value.copy(
            searchQuery = query,
            selectedFilterType = null,
            currentOffset = 0,
            loadedTransactions = emptyList()
        )
        loadTransactions()
    }
    
    /**
     * Clear search and reload all transactions
     */
    fun clearSearch() {
        _uiState.value = _uiState.value.copy(searchQuery = "")
        loadTransactions()
    }
    
    /**
     * Filter transactions by type
     * Note: Filtering clears the search query
     * Resets pagination to load from the beginning
     * @param type Transaction type to filter by, or null to show all
     */
    fun filterByType(type: String?) {
        _uiState.value = _uiState.value.copy(
            selectedFilterType = type,
            searchQuery = "",
            currentOffset = 0,
            loadedTransactions = emptyList()
        )
        loadTransactions()
    }
    
    /**
     * Refresh transactions
     */
    fun refresh() {
        loadTransactions()
    }
    
    /**
     * Sync SMS messages
     */
    fun syncSms(contentResolver: ContentResolver) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            try {
                val result = smsSyncService.syncMessages(contentResolver)
                if (result.isSuccess) {
                    // Reload transactions after successful sync
                    loadTransactions()
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Sync completed with ${result.errorCount} errors. ${result.successCount} transactions added."
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to sync SMS messages"
                )
            }
        }
    }
}
