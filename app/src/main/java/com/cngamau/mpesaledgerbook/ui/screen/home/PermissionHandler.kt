package com.cngamau.mpesaledgerbook.ui.screen.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/**
 * Required SMS permissions for the app
 */
val REQUIRED_SMS_PERMISSIONS = arrayOf(
    Manifest.permission.READ_SMS,
    Manifest.permission.RECEIVE_SMS
)

/**
 * Check if all required SMS permissions are granted
 * Non-composable version that takes a Context parameter
 */
fun hasSmsPermissions(context: android.content.Context): Boolean {
    return REQUIRED_SMS_PERMISSIONS.all { permission ->
        ContextCompat.checkSelfPermission(
            context,
            permission
        ) == PackageManager.PERMISSION_GRANTED
    }
}

/**
 * Check if all required SMS permissions are granted
 * Composable version that uses LocalContext
 */
@Composable
fun hasSmsPermissions(): Boolean {
    val context = LocalContext.current
    return hasSmsPermissions(context)
}

/**
 * Composable for handling SMS permission requests (multiple permissions)
 */
@Composable
fun PermissionHandler(
    onPermissionGranted: () -> Unit,
    onPermissionDenied: () -> Unit
) {
    val context = LocalContext.current
    
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.all { it.value }
        if (allGranted) {
            onPermissionGranted()
        } else {
            onPermissionDenied()
        }
    }
    
    val hasPermission = hasSmsPermissions()
    
    // If permissions are already granted, call the callback
    if (hasPermission) {
        LaunchedEffect(Unit) {
            onPermissionGranted()
        }
    } else {
        // Use LaunchedEffect to ensure launcher is initialized before launching
        LaunchedEffect(Unit) {
            permissionLauncher.launch(REQUIRED_SMS_PERMISSIONS)
        }
    }
}

/**
 * Composable for showing permission denied dialog
 */
@Composable
fun PermissionDeniedDialog(
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("SMS Permission Required") },
        text = {
            Text(
                "This app needs SMS permission to read M-Pesa messages. " +
                "Please grant the permission in app settings."
            )
        },
        confirmButton = {
            Button(onClick = onOpenSettings) {
                Text("Open Settings")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
