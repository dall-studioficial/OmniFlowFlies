package dall.app.omniflow.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import dall.app.omniflow.core.model.DeviceType
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.tv.ui.TvMainScreen
import dall.app.omniflow.tv.ui.theme.OmniFlowTvTheme

/**
 * Activity principal para ANDROID TV.
 * Instancia los ViewModels desde :core usando ViewModels delegados.
 *
 * PATRÓN MVVM:
 * - View: TvMainScreen (Compose for TV)
 * - ViewModel: ServerViewModel, LocalFileViewModel (desde :core)
 * - Model: ServerState, FileItem, etc. (desde :core)
 *
 * NOTA: En TV no se necesitan permisos de almacenamiento complejos
 * porque generalmente tienen acceso más permisivo.
 */
class TvActivity : ComponentActivity() {

    // ===== INYECCIÓN DE VIEWMODELS =====
    /** ViewModel para el servidor HTTP */
    private val serverViewModel: ServerViewModel by viewModels()

    /** ViewModel para el explorador de archivos local */
    private val fileViewModel: LocalFileViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configurar ViewModel para TV
        serverViewModel.deviceType = DeviceType.TV
        serverViewModel.notificationActivityClass = TvActivity::class.java

        setContent {
            OmniFlowTvTheme {
                TvMainScreen(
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
