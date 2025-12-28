package com.cngamau.mpesaledgerbook.data.database

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Room database for M-Pesa transactions
 * Version 2 - added notes field
 */
@Database(
    entities = [Transaction::class],
    version = 2,
    exportSchema = false
)
abstract class MpesaDatabase : RoomDatabase() {
    
    /**
     * Provides access to TransactionDao
     */
    abstract fun transactionDao(): TransactionDao
    
    companion object {
        const val DATABASE_NAME = "mpesa_database"
    }
}
