package com.cngamau.mpesaledgerbook.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cngamau.mpesaledgerbook.data.database.Transaction
import com.patrykandpatrick.vico.compose.axis.horizontal.bottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.startAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.line.lineChart
import com.patrykandpatrick.vico.compose.chart.line.lineSpec
import com.patrykandpatrick.vico.core.entry.entryModelOf
import java.text.SimpleDateFormat
import java.util.*

/**
 * Group transactions by day for chart display
 */
fun groupTransactionsByDay(transactions: List<Transaction>): Map<String, Double> {
    val dateFormat = SimpleDateFormat("MMM dd", Locale.getDefault())
    val calendar = Calendar.getInstance()
    
    return transactions
        .groupBy { transaction ->
            calendar.timeInMillis = transaction.timestamp
            dateFormat.format(calendar.time)
        }
        .mapValues { (_, transactions) ->
            transactions.sumOf { it.amount }
        }
}

/**
 * Composable for displaying transaction chart
 * Shows daily transaction amounts over time
 */
@Composable
fun TransactionChart(
    transactions: List<Transaction>,
    modifier: Modifier = Modifier,
    title: String = "Daily Transactions"
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            if (transactions.isEmpty()) {
                Text(
                    text = "No data to display",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val dailyData = groupTransactionsByDay(transactions)
                val entries = dailyData.values.map { it.toFloat() }
                val labels = dailyData.keys.toList()
                
                Chart(
                    chart = lineChart(
                        lines = listOf(
                            lineSpec(
                                lineColor = MaterialTheme.colorScheme.primary,
                                lineThickness = 4.dp
                            )
                        )
                    ),
                    model = entryModelOf(*entries.toTypedArray()),
                    startAxis = startAxis(),
                    bottomAxis = bottomAxis()
                )
            }
        }
    }
}
