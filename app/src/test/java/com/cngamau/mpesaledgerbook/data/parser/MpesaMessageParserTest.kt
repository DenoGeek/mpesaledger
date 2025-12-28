package com.cngamau.mpesaledgerbook.data.parser

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for MpesaMessageParser
 * Tests all transaction types and edge cases
 */
class MpesaMessageParserTest {
    
    private lateinit var parser: MpesaMessageParser
    
    @Before
    fun setup() {
        parser = MpesaMessageParser()
    }
    
    @Test
    fun `test parse received money with name`() {
        val message = "MPESA You have received Ksh500.00 from JOHN DOE 254712345678 on 15/12/23 at 10:30 AM New M-PESA balance is Ksh1,500.00"
        val result = parser.parse(message)
        
        assertNotNull("Should parse received message", result)
        assertEquals(TransactionType.RECEIVED, result?.transactionType)
        assertEquals(500.0, result?.amount, 0.01)
        assertEquals(0.0, result?.fee, 0.01)
        assertEquals(1500.0, result?.balance, 0.01)
        assertEquals("254712345678", result?.phoneNumber)
        assertTrue(result?.description?.contains("JOHN DOE") == true)
    }
    
    @Test
    fun `test parse received money without name`() {
        val message = "MPESA You have received Ksh750.00 from 254711122233 on 24/12/23 at 8:15 AM New M-PESA balance is Ksh4,873.00"
        val result = parser.parse(message)
        
        assertNotNull("Should parse received message", result)
        assertEquals(TransactionType.RECEIVED, result?.transactionType)
        assertEquals(750.0, result?.amount, 0.01)
        assertEquals("254711122233", result?.phoneNumber)
    }
    
    @Test
    fun `test parse sent money with name`() {
        val message = "MPESA Confirmed. You sent Ksh1,000.00 to JANE SMITH 254798765432 on 16/12/23 at 2:15 PM New M-PESA balance is Ksh500.00. Transaction cost, Ksh0.00"
        val result = parser.parse(message)
        
        assertNotNull("Should parse sent message", result)
        assertEquals(TransactionType.SENT, result?.transactionType)
        assertEquals(1000.0, result?.amount, 0.01)
        assertEquals(0.0, result?.fee, 0.01)
        assertEquals(500.0, result?.balance, 0.01)
        assertEquals("254798765432", result?.phoneNumber)
    }
    
    @Test
    fun `test parse sent money with fee`() {
        val message = "MPESA Confirmed. You sent Ksh500.00 to 254799988877 on 25/12/23 at 9:30 AM New M-PESA balance is Ksh4,673.00. Transaction cost, Ksh27.00"
        val result = parser.parse(message)
        
        assertNotNull("Should parse sent message with fee", result)
        assertEquals(TransactionType.SENT, result?.transactionType)
        assertEquals(500.0, result?.amount, 0.01)
        assertEquals(27.0, result?.fee, 0.01)
    }
    
    @Test
    fun `test parse paybill payment`() {
        val message = "MPESA Confirmed. You paid Ksh2,500.00 to PAYBILL 123456 Account 789 on 17/12/23 at 9:00 AM New M-PESA balance is Ksh3,000.00. Transaction cost, Ksh0.00"
        val result = parser.parse(message)
        
        assertNotNull("Should parse paybill message", result)
        assertEquals(TransactionType.PAYBILL, result?.transactionType)
        assertEquals(2500.0, result?.amount, 0.01)
        assertEquals("123456", result?.phoneNumber)
        assertEquals("789", result?.reference)
    }
    
    @Test
    fun `test parse buy goods payment`() {
        val message = "MPESA Confirmed. You paid Ksh350.00 to BUY GOODS 987654 SUPERMARKET on 18/12/23 at 11:45 AM New M-PESA balance is Ksh2,650.00. Transaction cost, Ksh0.00"
        val result = parser.parse(message)
        
        assertNotNull("Should parse buy goods message", result)
        assertEquals(TransactionType.BUY_GOODS, result?.transactionType)
        assertEquals(350.0, result?.amount, 0.01)
        assertEquals("987654", result?.phoneNumber)
        assertTrue(result?.description?.contains("SUPERMARKET") == true)
    }
    
