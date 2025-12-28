package com.cngamau.mpesaledgerbook.ui.screen.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import kotlinx.coroutines.launch
import com.cngamau.mpesaledgerbook.ui.component.formatCurrency
import com.cngamau.mpesaledgerbook.ui.component.formatDate
import com.cngamau.mpesaledgerbook.ui.component.getTransactionTypeDisplayName
import com.cngamau.mpesaledgerbook.ui.component.formatTransactionDisplay
import com.cngamau.mpesaledgerbook.ui.component.extractNameFromDescription

/**
 * Transaction Detail screen displaying full transaction information
 * and original SMS message in an expandable section
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailScreen(
    viewModel: TransactionDetailViewModel,
    onNavigateBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Transaction Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        }
    ) { paddingValues ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            
            uiState.error != null -> {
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
                            text = uiState.error ?: "Unknown error",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                        Button(onClick = { viewModel.refresh() }) {
                            Text("Retry")
                        }
                    }
                }
            }
            
            uiState.transaction != null -> {
                val transaction = uiState.transaction!!
                var isMessageExpanded by remember { mutableStateOf(false) }
                var notesText by remember { mutableStateOf("") }
                
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Transaction Type and Amount Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (transaction.transactionType == "RECEIVED" || transaction.transactionType == "SENT") {
                                val name = extractNameFromDescription(transaction.description, transaction.transactionType)
                                    ?: transaction.phoneNumber
                                    ?: "Unknown"
                                
                                val statementText = when (transaction.transactionType) {
                                    "RECEIVED" -> "Received from $name"
                                    "SENT" -> "Sent to $name"
                                    else -> getTransactionTypeDisplayName(transaction.transactionType)
                                }
                                
                                // Format amount with "Ksh." prefix
                                val amountText = "Ksh. ${String.format(java.util.Locale.US, "%,.2f", transaction.amount)}"
                                
                                Text(
                                    text = statementText,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = when (transaction.transactionType) {
                                        "RECEIVED", "REVERSAL" -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = amountText,
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when (transaction.transactionType) {
                                        "RECEIVED", "REVERSAL" -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            } else {
                                Text(
                                    text = getTransactionTypeDisplayName(transaction.transactionType),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = formatCurrency(transaction.amount),
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when (transaction.transactionType) {
                                        "RECEIVED", "REVERSAL" -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                    
                    // Transaction Details Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Transaction Details",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            
                            Divider()
                            
                            DetailRow(
                                label = "Date & Time",
                                value = formatDate(transaction.timestamp)
                            )
                            
                            transaction.description?.let { description ->
                                DetailRow(
                                    label = "Description",
                                    value = description
                                )
                            }
                            
                            transaction.phoneNumber?.let { phone ->
                                DetailRow(
                                    label = "Phone Number",
                                    value = phone
                                )
                            }
                            
                            transaction.reference?.let { reference ->
                                DetailRow(
                                    label = "Reference",
                                    value = reference
                                )
                            }
                            
                            if (transaction.fee > 0) {
                                DetailRow(
                                    label = "Fee",
                                    value = formatCurrency(transaction.fee),
                                    valueColor = MaterialTheme.colorScheme.error
                                )
                            }
                            
                            transaction.balance?.let { balance ->
                                DetailRow(
                                    label = "Balance",
                                    value = formatCurrency(balance)
                                )
                            }
                        }
                    }
                    
                    // Purpose for this transaction Card (Display saved purpose)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Purpose for this transaction",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            
                            Divider()
                            
                            if (!transaction.notes.isNullOrBlank()) {
                                Text(
                                    text = formatSentenceCase(transaction.notes ?: ""),
                                    modifier = Modifier.fillMaxWidth(),
                                    fontSize = 14.sp,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            } else {
                                Text(
                                    text = "No purpose added yet",
                                    modifier = Modifier.fillMaxWidth(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    
                    // Add or Edit Purpose Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Add or Edit Purpose",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            
                            Divider()
                            
                            OutlinedTextField(
                                value = notesText,
                                onValueChange = { notesText = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Enter the purpose for this transaction") },
                                placeholder = { Text("Enter the purpose for this transaction...") },
                                maxLines = 5,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        viewModel.saveNotes(notesText)
                                        notesText = "" // Clear the field after saving
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Purpose saved")
                                        }
                                    }
                                )
                            )
                            
                            Button(
                                onClick = {
                                    viewModel.saveNotes(notesText)
                                    notesText = "" // Clear the field after saving
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Purpose saved")
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Save Purpose")
                            }
                        }
                    }
                    
                    // Original Message Card (Expandable)
                    if (!transaction.rawMessage.isNullOrBlank()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Header with copy and expand/collapse buttons
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Original Message",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                val clip = ClipData.newPlainText("Message", transaction.rawMessage ?: "")
                                                clipboard.setPrimaryClip(clip)
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Message copied to clipboard")
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Copy message"
                                            )
                                        }
                                        IconButton(onClick = { isMessageExpanded = !isMessageExpanded }) {
                                            Icon(
                                                imageVector = if (isMessageExpanded) {
                                                    Icons.Default.KeyboardArrowUp
                                                } else {
                                                    Icons.Default.KeyboardArrowDown
                                                },
                                                contentDescription = if (isMessageExpanded) {
                                                    "Collapse"
                                                } else {
                                                    "Expand"
                                                }
                                            )
                                        }
                                    }
                                }
                                
                                // Expandable content
                                AnimatedVisibility(
                                    visible = isMessageExpanded,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .padding(bottom = 16.dp)
                                    ) {
                                        Divider()
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = transaction.rawMessage ?: "",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Helper composable for displaying a detail row (label: value)
 */
@Composable
private fun DetailRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = valueColor,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Format text to sentence case
 * Capitalizes the first letter and ensures proper sentence formatting
 */
private fun formatSentenceCase(text: String): String {
    if (text.isBlank()) return text
    
    // Trim and capitalize first letter, lowercase the rest
    val trimmed = text.trim()
    
    // Capitalize first letter and lowercase the rest
    val firstChar = trimmed.first().uppercaseChar()
    val rest = trimmed.substring(1).lowercase()
    
    return firstChar + rest
}
