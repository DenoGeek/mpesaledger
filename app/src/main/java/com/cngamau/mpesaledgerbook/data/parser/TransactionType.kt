package com.cngamau.mpesaledgerbook.data.parser

/**
 * Enum representing different types of M-Pesa transactions
 */
enum class TransactionType {
    RECEIVED,      // Money received from another person
    SENT,          // Money sent to another person
    PAYBILL,       // Payment to paybill number
    BUY_GOODS,     // Payment at merchant (till number)
    WITHDRAWAL,    // Cash withdrawal at ATM or agent
    REVERSAL,      // Transaction reversal
    FEE,           // Fee deduction
    BALANCE_INQUIRY, // Balance inquiry
    UNKNOWN        // Unknown or unparseable transaction
}
