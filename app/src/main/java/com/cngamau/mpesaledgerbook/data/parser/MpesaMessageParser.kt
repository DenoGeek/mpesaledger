package com.cngamau.mpesaledgerbook.data.parser

import android.util.Log
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.regex.Pattern

/**
 * Parser for M-Pesa SMS messages
 * Extracts transaction details using strict regex patterns for SENT and RECEIVED transactions only
 */
@javax.inject.Singleton
class MpesaMessageParser @javax.inject.Inject constructor() {
    
    companion object {
        private const val TAG = "MpesaMessageParser"
    }
    
    // Date format used in M-Pesa messages: "dd/MM/yy, HH:mm"
    // Use Africa/Nairobi timezone (EAT, UTC+3) for M-Pesa messages
    private val dateFormat = SimpleDateFormat("dd/MM/yy, HH:mm", Locale.ENGLISH).apply {
        timeZone = TimeZone.getTimeZone("Africa/Nairobi")
    }
    
    /**
     * Parse an M-Pesa SMS message and extract transaction details
     * @param message The SMS message text
     * @return ParsedTransaction if successful, null if message cannot be parsed
     */
    fun parse(message: String): ParsedTransaction? {
        if (message.isBlank()) {
            Log.d(TAG, "parse: Empty message, returning null")
            return null
        }
        
        // Normalize message - remove extra whitespace but preserve single spaces
        val normalizedMessage = message.trim().replace(Regex("\\s+"), " ")
        
        // Log message being parsed (truncate if too long)
        val logMessage = if (normalizedMessage.length > 200) {
            normalizedMessage.take(200) + "..."
        } else {
            normalizedMessage
        }
        Log.d(TAG, "parse: Parsing message: $logMessage")
        
        // Try each transaction type pattern (only SENT and RECEIVED)
        val result = when {
            isReceivedMessage(normalizedMessage) -> {
                Log.d(TAG, "parse: Message matches RECEIVED pattern")
                parseReceived(normalizedMessage)
            }
            isSentMessage(normalizedMessage) -> {
                Log.d(TAG, "parse: Message matches SENT pattern")
                parseSent(normalizedMessage)
            }
            else -> {
                Log.d(TAG, "parse: Message does not match any known pattern")
                null
            }
        }
        
        if (result == null) {
            Log.d(TAG, "parse: Failed to parse message (returned null)")
        } else {
            Log.d(TAG, "parse: Successfully parsed transaction type: ${result.transactionType}, amount: ${result.amount}, ref: ${result.reference}")
        }
        
        return result
    }
    
    /**
     * Check if message is a money received notification
     * Pattern: Transaction reference + "Confirmed.You have received" or "Confirmed. You have received"
     * Example: "TLRLS204J6 Confirmed.You have received..."
     */
    private fun isReceivedMessage(message: String): Boolean {
        val matches = message.matches(Regex("^[A-Z0-9]+\\s+Confirmed\\.\\s*You have received.*", RegexOption.IGNORE_CASE))
        Log.d(TAG, "isReceivedMessage: Pattern match result = $matches")
        return matches
    }
    
