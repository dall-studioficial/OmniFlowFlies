package dall.app.omniflow.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import dall.app.omniflow.core.model.DeviceType
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.wear.ui.WearMainScreen
import dall.app.omniflow.wear.ui.theme.OmniFlowWearTheme

/**
 * Activity principal para WEAR OS.
 * Instancia el ServerViewModel desde :core usando ViewModels delegados.
 *
 * PATRÓN MVVM:
 * - View: WearMainScreen (Wear Compose)
 * - ViewModel: ServerViewModel (desde :core)
 * - Model: ServerState, FileItem, etc. (desde :core)
 *
 * NOTA: La UI de Wear es ultra minimalista debido al tamaño de pantalla.
 * Solo muestra un botón toggle gigante para iniciar/detener el servidor.
 */
class WearActivity : ComponentActivity() {

    // ===== INYECCIÓN DEL VIEWMODEL =====
    // El ViewModel vive en :core pero se instancia aquí
    private val viewModel: ServerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configurar ViewModel para Wear OS
        viewModel.deviceType = DeviceType.WEAR
        viewModel.notificationActivityClass = WearActivity::class.java

        setContent {
            OmniFlowWearTheme {
                WearMainScreen(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkNetworkStatus()
    }
}
