package dall.app.omniflow.automotive

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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

    private var hasPermissionState by mutableStateOf(false)

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        hasPermissionState = isGranted
        if (isGranted) {
            fileViewModel.refresh()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configurar ViewModel para Automotive
        serverViewModel.deviceType = DeviceType.AUTO
        serverViewModel.notificationActivityClass = AutomotiveActivity::class.java

        hasPermissionState = checkStoragePermission()

        setContent {
            OmniFlowAutomotiveTheme {
                if (hasPermissionState) {
                    AutomotiveMainScreen(
                        serverViewModel = serverViewModel,
                        fileViewModel = fileViewModel
                    )
                } else {
                    PermissionRequestView {
                        requestStoragePermission()
                    }
                }
            }
        }
    }

    private fun checkStoragePermission(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestStoragePermission() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        requestPermissionLauncher.launch(permission)
    }

    @Composable
    private fun PermissionRequestView(onRequest: () -> Unit) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "Se requiere acceso a archivos para funcionar", modifier = Modifier.padding(16.dp))
                Button(onClick = onRequest) {
                    Text("Conceder Permiso")
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        serverViewModel.checkNetworkStatus()
        fileViewModel.refresh()
    }
}