    /**
     * Parse received money message
     * Strict pattern: {ref} Confirmed.You have received Ksh{amount} from {name} {phone} on {date} at {time}
     * Example: "TLRLS204J6 Confirmed.You have received Ksh1,000.00 from JANE  WANJIRU 0790412234 on 27/12/25 at 9:07 AM..."
     */
    private fun parseReceived(message: String): ParsedTransaction? {
        // Pattern: {ref} Confirmed.You have received Ksh{amount} from {name} {phone} on {date} at {time}
        // Handle both "Confirmed.You" and "Confirmed. You" (with or without space)
        // Date format accepts single-digit days/months: \d{1,2}/\d{1,2}/\d{2}
        val pattern = Pattern.compile(
            "^([A-Z0-9]+)\\s+Confirmed\\.\\s*You have received\\s+Ksh([\\d,]+(?:\\.[\\d]{2})?)\\s+from\\s+(.+?)\\s+(\\d{10,12})\\s+on\\s+(\\d{1,2}/\\d{1,2}/\\d{2})\\s+at\\s+(\\d{1,2}:\\d{2}\\s*(?:AM|PM))",
            Pattern.CASE_INSENSITIVE
        )
        
        val matcher = pattern.matcher(message)
        if (matcher.find()) {
            Log.d(TAG, "parseReceived: Regex match found")
            
            val reference = matcher.group(1)
            val amount = parseAmount(matcher.group(2))
            val senderName = matcher.group(3).trim().replace(Regex("\\s+"), " ")
            val phoneNumber = matcher.group(4)
            val dateStr = matcher.group(5)
            val timeStr = matcher.group(6)
            
            Log.d(TAG, "parseReceived: Extracted values - ref: $reference, amount: $amount, name: $senderName, phone: $phoneNumber, date: $dateStr, time: $timeStr")
            
            // Extract balance if present
            val balancePattern = Pattern.compile("New M-PESA balance is Ksh([\\d,]+(?:\\.[\\d]{2})?)", Pattern.CASE_INSENSITIVE)
            val balanceMatcher = balancePattern.matcher(message)
            val balance = if (balanceMatcher.find()) {
                parseAmount(balanceMatcher.group(1))
            } else {
                null
            }
            Log.d(TAG, "parseReceived: Balance extracted: $balance")
            
            val timestamp = try {
                parseTimestamp(dateStr, timeStr)
            } catch (e: Exception) {
                Log.e(TAG, "parseReceived: Failed to parse timestamp from date='$dateStr', time='$timeStr': ${e.message}", e)
                // If date/time cannot be parsed, fail to parse the transaction
                return null
            }
            
            Log.d(TAG, "parseReceived: Successfully parsed RECEIVED transaction - ref: $reference, amount: $amount, timestamp: $timestamp")
            
            return ParsedTransaction(
                transactionType = TransactionType.RECEIVED,
                amount = amount,
                fee = 0.0,
                balance = balance,
                phoneNumber = phoneNumber,
                reference = reference,
                description = "Received from $senderName",
                timestamp = timestamp,
                rawMessage = message
            )
        }
        
        Log.d(TAG, "parseReceived: No regex match found")
        return null
    }
    
    /**
     * Check if message is a money sent notification
     * Pattern: Transaction reference + "Confirmed. Ksh" + ("sent to" or "paid to")
     * Example: "TLRNB229XW Confirmed. Ksh160.00 sent to..." or "PHS75UYE1X Confirmed. Ksh640.00 paid to..."
     */
    private fun isSentMessage(message: String): Boolean {
        val matches = message.matches(Regex("^[A-Z0-9]+\\s+Confirmed\\.\\s+Ksh.*(?:sent to|paid to).*", RegexOption.IGNORE_CASE))
        Log.d(TAG, "isSentMessage: Pattern match result = $matches")
        return matches
    }
    
