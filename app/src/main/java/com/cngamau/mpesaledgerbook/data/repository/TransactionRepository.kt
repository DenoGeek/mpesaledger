package com.cngamau.mpesaledgerbook.data.repository

import com.cngamau.mpesaledgerbook.data.database.Transaction
import com.cngamau.mpesaledgerbook.data.database.TransactionDao
import com.cngamau.mpesaledgerbook.data.model.Summary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository for managing transactions
 * Provides Flow-based reactive data streams
 */
@Singleton
class TransactionRepository @Inject constructor(
    private val transactionDao: TransactionDao
) {
    
    /**
     * Get all transactions ordered by timestamp (newest first)
     */
    fun getAllTransactions(): Flow<List<Transaction>> {
        return transactionDao.getAllTransactions()
    }
    
    /**
     * Get transactions within a date range
     * @param startTimestamp Start of date range (inclusive) in milliseconds
     * @param endTimestamp End of date range (inclusive) in milliseconds
     */
    fun getTransactionsByDateRange(
        startTimestamp: Long,
        endTimestamp: Long
    ): Flow<List<Transaction>> {
        return transactionDao.getTransactionsByDateRange(startTimestamp, endTimestamp)
    }
    
    /**
     * Get transactions by type
     */
    fun getTransactionsByType(type: String): Flow<List<Transaction>> {
        return transactionDao.getTransactionsByType(type)
    }
    
    /**
     * Search transactions by description, reference, or phone number
     */
    fun searchTransactions(query: String): Flow<List<Transaction>> {
        return if (query.isBlank()) {
            getAllTransactions()
        } else {
            transactionDao.searchTransactions(query)
        }
    }
    
    /**
     * Get paginated transactions ordered by timestamp (newest first)
     * @param limit Maximum number of transactions to return
     * @param offset Number of transactions to skip
     */
    fun getTransactionsPaginated(limit: Int, offset: Int): Flow<List<Transaction>> {
        return transactionDao.getTransactionsPaginated(limit, offset)
    }
    
    /**
     * Get paginated transactions by type
     * @param type Transaction type to filter by
     * @param limit Maximum number of transactions to return
     * @param offset Number of transactions to skip
     */
    fun getTransactionsByTypePaginated(type: String, limit: Int, offset: Int): Flow<List<Transaction>> {
        return transactionDao.getTransactionsByTypePaginated(type, limit, offset)
    }
    
    /**
     * Get paginated search results
     * @param query Search query
     * @param limit Maximum number of transactions to return
     * @param offset Number of transactions to skip
     */
    fun searchTransactionsPaginated(query: String, limit: Int, offset: Int): Flow<List<Transaction>> {
        return if (query.isBlank()) {
            getTransactionsPaginated(limit, offset)
        } else {
            transactionDao.searchTransactionsPaginated(query, limit, offset)
        }
    }
    
    /**
     * Get total transaction count as Flow
     */
    fun getTransactionCountFlow(): Flow<Int> {
        return transactionDao.getTransactionCountFlow()
    }
    
    /**
     * Get count of transactions by type
     */
    fun getTransactionCountByType(type: String): Flow<Int> {
        return transactionDao.getTransactionCountByType(type)
    }
    
    /**
     * Get count of search results
     */
    fun getSearchResultCount(query: String): Flow<Int> {
        return if (query.isBlank()) {
            getTransactionCountFlow()
        } else {
            transactionDao.getSearchResultCount(query)
        }
    }
    
    /**
     * Get transaction by ID
     */
    suspend fun getTransactionById(id: Long): Transaction? {
        return transactionDao.getTransactionById(id)
    }
    
    /**
     * Insert a single transaction
     */
    suspend fun insertTransaction(transaction: Transaction): Long {
        return transactionDao.insertTransaction(transaction)
    }
    
    /**
     * Insert multiple transactions
     */
    suspend fun insertTransactions(transactions: List<Transaction>) {
        transactionDao.insertTransactions(transactions)
    }
    
    /**
     * Get summary statistics for all transactions
     * Calculates totals and net change
     */
    fun getSummary(): Flow<Summary> {
        return transactionDao.getAllTransactions().map { transactions ->
            val totalReceived = transactions
                .filter { it.transactionType == "RECEIVED" }
                .sumOf { it.amount }
            
            val totalSent = transactions
                .filter { it.transactionType == "SENT" }
                .sumOf { it.amount }
            
            val totalFees = transactions.sumOf { it.fee }
            
            Summary.create(
                totalReceived = totalReceived,
                totalSent = totalSent,
                totalFees = totalFees,
                transactionCount = transactions.size
            )
        }
    }
    
    /**
     * Get summary statistics for transactions within date range
     */
    fun getSummaryByDateRange(
        startTimestamp: Long,
        endTimestamp: Long
    ): Flow<Summary> {
        return transactionDao.getTransactionsByDateRange(startTimestamp, endTimestamp).map { transactions ->
            val totalReceived = transactions
                .filter { it.transactionType == "RECEIVED" }
                .sumOf { it.amount }
            
            val totalSent = transactions
                .filter { it.transactionType == "SENT" }
                .sumOf { it.amount }
            
            val totalFees = transactions.sumOf { it.fee }
            
            Summary.create(
                totalReceived = totalReceived,
                totalSent = totalSent,
                totalFees = totalFees,
                transactionCount = transactions.size
            )
        }
    }
    
    /**
     * Delete all transactions
     */
    suspend fun deleteAllTransactions() {
        transactionDao.deleteAllTransactions()
    }
    
    /**
     * Delete transaction by ID
     */
    suspend fun deleteTransaction(id: Long) {
        transactionDao.deleteTransaction(id)
    }
    
    /**
     * Update an existing transaction
     */
    suspend fun updateTransaction(transaction: Transaction) {
        transactionDao.updateTransaction(transaction)
    }
}
