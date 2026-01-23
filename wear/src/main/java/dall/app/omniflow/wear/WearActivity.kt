package dall.app.omniflow.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.wear.ui.WearMainScreen
import dall.app.omniflow.wear.ui.theme.OmniFlowWearTheme

/**
 * Activity principal para WEAR OS.
 * Instancia los ViewModels desde :core usando ViewModels delegados.
 *
 * PATRÓN MVVM:
 * - View: WearMainScreen (Wear Compose)
 * - ViewModel: LocalFileViewModel (desde :core)
 * - Model: FileItem, etc. (desde :core)
 *
 * NOTA: La UI de Wear es ultra minimalista debido al tamaño de pantalla.
 */
class WearActivity : ComponentActivity() {

    // ===== INYECCIÓN DE VIEWMODELS =====
    /** ViewModel para el explorador de archivos local */
    private val fileViewModel: LocalFileViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            OmniFlowWearTheme {
                WearMainScreen(
                    fileViewModel = fileViewModel
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        fileViewModel.refresh()
    }
}