    /**
     * Parse sent money message
     * Handles multiple formats:
     * 1. Standard: {ref} Confirmed. Ksh{amount} sent to {name} {phone} on {date} at {time}
     * 2. With country code: {ref} Confirmed. Ksh{amount} sent to {name} +254{phone} on {date} at {time}
     * 3. For account: {ref} Confirmed. Ksh{amount} sent to {name} for account {phone} on {date} at {time}
     * 4. Paid to merchant: {ref} Confirmed. Ksh{amount} paid to {merchant} on {date} at {time}
     * 
     * Date format accepts single-digit days/months: \d{1,2}/\d{1,2}/\d{2}
     * Examples:
     * - "TLRNB229XW Confirmed. Ksh160.00 sent to DENIS MACHARIA 0113799113 on 27/12/25 at 4:17 PM"
     * - "PHS35YN6RX Confirmed. Ksh200.00 sent to OBADIAH KARABU 0729166442 on 28/8/21 at 8:07 AM"
     * - "PHR55J5IPN Confirmed. Ksh700.00 sent to NANCY KARIUKI +254727026984 on 27/8/21 at 7:29 PM"
     * - "PHS05UKZE6 Confirmed. Ksh50.00 sent to PesaPal for account 0755560627 on 28/8/21 at 12:14 AM"
     * - "PHS75UYE1X Confirmed. Ksh640.00 paid to DIGITAL SAFI ENTERPRISES. on 28/8/21 at 1:33 AM"
     */
    private fun parseSent(message: String): ParsedTransaction? {
        val reference: String
        val amount: Double
        val recipientName: String
        val phoneNumber: String?
        val dateStr: String
        val timeStr: String
        
        // Pattern 1: Standard format - sent to {name} {phone}
        // Example: "sent to OBADIAH KARABU 0729166442 on 28/8/21 at 8:07 AM"
        var pattern = Pattern.compile(
            "^([A-Z0-9]+)\\s+Confirmed\\.\\s+Ksh([\\d,]+(?:\\.[\\d]{2})?)\\s+sent to\\s+(.+?)\\s+(\\d{10,12})\\s+on\\s+(\\d{1,2}/\\d{1,2}/\\d{2})\\s+at\\s+(\\d{1,2}:\\d{2}\\s*(?:AM|PM))",
            Pattern.CASE_INSENSITIVE
        )
        var matcher = pattern.matcher(message)
        if (matcher.find()) {
            Log.d(TAG, "parseSent: Regex match found (Format 1: standard)")
            reference = matcher.group(1)
            amount = parseAmount(matcher.group(2))
            recipientName = matcher.group(3).trim().replace(Regex("\\s+"), " ")
            phoneNumber = matcher.group(4)
            dateStr = matcher.group(5)
            timeStr = matcher.group(6)
        } else {
            // Pattern 2: With country code prefix - sent to {name} +254{phone}
            // Example: "sent to NANCY KARIUKI +254727026984 on 27/8/21 at 7:29 PM"
            pattern = Pattern.compile(
                "^([A-Z0-9]+)\\s+Confirmed\\.\\s+Ksh([\\d,]+(?:\\.[\\d]{2})?)\\s+sent to\\s+(.+?)\\s+(\\+?254\\d{9}|\\+\\d{10,12})\\s+on\\s+(\\d{1,2}/\\d{1,2}/\\d{2})\\s+at\\s+(\\d{1,2}:\\d{2}\\s*(?:AM|PM))",
                Pattern.CASE_INSENSITIVE
            )
            matcher = pattern.matcher(message)
            if (matcher.find()) {
                Log.d(TAG, "parseSent: Regex match found (Format 2: with country code)")
                reference = matcher.group(1)
                amount = parseAmount(matcher.group(2))
                recipientName = matcher.group(3).trim().replace(Regex("\\s+"), " ")
                phoneNumber = matcher.group(4).replace("+", "") // Remove + prefix
                dateStr = matcher.group(5)
                timeStr = matcher.group(6)
            } else {
                // Pattern 3: For account format - sent to {name} for account {phone}
                // Example: "sent to PesaPal for account 0755560627 on 28/8/21 at 12:14 AM"
                pattern = Pattern.compile(
                    "^([A-Z0-9]+)\\s+Confirmed\\.\\s+Ksh([\\d,]+(?:\\.[\\d]{2})?)\\s+sent to\\s+(.+?)\\s+for account\\s+(\\d{10,12})\\s+on\\s+(\\d{1,2}/\\d{1,2}/\\d{2})\\s+at\\s+(\\d{1,2}:\\d{2}\\s*(?:AM|PM))",
                    Pattern.CASE_INSENSITIVE
                )
                matcher = pattern.matcher(message)
                if (matcher.find()) {
                    Log.d(TAG, "parseSent: Regex match found (Format 3: for account)")
                    reference = matcher.group(1)
                    amount = parseAmount(matcher.group(2))
                    recipientName = matcher.group(3).trim().replace(Regex("\\s+"), " ")
                    phoneNumber = matcher.group(4)
                    dateStr = matcher.group(5)
                    timeStr = matcher.group(6)
                } else {
                    // Pattern 4: Paid to merchant - paid to {merchant} (no phone number)
                    // Example: "paid to DIGITAL SAFI ENTERPRISES. on 28/8/21 at 1:33 AM"
                    pattern = Pattern.compile(
                        "^([A-Z0-9]+)\\s+Confirmed\\.\\s+Ksh([\\d,]+(?:\\.[\\d]{2})?)\\s+paid to\\s+(.+?)\\s+on\\s+(\\d{1,2}/\\d{1,2}/\\d{2})\\s+at\\s+(\\d{1,2}:\\d{2}\\s*(?:AM|PM))",
                        Pattern.CASE_INSENSITIVE
                    )
                    matcher = pattern.matcher(message)
                    if (matcher.find()) {
                        Log.d(TAG, "parseSent: Regex match found (Format 4: paid to merchant)")
                        reference = matcher.group(1)
                        amount = parseAmount(matcher.group(2))
                        recipientName = matcher.group(3).trim().replace(Regex("[.\\s]+$"), "").replace(Regex("\\s+"), " ") // Remove trailing period/whitespace
                        phoneNumber = null // No phone number for merchant payments
                        dateStr = matcher.group(4)
                        timeStr = matcher.group(5)
                    } else {
                        Log.d(TAG, "parseSent: No regex match found for any format")
                        return null
                    }
                }
            }
        }
        
        Log.d(TAG, "parseSent: Extracted values - ref: $reference, amount: $amount, name: $recipientName, phone: $phoneNumber, date: $dateStr, time: $timeStr")
        
        // Extract balance if present
        val balancePattern = Pattern.compile("New M-PESA balance is Ksh([\\d,]+(?:\\.[\\d]{2})?)", Pattern.CASE_INSENSITIVE)
        val balanceMatcher = balancePattern.matcher(message)
        val balance = if (balanceMatcher.find()) {
            parseAmount(balanceMatcher.group(1))
        } else {
            null
        }
        Log.d(TAG, "parseSent: Balance extracted: $balance")
        
        // Extract fee if present (Transaction cost, Ksh...)
        val feePattern = Pattern.compile("Transaction cost, Ksh([\\d,]+(?:\\.[\\d]{2})?)", Pattern.CASE_INSENSITIVE)
        val feeMatcher = feePattern.matcher(message)
        val fee = if (feeMatcher.find()) {
            parseAmount(feeMatcher.group(1))
        } else {
            0.0
        }
        Log.d(TAG, "parseSent: Fee extracted: $fee")
        
        val timestamp = try {
            parseTimestamp(dateStr, timeStr)
        } catch (e: Exception) {
            Log.e(TAG, "parseSent: Failed to parse timestamp from date='$dateStr', time='$timeStr': ${e.message}", e)
            // If date/time cannot be parsed, fail to parse the transaction
            return null
        }
        
        Log.d(TAG, "parseSent: Successfully parsed SENT transaction - ref: $reference, amount: $amount, fee: $fee, timestamp: $timestamp")
        
        return ParsedTransaction(
            transactionType = TransactionType.SENT,
            amount = amount,
            fee = fee,
            balance = balance,
            phoneNumber = phoneNumber,
            reference = reference,
            description = if (phoneNumber != null) "Sent to $recipientName" else "Paid to $recipientName",
            timestamp = timestamp,
            rawMessage = message
        )
    }
    
    
    
    
    
    
    /**
     * Parse amount string (removes commas and converts to Double)
     */
    private fun parseAmount(amountStr: String?): Double {
        if (amountStr == null) return 0.0
        return amountStr.replace(",", "").toDoubleOrNull() ?: 0.0
    }
    
