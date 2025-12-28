package com.cngamau.mpesaledgerbook

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.navigation.compose.rememberNavController
import com.cngamau.mpesaledgerbook.ui.navigation.AppNavigation
import com.cngamau.mpesaledgerbook.ui.screen.home.hasSmsPermissions
import com.cngamau.mpesaledgerbook.ui.screen.permission.PermissionScreen
import com.cngamau.mpesaledgerbook.ui.theme.MpesaLedgerBookTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Main Activity for M-Pesa Ledger Book
 * Entry point of the application
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MpesaLedgerBookTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppContent(this@MainActivity)
                }
            }
        }
    }
    
    /**
     * Main app content that checks permissions and shows appropriate screen
     */
    @Composable
    private fun AppContent(lifecycleOwner: LifecycleOwner) {
        val context = LocalContext.current
        var hasPermissions by remember { mutableStateOf(hasSmsPermissions(context)) }
        
        // Check permissions when activity resumes (e.g., after returning from settings)
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    hasPermissions = hasSmsPermissions(context)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
        
        if (hasPermissions) {
            val navController = rememberNavController()
            AppNavigation(navController = navController)
        } else {
            PermissionScreen(
                onPermissionGranted = {
                    hasPermissions = true
                }
            )
        }
    }
}
