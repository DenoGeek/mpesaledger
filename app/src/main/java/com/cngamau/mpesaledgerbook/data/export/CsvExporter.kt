package com.cngamau.mpesaledgerbook.data.export

import android.content.Context
import com.cngamau.mpesaledgerbook.data.database.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*

/**
 * Service for exporting transactions to CSV format
 */
class CsvExporter(private val context: Context) {
    
    /**
     * Export transactions to CSV file
     * @param transactions List of transactions to export
     * @param filename Optional filename (default: mpesa_transactions_YYYYMMDD_HHMMSS.csv)
     * @return File path of exported CSV
     */
    suspend fun exportToCsv(
        transactions: List<Transaction>,
        filename: String? = null
    ): String = withContext(Dispatchers.IO) {
        val dateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
        val csvFilename = filename ?: "mpesa_transactions_${dateFormat.format(Date())}.csv"
        
        val file = File(context.getExternalFilesDir(null), csvFilename)
        FileWriter(file).use { writer ->
            // Write CSV header
            writer.appendLine("Date,Time,Type,Amount,Fee,Balance,Phone Number,Reference,Description")
            
            // Write transaction data
            transactions.forEach { transaction ->
                val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    .format(Date(transaction.timestamp))
                val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                    .format(Date(transaction.timestamp))
                
                writer.appendLine(
                    listOf(
                        date,
                        time,
                        transaction.transactionType,
                        transaction.amount.toString(),
                        transaction.fee.toString(),
                        transaction.balance?.toString() ?: "",
                        transaction.phoneNumber ?: "",
                        transaction.reference ?: "",
                        transaction.description?.replace(",", ";") ?: "" // Replace commas in description
                    ).joinToString(",")
                )
            }
        }
        
        file.absolutePath
    }
}
