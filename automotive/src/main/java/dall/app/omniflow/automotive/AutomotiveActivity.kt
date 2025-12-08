package dall.app.omniflow.automotive

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import dall.app.omniflow.core.model.DeviceType
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.automotive.ui.AutomotiveMainScreen
import dall.app.omniflow.automotive.ui.theme.OmniFlowAutomotiveTheme

/**
 * Activity principal para ANDROID AUTOMOTIVE OS.
 * Instancia los ViewModels desde :core usando ViewModels delegados.
 *
 * PATRÓN MVVM:
 * - View: AutomotiveMainScreen (Compose + Material3)
 * - ViewModel: ServerViewModel, LocalFileViewModel (desde :core)
 * - Model: ServerState, FileItem, etc. (desde :core)
 *
 * IMPORTANTE - PARKED APP:
 * Esta app solo funciona cuando el vehículo está ESTACIONADO.
 * El metadata distractionOptimized="false" en el Manifest indica
 * que NO es seguro usar mientras se conduce.
 */
class AutomotiveActivity : ComponentActivity() {

    // ===== INYECCIÓN DE VIEWMODELS =====
    /** ViewModel para el servidor HTTP */
    private val serverViewModel: ServerViewModel by viewModels()

    /** ViewModel para el explorador de archivos local */
    private val fileViewModel: LocalFileViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configurar ViewModel para Automotive
        serverViewModel.deviceType = DeviceType.AUTO
        serverViewModel.notificationActivityClass = AutomotiveActivity::class.java

        setContent {
            OmniFlowAutomotiveTheme {
                AutomotiveMainScreen(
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
