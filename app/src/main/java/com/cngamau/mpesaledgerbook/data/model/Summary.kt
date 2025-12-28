package com.cngamau.mpesaledgerbook.data.model

/**
 * Data class representing transaction summary statistics
 */
/**
 * Data class representing transaction summary statistics
 * Net change is calculated as: Total Received - (Total Sent + Total Fees)
 */
data class Summary(
    val totalReceived: Double = 0.0,
    val totalSent: Double = 0.0,
    val totalFees: Double = 0.0,
    val transactionCount: Int = 0,
    val netChange: Double = 0.0
) {
    companion object {
        /**
         * Create Summary with calculated net change
         */
        fun create(
            totalReceived: Double,
            totalSent: Double,
            totalFees: Double,
            transactionCount: Int
        ): Summary {
            val netChange = totalReceived - (totalSent + totalFees)
            return Summary(
                totalReceived = totalReceived,
                totalSent = totalSent,
                totalFees = totalFees,
                transactionCount = transactionCount,
                netChange = netChange
            )
        }
    }
}
