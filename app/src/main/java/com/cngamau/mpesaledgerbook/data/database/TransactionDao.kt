package com.cngamau.mpesaledgerbook.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for Transaction entity
 * Provides methods to interact with the transactions table
 */
@Dao
interface TransactionDao {
    
    /**
     * Get all transactions ordered by timestamp (newest first)
     */
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<Transaction>>
    
    /**
     * Get transactions within a date range
     * @param startTimestamp Start of date range (inclusive)
     * @param endTimestamp End of date range (inclusive)
     */
    @Query("""
        SELECT * FROM transactions 
        WHERE timestamp >= :startTimestamp AND timestamp <= :endTimestamp 
        ORDER BY timestamp DESC
    """)
    fun getTransactionsByDateRange(
        startTimestamp: Long,
        endTimestamp: Long
    ): Flow<List<Transaction>>
    
    /**
     * Get transactions by type
     */
    @Query("SELECT * FROM transactions WHERE transactionType = :type ORDER BY timestamp DESC")
    fun getTransactionsByType(type: String): Flow<List<Transaction>>
    
    /**
     * Search transactions by description, reference, or phone number
     */
    @Query("""
        SELECT * FROM transactions 
        WHERE description LIKE '%' || :query || '%' 
           OR reference LIKE '%' || :query || '%' 
           OR phoneNumber LIKE '%' || :query || '%'
        ORDER BY timestamp DESC
    """)
    fun searchTransactions(query: String): Flow<List<Transaction>>
    
    /**
     * Get transaction by ID
     */
    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Long): Transaction?
    
    /**
     * Insert a single transaction
     * Uses REPLACE strategy to handle duplicates
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: Transaction): Long
    
    /**
     * Insert multiple transactions
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<Transaction>)
    
    /**
     * Get total received amount (sum of amounts where type is RECEIVED)
     */
    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE transactionType = 'RECEIVED'")
    suspend fun getTotalReceived(): Double
    
    /**
     * Get total sent amount (sum of amounts where type is SENT)
     */
    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE transactionType = 'SENT'")
    suspend fun getTotalSent(): Double
    
    /**
     * Get total fees (sum of all fees)
     */
    @Query("SELECT COALESCE(SUM(fee), 0) FROM transactions")
    suspend fun getTotalFees(): Double
    
    /**
     * Get transaction count
     */
    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun getTransactionCount(): Int
    
    /**
     * Get transaction count as Flow
     */
    @Query("SELECT COUNT(*) FROM transactions")
    fun getTransactionCountFlow(): Flow<Int>
    
    /**
     * Get paginated transactions ordered by timestamp (newest first)
     * @param limit Maximum number of transactions to return
     * @param offset Number of transactions to skip
     */
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC LIMIT :limit OFFSET :offset")
    fun getTransactionsPaginated(limit: Int, offset: Int): Flow<List<Transaction>>
    
    /**
     * Get paginated transactions by type
     * @param type Transaction type to filter by
     * @param limit Maximum number of transactions to return
     * @param offset Number of transactions to skip
     */
    @Query("SELECT * FROM transactions WHERE transactionType = :type ORDER BY timestamp DESC LIMIT :limit OFFSET :offset")
    fun getTransactionsByTypePaginated(type: String, limit: Int, offset: Int): Flow<List<Transaction>>
    
    /**
     * Get count of transactions by type
     */
    @Query("SELECT COUNT(*) FROM transactions WHERE transactionType = :type")
    fun getTransactionCountByType(type: String): Flow<Int>
    
    /**
     * Get paginated search results
     * @param query Search query
     * @param limit Maximum number of transactions to return
     * @param offset Number of transactions to skip
     */
    @Query("""
        SELECT * FROM transactions 
        WHERE description LIKE '%' || :query || '%' 
           OR reference LIKE '%' || :query || '%' 
           OR phoneNumber LIKE '%' || :query || '%'
        ORDER BY timestamp DESC 
        LIMIT :limit OFFSET :offset
    """)
    fun searchTransactionsPaginated(query: String, limit: Int, offset: Int): Flow<List<Transaction>>
    
    /**
     * Get count of search results
     */
    @Query("""
        SELECT COUNT(*) FROM transactions 
        WHERE description LIKE '%' || :query || '%' 
           OR reference LIKE '%' || :query || '%' 
           OR phoneNumber LIKE '%' || :query || '%'
    """)
    fun getSearchResultCount(query: String): Flow<Int>
    
    /**
     * Delete all transactions
     */
    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()
    
    /**
     * Delete transaction by ID
     */
    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransaction(id: Long)
    
    /**
     * Update an existing transaction
     */
    @Update
    suspend fun updateTransaction(transaction: Transaction)
}
