package com.cngamau.mpesaledgerbook.data.parser

import java.util.Date

/**
 * Data class representing a parsed M-Pesa transaction
 * Contains all extracted information from SMS message
 */
data class ParsedTransaction(
    val transactionType: TransactionType,
    val amount: Double,
    val fee: Double = 0.0,
    val balance: Double? = null,
    val phoneNumber: String? = null,
    val reference: String? = null,
    val description: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val rawMessage: String
)