    /**
     * Normalize date string to ensure two-digit format for days and months
     * Converts "28/8/21" to "28/08/21" for proper parsing
     */
    private fun normalizeDate(dateStr: String): String {
        val parts = dateStr.split("/")
        if (parts.size != 3) return dateStr
        
        val day = parts[0].padStart(2, '0')
        val month = parts[1].padStart(2, '0')
        val year = parts[2]
        return "$day/$month/$year"
    }
    
    /**
     * Parse timestamp from date and time strings
     * @throws IllegalArgumentException if date/time cannot be parsed
     */
    private fun parseTimestamp(dateStr: String, timeStr: String): Long {
        Log.d(TAG, "parseTimestamp: Parsing date='$dateStr', time='$timeStr'")
        
        // Normalize date to ensure two-digit days/months
        val normalizedDate = normalizeDate(dateStr)
        Log.d(TAG, "parseTimestamp: Normalized date from '$dateStr' to '$normalizedDate'")
        
        // Handle 12-hour format with AM/PM
        val time24 = convertTo24Hour(timeStr)
        val dateTimeStr = "$normalizedDate, $time24"
        Log.d(TAG, "parseTimestamp: Converted to 24-hour format: '$time24', combined string: '$dateTimeStr'")
        
        try {
            val parsedDate = dateFormat.parse(dateTimeStr)
                ?: throw IllegalArgumentException("Failed to parse date/time: $dateTimeStr")
            val timestamp = parsedDate.time
            Log.d(TAG, "parseTimestamp: Successfully parsed timestamp: $timestamp")
            return timestamp
        } catch (e: Exception) {
            Log.e(TAG, "parseTimestamp: Failed to parse dateTimeStr='$dateTimeStr' (date='$dateStr', normalized='$normalizedDate', time='$timeStr', time24='$time24'): ${e.message}", e)
            throw e
        }
    }
    
    /**
     * Convert 12-hour time format to 24-hour format
     */
    private fun convertTo24Hour(timeStr: String): String {
        val trimmed = timeStr.trim()
        val isPM = trimmed.endsWith("PM", ignoreCase = true)
        val isAM = trimmed.endsWith("AM", ignoreCase = true)
        
        if (!isPM && !isAM) return trimmed // Already 24-hour format
        
        val timeOnly = trimmed.substring(0, trimmed.length - 2).trim()
        val parts = timeOnly.split(":")
        if (parts.size != 2) return trimmed
        
        var hour = parts[0].toIntOrNull() ?: return trimmed
        val minute = parts[1].toIntOrNull() ?: return trimmed
        
        if (isPM && hour != 12) {
            hour += 12
        } else if (isAM && hour == 12) {
            hour = 0
        }
        
        return String.format("%02d:%02d", hour, minute)
    }
}
