package pe.ecoscan.app.presentation.navigation

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

// initialDeepLinkRoute (HU13 criterio 5): ruta a la que navegar una sola vez al abrir la app
// desde una notificación (ver MainActivity y NotificationPoster).
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EcoScanApp(initialDeepLinkRoute: String? = null) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(initialDeepLinkRoute) {
        if (initialDeepLinkRoute != null) {
            navController.navigate(initialDeepLinkRoute)
        }
    }

    val shouldShowBottomBar = currentRoute in listOf(
        EcoScanDestination.Scan.route,
        EcoScanDestination.Map.route,
        EcoScanDestination.History.route,
        EcoScanDestination.EcoBot.route,
        EcoScanDestination.Profile.route
    )

    // Con el teclado abierto (por ejemplo, en el chat de EcoBot) se oculta la barra inferior
    // para que el cuadro de texto quede justo encima del teclado.
    val isKeyboardVisible = WindowInsets.isImeVisible

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (shouldShowBottomBar && !isKeyboardVisible) {
                EcoScanBottomBar(
                    currentRoute = currentRoute,
                    onDestinationSelected = { destination ->
                        navController.navigate(destination.route) {
                            popUpTo(EcoScanDestination.Scan.route) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        EcoScanNavHost(
            navController = navController,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        )
    }
}