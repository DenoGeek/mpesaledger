package com.cngamau.mpesaledgerbook.ui.screen.home

import android.content.ContentResolver
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.cngamau.mpesaledgerbook.ui.component.TransactionItem
import com.cngamau.mpesaledgerbook.ui.component.SummaryCard
import com.cngamau.mpesaledgerbook.ui.component.formatCurrency
import com.cngamau.mpesaledgerbook.ui.component.getTransactionTypeDisplayName
import java.text.SimpleDateFormat
import java.util.TimeZone
import java.util.*

/**
 * Group transactions by date (calendar day)
 * Uses Africa/Nairobi timezone (EAT, UTC+3) to match M-Pesa message times
 */
fun groupTransactionsByDate(transactions: List<com.cngamau.mpesaledgerbook.data.database.Transaction>): Map<String, List<com.cngamau.mpesaledgerbook.data.database.Transaction>> {
    val timezone = TimeZone.getTimeZone("Africa/Nairobi")
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply {
        timeZone = timezone
    }
    val displayDateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).apply {
        timeZone = timezone
    }
    
    return transactions.groupBy { transaction ->
        dateFormat.format(Date(transaction.timestamp))
    }.mapKeys { (dateKey, _) ->
        // Convert to display format
        displayDateFormat.format(dateFormat.parse(dateKey)!!)
    }
}

/**
 * Home screen displaying list of transactions
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToSummary: () -> Unit = {},
    onNavigateToDetail: (Long) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val contentResolver = remember { context.contentResolver }
    var showSearchDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("M-Pesa Ledger") },
                actions = {
                    IconButton(onClick = { showSearchDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search"
                        )
                    }
                    IconButton(onClick = { viewModel.syncSms(contentResolver) }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Sync SMS"
                        )
                    }
                    // Scroll to bottom button - only show when there are transactions
                    if (uiState.loadedTransactions.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    val itemCount = listState.layoutInfo.totalItemsCount
                                    if (itemCount > 0) {
                                        listState.animateScrollToItem(itemCount - 1)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Scroll to bottom"
                            )
                        }
                    }
                    TextButton(onClick = onNavigateToSummary) {
                        Text("Summary")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (showSearchDialog) {
            AlertDialog(
                onDismissRequest = { showSearchDialog = false },
                title = { Text("Search Transactions") },
                text = {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search by description, phone, or reference") },
                        singleLine = true
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        viewModel.search(searchQuery)
                        showSearchDialog = false
                    }) {
                        Text("Search")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        searchQuery = ""
                        viewModel.clearSearch()
                        showSearchDialog = false
                    }) {
                        Text("Clear")
                    }
                }
            )
        }
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            
            uiState.error != null -> {
                val errorMessage = uiState.error!!
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                        Button(onClick = { viewModel.refresh() }) {
                            Text("Retry")
                        }
                    }
                }
            }
            
            uiState.loadedTransactions.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "No transactions found",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Sync your SMS messages to see transactions here",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            
            else -> {
                val groupedTransactions = groupTransactionsByDate(uiState.loadedTransactions)
                
                // Transaction type categories for filter
                val transactionTypes = listOf(
                    null to "All",
                    "RECEIVED" to getTransactionTypeDisplayName("RECEIVED"),
                    "SENT" to getTransactionTypeDisplayName("SENT"),
                    "PAYBILL" to getTransactionTypeDisplayName("PAYBILL"),
                    "BUY_GOODS" to getTransactionTypeDisplayName("BUY_GOODS"),
                    "WITHDRAWAL" to getTransactionTypeDisplayName("WITHDRAWAL"),
                    "REVERSAL" to getTransactionTypeDisplayName("REVERSAL"),
                    "FEE" to getTransactionTypeDisplayName("FEE"),
                    "BALANCE_INQUIRY" to getTransactionTypeDisplayName("BALANCE_INQUIRY")
                )
                
                // Detect scroll position and load more when near bottom
                LaunchedEffect(listState, uiState.hasMore, uiState.isLoadingMore) {
                    snapshotFlow { 
                        val layoutInfo = listState.layoutInfo
                        layoutInfo.visibleItemsInfo.lastOrNull()?.index to layoutInfo.totalItemsCount
                    }
                        .collect { (lastVisibleIndex, totalItems) ->
                            // Load more when within 3 items of the end
                            if (lastVisibleIndex != null &&
                                lastVisibleIndex >= totalItems - 3 &&
                                uiState.hasMore &&
                                !uiState.isLoadingMore
                            ) {
                                viewModel.loadMoreTransactions()
                            }
                        }
                }
                
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Filter chips row
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            transactionTypes.forEach { (type, displayName) ->
                                FilterChip(
                                    selected = uiState.selectedFilterType == type,
                                    onClick = {
                                        viewModel.filterByType(type)
                                    },
                                    label = { Text(displayName) }
                                )
                            }
                        }
                    }
                    
                    if (uiState.searchQuery.isNotEmpty()) {
                        // Calculate totals for search results
                        val totalReceived = uiState.loadedTransactions
                            .filter { it.transactionType == "RECEIVED" }
                            .sumOf { it.amount }
                        val totalSent = uiState.loadedTransactions
                            .filter { it.transactionType == "SENT" }
                            .sumOf { it.amount }
                        
                        // Display totals at the top of search results
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SummaryCard(
                                    title = "Total Received",
                                    value = formatCurrency(totalReceived),
                                    modifier = Modifier.weight(1f),
                                    valueColor = MaterialTheme.colorScheme.primary
                                )
                                SummaryCard(
                                    title = "Total Sent",
                                    value = formatCurrency(totalSent),
                                    modifier = Modifier.weight(1f),
                                    valueColor = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        
                        item {
                            Text(
                                text = "Search results for: ${uiState.searchQuery}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    
                    groupedTransactions.forEach { (date, transactions) ->
                        item {
                            Text(
                                text = date,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        
                        items(transactions) { transaction ->
                            TransactionItem(
                                transaction = transaction,
                                onClick = {
                                    onNavigateToDetail(transaction.id)
                                }
                            )
                        }
                    }
                    
                    // Loading indicator at bottom when loading more with animation
                    item {
                        AnimatedVisibility(
                            visible = uiState.isLoadingMore,
                            enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                            exit = fadeOut() + slideOutVertically(targetOffsetY = { it })
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                }
            }
        }
    }
}
