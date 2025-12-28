package com.cngamau.mpesaledgerbook.data.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Date

/**
 * Transaction entity representing an M-Pesa transaction
 * Stored in Room database with indexes for performance
 */
@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["transactionType"]),
        Index(value = ["phoneNumber"])
    ]
)
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    /**
     * Timestamp when the transaction occurred
     * Stored as Long (milliseconds since epoch)
     */
    val timestamp: Long,
    
    /**
     * Type of transaction (RECEIVED, SENT, WITHDRAWAL, etc.)
     */
    val transactionType: String,
    
    /**
     * Transaction amount in KES (without fees)
     */
    val amount: Double,
    
    /**
     * Transaction fee in KES
     */
    val fee: Double,
    
    /**
     * Account balance after transaction
     */
    val balance: Double?,
    
    /**
     * Phone number involved in transaction (sender/receiver)
     */
    val phoneNumber: String?,
    
    /**
     * Transaction reference number
     */
    val reference: String?,
    
    /**
     * Transaction description/details
     */
    val description: String?,
    
    /**
     * Raw SMS message for debugging/reference
     */
    val rawMessage: String?,
    
    /**
     * User-added notes or receipt information for this transaction
     */
    val notes: String? = null
)
