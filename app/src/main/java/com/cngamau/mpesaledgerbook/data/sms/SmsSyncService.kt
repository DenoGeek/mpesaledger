package com.cngamau.mpesaledgerbook.data.sms

import android.content.ContentResolver
import com.cngamau.mpesaledgerbook.data.database.Transaction
import com.cngamau.mpesaledgerbook.data.parser.MpesaMessageParser
import com.cngamau.mpesaledgerbook.data.repository.TransactionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Service for syncing SMS messages to database
 * Parses M-Pesa messages and inserts transactions
 */
@Singleton
class SmsSyncService @Inject constructor(
    private val repository: TransactionRepository,
    private val parser: MpesaMessageParser
) {
    
    /**
     * Sync M-Pesa messages from SMS inbox to database
     * @param contentResolver ContentResolver for reading SMS
     * @return SyncResult with count of processed messages
     */
    suspend fun syncMessages(contentResolver: ContentResolver): SyncResult = withContext(Dispatchers.IO) {
        val smsReader = SmsReader(contentResolver)
        val messages = smsReader.readMpesaMessages()
        
        var successCount = 0
        var errorCount = 0
        var duplicateCount = 0
        
        // Get existing transactions to check for duplicates
        val existingTransactions = repository.getAllTransactions().first()
        
        val transactionsToInsert = mutableListOf<Transaction>()
        
        messages.forEach { message ->
            try {
                val parsed = parser.parse(message)
                if (parsed != null) {
                    // Check for duplicates based on timestamp and amount
                    val isDuplicate = existingTransactions.any { existing ->
                        existing.timestamp == parsed.timestamp &&
                        existing.amount == parsed.amount &&
                        existing.transactionType == parsed.transactionType.name
                    }
                    
                    if (!isDuplicate) {
                        val transaction = Transaction(
                            timestamp = parsed.timestamp,
                            transactionType = parsed.transactionType.name,
                            amount = parsed.amount,
                            fee = parsed.fee,
                            balance = parsed.balance,
                            phoneNumber = parsed.phoneNumber,
                            reference = parsed.reference,
                            description = parsed.description,
                            rawMessage = parsed.rawMessage
                        )
                        transactionsToInsert.add(transaction)
                        successCount++
                    } else {
                        duplicateCount++
                    }
                } else {
                    errorCount++
                }
            } catch (e: Exception) {
                errorCount++
            }
        }
        
        // Insert all transactions in batch
        if (transactionsToInsert.isNotEmpty()) {
            repository.insertTransactions(transactionsToInsert)
        }
        
        SyncResult(
            totalMessages = messages.size,
            successCount = successCount,
            errorCount = errorCount,
            duplicateCount = duplicateCount
        )
    }
    
    /**
     * Result of SMS sync operation
     */
    data class SyncResult(
        val totalMessages: Int,
        val successCount: Int,
        val errorCount: Int,
        val duplicateCount: Int
    ) {
        val isSuccess: Boolean
            get() = errorCount == 0 && successCount > 0
    }
}
