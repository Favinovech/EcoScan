package pe.ecoscan.app.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import pe.ecoscan.app.presentation.auth.LoginRoute
import pe.ecoscan.app.presentation.dashboard.DashboardRoute
import pe.ecoscan.app.presentation.ecopoints.MyEcoPointsRoute
import pe.ecoscan.app.presentation.history.HistoryRoute
import pe.ecoscan.app.presentation.map.MapRoute
import pe.ecoscan.app.presentation.product.ProductDetailRoute
import pe.ecoscan.app.presentation.profile.ProfileRoute
import pe.ecoscan.app.presentation.recommendations.RecommendationsRoute
import pe.ecoscan.app.presentation.redemption.RedemptionQrRoute
import pe.ecoscan.app.presentation.report_form.ReportFormRoute
import pe.ecoscan.app.presentation.rewards.RewardsRoute
import pe.ecoscan.app.presentation.scan.ScanRoute
import pe.ecoscan.app.presentation.ecobot.EcoBotRoute

private const val PRODUCT_BARCODE_ARG = "barcode"
private const val PRODUCT_DETAIL_ROUTE = "product/{$PRODUCT_BARCODE_ARG}"

fun productDetailRoute(barcode: String) = "product/$barcode"

private const val REDEMPTION_TRANSACTION_ARG = "transactionId"
private const val REDEMPTION_QR_ROUTE = "redemption_qr/{$REDEMPTION_TRANSACTION_ARG}"

fun redemptionQrRoute(transactionId: String) = "redemption_qr/$transactionId"

@Composable
fun EcoScanNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = "login",
        modifier = modifier
    ) {
        composable("login") {
            LoginRoute(
                onLoginSuccess = {
                    navController.navigate(EcoScanDestination.Scan.route) {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }
        composable(EcoScanDestination.Scan.route) {
            ScanRoute(
                onNavigateToProduct = { barcode ->
                    navController.navigate(productDetailRoute(barcode))
                }
            )
        }
        composable(
            route = PRODUCT_DETAIL_ROUTE,
            arguments = listOf(navArgument(PRODUCT_BARCODE_ARG) { type = NavType.StringType })
        ) { backStackEntry ->
            val barcode = backStackEntry.arguments?.getString(PRODUCT_BARCODE_ARG).orEmpty()
            ProductDetailRoute(
                barcode = barcode,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(EcoScanDestination.Map.route) {
            MapRoute(
                onNavigateToReport = {
                    navController.navigate("report_form")
                }
            )
        }
        composable("report_form") {
            ReportFormRoute(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("dashboard") {
            DashboardRoute(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("ecopoints") {
            MyEcoPointsRoute(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToRewards = { navController.navigate("rewards") }
            )
        }
        composable("recommendations") {
            RecommendationsRoute(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToScan = {
                    navController.navigate(EcoScanDestination.Scan.route) {
                        popUpTo(EcoScanDestination.Scan.route) { inclusive = true }
                    }
                },
                onNavigateToMyEcoPoints = {
                    navController.navigate("ecopoints")
                },
                onNavigateToProfile = {
                    navController.navigate(EcoScanDestination.Profile.route)
                }
            )
        }
        composable("rewards") {
            RewardsRoute(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToQr = { transactionId ->
                    navController.navigate(redemptionQrRoute(transactionId))
                }
            )
        }
        composable(
            route = REDEMPTION_QR_ROUTE,
            arguments = listOf(navArgument(REDEMPTION_TRANSACTION_ARG) { type = NavType.StringType })
        ) { backStackEntry ->
            val transactionId = backStackEntry.arguments?.getString(REDEMPTION_TRANSACTION_ARG).orEmpty()
            RedemptionQrRoute(
                transactionId = transactionId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(EcoScanDestination.History.route) {
            HistoryRoute(
                onNavigateToDashboard = {
                    navController.navigate("dashboard")
                },
                onNavigateToMyEcoPoints = {
                    navController.navigate("ecopoints")
                },
                onNavigateToRecommendations = {
                    navController.navigate("recommendations")
                }
            )
        }
        composable(EcoScanDestination.EcoBot.route) {
            EcoBotRoute()
        }
        composable(EcoScanDestination.Profile.route) {
            ProfileRoute(
                onSignedOut = {
                    navController.navigate("login") {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                },
                onNavigateToMyEcoPoints = {
                    navController.navigate("ecopoints")
                },
                onNavigateToRecommendations = {
                    navController.navigate("recommendations")
                }
            )
        }
    }
}