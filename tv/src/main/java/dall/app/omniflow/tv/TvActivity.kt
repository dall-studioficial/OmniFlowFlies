package dall.app.omniflow.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import dall.app.omniflow.core.model.DeviceType
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.tv.ui.TvMainScreen
import dall.app.omniflow.tv.ui.theme.OmniFlowTvTheme

/**
 * Activity principal para ANDROID TV.
 * Instancia el ServerViewModel desde :core usando ViewModels delegados.
 *
 * PATRÓN MVVM:
 * - View: TvMainScreen (Compose for TV)
 * - ViewModel: ServerViewModel (desde :core)
 * - Model: ServerState, FileItem, etc. (desde :core)
 *
 * NOTA: En TV no se necesitan permisos de almacenamiento complejos
 * porque generalmente tienen acceso más permisivo.
 */
class TvActivity : ComponentActivity() {

    // ===== INYECCIÓN DEL VIEWMODEL =====
    // El ViewModel vive en :core pero se instancia aquí
    private val viewModel: ServerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configurar ViewModel para TV
        viewModel.deviceType = DeviceType.TV
        viewModel.notificationActivityClass = TvActivity::class.java

        setContent {
            OmniFlowTvTheme {
                TvMainScreen(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkNetworkStatus()
    }
}
