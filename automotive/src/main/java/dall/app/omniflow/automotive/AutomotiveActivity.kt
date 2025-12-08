package dall.app.omniflow.automotive

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import dall.app.omniflow.core.model.DeviceType
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.automotive.ui.AutomotiveMainScreen
import dall.app.omniflow.automotive.ui.theme.OmniFlowAutomotiveTheme

/**
 * Activity principal para ANDROID AUTOMOTIVE OS.
 * Instancia el ServerViewModel desde :core usando ViewModels delegados.
 *
 * PATRÓN MVVM:
 * - View: AutomotiveMainScreen (Compose + Material3)
 * - ViewModel: ServerViewModel (desde :core)
 * - Model: ServerState, FileItem, etc. (desde :core)
 *
 * IMPORTANTE - PARKED APP:
 * Esta app solo funciona cuando el vehículo está ESTACIONADO.
 * El metadata distractionOptimized="false" en el Manifest indica
 * que NO es seguro usar mientras se conduce.
 *
 * La UI de Automotive es similar a la de TV:
 * - Elementos grandes y legibles
 * - Colores de alto contraste
 * - Diseñada para verse bien en pantallas de coches
 */
class AutomotiveActivity : ComponentActivity() {

    // ===== INYECCIÓN DEL VIEWMODEL =====
    // El ViewModel vive en :core pero se instancia aquí
    private val viewModel: ServerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configurar ViewModel para Automotive
        viewModel.deviceType = DeviceType.AUTO
        viewModel.notificationActivityClass = AutomotiveActivity::class.java

        setContent {
            OmniFlowAutomotiveTheme {
                AutomotiveMainScreen(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkNetworkStatus()
    }
}
