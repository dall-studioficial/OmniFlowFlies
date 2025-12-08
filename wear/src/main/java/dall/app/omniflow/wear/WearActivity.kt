package dall.app.omniflow.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import dall.app.omniflow.core.model.DeviceType
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.wear.ui.WearMainScreen
import dall.app.omniflow.wear.ui.theme.OmniFlowWearTheme

/**
 * Activity principal para WEAR OS.
 * Instancia los ViewModels desde :core usando ViewModels delegados.
 *
 * PATRÓN MVVM:
 * - View: WearMainScreen (Wear Compose)
 * - ViewModel: ServerViewModel, LocalFileViewModel (desde :core)
 * - Model: ServerState, FileItem, etc. (desde :core)
 *
 * NOTA: La UI de Wear es ultra minimalista debido al tamaño de pantalla.
 */
class WearActivity : ComponentActivity() {

    // ===== INYECCIÓN DE VIEWMODELS =====
    /** ViewModel para el servidor HTTP */
    private val serverViewModel: ServerViewModel by viewModels()

    /** ViewModel para el explorador de archivos local */
    private val fileViewModel: LocalFileViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configurar ViewModel para Wear OS
        serverViewModel.deviceType = DeviceType.WEAR
        serverViewModel.notificationActivityClass = WearActivity::class.java

        setContent {
            OmniFlowWearTheme {
                WearMainScreen(
                    serverViewModel = serverViewModel,
                    fileViewModel = fileViewModel
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        serverViewModel.checkNetworkStatus()
        fileViewModel.refresh()
    }
}
