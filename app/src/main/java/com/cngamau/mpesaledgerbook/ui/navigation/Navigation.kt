package com.cngamau.mpesaledgerbook.ui.navigation

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.cngamau.mpesaledgerbook.ui.screen.detail.TransactionDetailScreen
import com.cngamau.mpesaledgerbook.ui.screen.detail.TransactionDetailViewModel
import com.cngamau.mpesaledgerbook.ui.screen.home.HomeScreen
import com.cngamau.mpesaledgerbook.ui.screen.home.HomeViewModel
import com.cngamau.mpesaledgerbook.ui.screen.summary.SummaryScreen
import com.cngamau.mpesaledgerbook.ui.screen.summary.SummaryViewModel

/**
 * Navigation routes
 */
sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Summary : Screen("summary")
    object Detail : Screen("detail/{transactionId}") {
        fun createRoute(transactionId: Long) = "detail/$transactionId"
    }
}

/**
 * Navigation graph for the app
 */
@Composable
fun AppNavigation(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        composable(Screen.Home.route) {
            val viewModel: HomeViewModel = hiltViewModel()
            HomeScreen(
                viewModel = viewModel,
                onNavigateToSummary = {
                    navController.navigate(Screen.Summary.route)
                },
                onNavigateToDetail = { transactionId ->
                    navController.navigate(Screen.Detail.createRoute(transactionId))
                }
            )
        }
        
        composable(Screen.Summary.route) {
            val viewModel: SummaryViewModel = hiltViewModel()
            SummaryScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        
        composable(
            route = Screen.Detail.route,
            arguments = listOf(
                navArgument("transactionId") {
                    type = NavType.LongType
                }
            )
        ) { backStackEntry ->
            val viewModel: TransactionDetailViewModel = hiltViewModel()
            TransactionDetailScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
