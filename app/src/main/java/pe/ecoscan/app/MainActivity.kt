package pe.ecoscan.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import pe.ecoscan.app.core.designsystem.theme.EcoScanTheme
import pe.ecoscan.app.data.notification.NotificationPoster
import pe.ecoscan.app.presentation.navigation.EcoScanApp

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // HU13 criterio 5: si se abrió al tocar una alerta de hábitos, navega directo a
        // «Recomendaciones» en vez de quedarse en la pantalla inicial.
        val initialDeepLinkRoute = intent?.getStringExtra(NotificationPoster.EXTRA_NAVIGATE_TO)
        setContent {
            EcoScanTheme {
                EcoScanApp(initialDeepLinkRoute = initialDeepLinkRoute)
            }
        }
    }
}
