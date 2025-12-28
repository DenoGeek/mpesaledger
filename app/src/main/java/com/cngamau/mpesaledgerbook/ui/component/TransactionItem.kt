package com.cngamau.mpesaledgerbook.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cngamau.mpesaledgerbook.data.database.Transaction
import java.text.SimpleDateFormat
import java.util.TimeZone
import java.util.*

/**
 * Format currency amount as Ksh 1,234.56
 */
fun formatCurrency(amount: Double): String {
    return "Ksh ${String.format(Locale.US, "%,.2f", amount)}"
}

/**
 * Format timestamp to readable date string
 * Uses Africa/Nairobi timezone (EAT, UTC+3) to match M-Pesa message times
 */
fun formatDate(timestamp: Long): String {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).apply {
        timeZone = TimeZone.getTimeZone("Africa/Nairobi")
    }
    return dateFormat.format(Date(timestamp))
}

/**
 * Get transaction type display name
 */
fun getTransactionTypeDisplayName(type: String): String {
    return when (type) {
        "RECEIVED" -> "Received"
        "SENT" -> "Sent"
        "PAYBILL" -> "Paybill"
        "BUY_GOODS" -> "Buy Goods"
        "WITHDRAWAL" -> "Withdrawal"
        "REVERSAL" -> "Reversal"
        "FEE" -> "Fee"
        "BALANCE_INQUIRY" -> "Balance Inquiry"
        else -> type
    }
}


/**
 * Extract name from transaction description
 * For RECEIVED: "Received from JANE WANJIRU" -> "JANE WANJIRU"
 * For SENT: "Sent to DENIS MACHARIA" or "Paid to DIGITAL SAFI ENTERPRISES" -> "DENIS MACHARIA" or "DIGITAL SAFI ENTERPRISES"
 */
fun extractNameFromDescription(description: String?, transactionType: String): String? {
    if (description.isNullOrBlank()) return null
    
    return when (transactionType) {
        "RECEIVED" -> {
            // Pattern: "Received from NAME"
            val pattern = Regex("Received from (.+)", RegexOption.IGNORE_CASE)
            pattern.find(description)?.groupValues?.get(1)?.trim()
        }
        "SENT" -> {
            // Pattern: "Sent to NAME" or "Paid to NAME"
            val sentPattern = Regex("Sent to (.+)", RegexOption.IGNORE_CASE)
            val paidPattern = Regex("Paid to (.+)", RegexOption.IGNORE_CASE)
            sentPattern.find(description)?.groupValues?.get(1)?.trim()
                ?: paidPattern.find(description)?.groupValues?.get(1)?.trim()
        }
        else -> null
    }
}

/**
 * Format transaction display text
 * Returns "Received Ksh. from [name]" or "Sent Ksh. to [name]"
 */
fun formatTransactionDisplay(transaction: Transaction): String {
    val name = extractNameFromDescription(transaction.description, transaction.transactionType)
        ?: transaction.phoneNumber
        ?: "Unknown"
    
    return when (transaction.transactionType) {
        "RECEIVED" -> "Received Ksh. from $name"
        "SENT" -> "Sent Ksh. to $name"
        else -> getTransactionTypeDisplayName(transaction.transactionType)
    }
}

/**
 * Composable for displaying a single transaction item
 */
@Composable
fun TransactionItem(
    transaction: Transaction,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (transaction.transactionType == "RECEIVED" || transaction.transactionType == "SENT") {
                            formatTransactionDisplay(transaction)
                        } else {
                            getTransactionTypeDisplayName(transaction.transactionType)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    
                    // Only show description if it's not RECEIVED or SENT (since we already show it in the title)
                    if (transaction.transactionType != "RECEIVED" && transaction.transactionType != "SENT") {
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        transaction.description?.let { description ->
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    
                    // Show phone number only if it's not already included in the display text
                    if (transaction.transactionType != "RECEIVED" && transaction.transactionType != "SENT") {
                        transaction.phoneNumber?.let { phone ->
                            Text(
                                text = phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                
                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = formatCurrency(transaction.amount),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = when (transaction.transactionType) {
                            "RECEIVED", "REVERSAL" -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                    
                    if (transaction.fee > 0) {
                        Text(
                            text = "Fee: ${formatCurrency(transaction.fee)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDate(transaction.timestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                transaction.balance?.let { balance ->
                    Text(
                        text = "Balance: ${formatCurrency(balance)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
