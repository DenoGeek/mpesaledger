package com.cngamau.mpesaledgerbook.data.sms

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.Telephony

/**
 * Utility class for reading SMS messages from device
 */
class SmsReader(private val contentResolver: ContentResolver) {
    
    /**
     * M-Pesa SMS sender addresses (common variations)
     */
    private val mpesaSenders = setOf(
        "MPESA",
        "MPesa",
        "M-PESA",
        "Mpesa",
    )
    
    /**
     * Read all M-Pesa SMS messages from inbox
     * @return List of SMS message bodies
     */
    fun readMpesaMessages(): List<String> {
        val messages = mutableListOf<String>()
        
        val uri = Uri.parse("content://sms/inbox")
        val cursor: Cursor? = contentResolver.query(
            uri,
            arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
            null,
            null,
            "${Telephony.Sms.DATE} DESC"
        )
        
        cursor?.use {
            val addressIndex = it.getColumnIndex(Telephony.Sms.ADDRESS)
            val bodyIndex = it.getColumnIndex(Telephony.Sms.BODY)
            
            while (it.moveToNext()) {
                val address = it.getString(addressIndex)
                val body = it.getString(bodyIndex)
                
                // Check if message is from M-Pesa
                if (isMpesaMessage(address, body)) {
                    messages.add(body)
                }
            }
        }
        
        return messages
    }
    
    /**
     * Check if SMS message is from M-Pesa
     * Checks both sender address and message content
     */
    private fun isMpesaMessage(address: String?, body: String?): Boolean {
        if (body == null) return false
        
        // Check sender address
        val addressUpper = address?.uppercase() ?: ""
        if (mpesaSenders.any { addressUpper.contains(it) }) {
            return true
        }
        
        // Check message content for M-Pesa keywords
        val bodyUpper = body.uppercase()
        return bodyUpper.contains("MPESA") ||
               bodyUpper.contains("M-PESA") ||
               bodyUpper.contains("You have received") ||
               bodyUpper.contains("You sent") ||
               bodyUpper.contains("You paid") ||
               bodyUpper.contains("You have withdrawn") ||
               bodyUpper.contains("New M-PESA balance")
    }
    
    /**
     * Get count of M-Pesa messages
     */
    fun getMpesaMessageCount(): Int {
        val uri = Uri.parse("content://sms/inbox")
        val cursor: Cursor? = contentResolver.query(
            uri,
            arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY),
            null,
            null,
            null
        )
        
        var count = 0
        cursor?.use {
            val addressIndex = it.getColumnIndex(Telephony.Sms.ADDRESS)
            val bodyIndex = it.getColumnIndex(Telephony.Sms.BODY)
            
            while (it.moveToNext()) {
                val address = it.getString(addressIndex)
                val body = it.getString(bodyIndex)
                
                if (isMpesaMessage(address, body)) {
                    count++
                }
            }
        }
        
        return count
    }
}
