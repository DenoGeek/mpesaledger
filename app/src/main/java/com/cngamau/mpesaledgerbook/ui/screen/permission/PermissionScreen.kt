package com.cngamau.mpesaledgerbook.ui.screen.permission

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cngamau.mpesaledgerbook.ui.screen.home.PermissionDeniedDialog
import com.cngamau.mpesaledgerbook.ui.screen.home.PermissionHandler
import com.cngamau.mpesaledgerbook.ui.screen.home.hasSmsPermissions

/**
 * Screen shown when SMS permissions are not granted
 * Requests permissions and handles permission states
 */
@Composable
fun PermissionScreen(
    onPermissionGranted: () -> Unit
) {
    val context = LocalContext.current
    var showDeniedDialog by remember { mutableStateOf(false) }
    var hasCheckedPermissions by remember { mutableStateOf(false) }
    
    // Check if permissions are already granted (e.g., after returning from settings)
    // This effect runs whenever the composable is displayed
    LaunchedEffect(Unit) {
        hasCheckedPermissions = true
        if (hasSmsPermissions(context)) {
            onPermissionGranted()
        }
    }
    
    // Launcher for opening app settings
    val settingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        // Check permissions again when returning from settings
        if (hasSmsPermissions(context)) {
            onPermissionGranted()
        }
    }
    
    fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.fromParts("package", context.packageName, null)
        }
        settingsLauncher.launch(intent)
    }
    
    if (!hasCheckedPermissions) {
        // Show loading state while checking
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Icon
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "SMS Permission",
                modifier = Modifier.size(80.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Title
            Text(
                text = "SMS Permission Required",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Description
            Text(
                text = "This app needs permission to read SMS messages to automatically track your M-Pesa transactions. " +
                        "We only read messages from Safaricom (M-Pesa) and never share your data.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            // Request permissions using PermissionHandler
            PermissionHandler(
                onPermissionGranted = {
                    onPermissionGranted()
                },
                onPermissionDenied = {
                    showDeniedDialog = true
                }
            )
        }
        
        // Show dialog when permissions are denied
        if (showDeniedDialog) {
            PermissionDeniedDialog(
                onDismiss = {
                    showDeniedDialog = false
                },
                onOpenSettings = {
                    showDeniedDialog = false
                    openAppSettings()
                }
            )
        }
    }
}