    @Test
    fun `test parse withdrawal from agent`() {
        val message = "MPESA You have withdrawn Ksh1,000.00 from Agent 123456 on 19/12/23 at 3:30 PM New M-PESA balance is Ksh1,650.00. Transaction cost, Ksh27.00"
        val result = parser.parse(message)
        
        assertNotNull("Should parse withdrawal message", result)
        assertEquals(TransactionType.WITHDRAWAL, result?.transactionType)
        assertEquals(1000.0, result?.amount, 0.01)
        assertEquals(27.0, result?.fee, 0.01)
        assertEquals("123456", result?.phoneNumber)
    }
    
    @Test
    fun `test parse withdrawal from ATM`() {
        val message = "MPESA You have withdrawn Ksh2,000.00 from ATM 789012 on 20/12/23 at 4:20 PM New M-PESA balance is Ksh3,650.00. Transaction cost, Ksh27.00"
        val result = parser.parse(message)
        
        assertNotNull("Should parse ATM withdrawal message", result)
        assertEquals(TransactionType.WITHDRAWAL, result?.transactionType)
        assertEquals(2000.0, result?.amount, 0.01)
    }
    
    @Test
    fun `test parse reversal`() {
        val message = "MPESA Transaction reversed. Ksh500.00 has been credited to your account on 21/12/23 at 5:00 PM New M-PESA balance is Ksh4,150.00"
        val result = parser.parse(message)
        
        assertNotNull("Should parse reversal message", result)
        assertEquals(TransactionType.REVERSAL, result?.transactionType)
        assertEquals(500.0, result?.amount, 0.01)
    }
    
    @Test
    fun `test parse fee deduction`() {
        val message = "MPESA A fee of Ksh27.00 has been deducted from your account on 22/12/23 at 6:00 PM New M-PESA balance is Ksh4,123.00"
        val result = parser.parse(message)
        
        assertNotNull("Should parse fee message", result)
        assertEquals(TransactionType.FEE, result?.transactionType)
        assertEquals(27.0, result?.fee, 0.01)
    }
    
    @Test
    fun `test parse balance inquiry`() {
        val message = "MPESA Your M-PESA balance is Ksh4,123.00 on 23/12/23 at 7:00 PM"
        val result = parser.parse(message)
        
        assertNotNull("Should parse balance inquiry", result)
        assertEquals(TransactionType.BALANCE_INQUIRY, result?.transactionType)
        assertEquals(4123.0, result?.balance, 0.01)
    }
    
    @Test
    fun `test parse large amounts with commas`() {
        val message = "MPESA You have received Ksh50,000.00 from COMPANY LTD 254700000000 on 26/12/23 at 10:00 AM New M-PESA balance is Ksh54,673.00"
        val result = parser.parse(message)
        
        assertNotNull("Should parse large amounts", result)
        assertEquals(50000.0, result?.amount, 0.01)
        assertEquals(54673.0, result?.balance, 0.01)
    }
    
    @Test
    fun `test parse small amounts with decimals`() {
        val message = "MPESA You have received Ksh10.50 from TEST USER 254712345678 on 29/12/23 at 4:00 PM New M-PESA balance is Ksh53,033.50"
        val result = parser.parse(message)
        
        assertNotNull("Should parse small amounts", result)
        assertEquals(10.50, result?.amount, 0.01)
        assertEquals(53033.50, result?.balance, 0.01)
    }
    
    @Test
    fun `test parse empty message returns null`() {
        val result = parser.parse("")
        assertNull("Empty message should return null", result)
    }
    
    @Test
    fun `test parse invalid message returns null`() {
        val result = parser.parse("This is not an M-Pesa message")
        assertNull("Invalid message should return null", result)
    }
    
    @Test
    fun `test parse message without balance`() {
        val message = "MPESA You have received Ksh500.00 from JOHN DOE 254712345678 on 15/12/23 at 10:30 AM"
        val result = parser.parse(message)
        
        assertNotNull("Should parse message without balance", result)
        assertEquals(TransactionType.RECEIVED, result?.transactionType)
        assertNull("Balance should be null", result?.balance)
    }
    
    @Test
    fun `test parse message without fee`() {
        val message = "MPESA Confirmed. You sent Ksh500.00 to 254799988877 on 25/12/23 at 9:30 AM New M-PESA balance is Ksh4,673.00"
        val result = parser.parse(message)
        
        assertNotNull("Should parse message without fee", result)
        assertEquals(0.0, result?.fee, 0.01)
    }
}
