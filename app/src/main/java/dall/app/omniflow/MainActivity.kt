package dall.app.omniflow

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import dall.app.omniflow.core.model.DeviceType
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.ui.auto.AutoMainScreen
import dall.app.omniflow.ui.mobile.MobileMainScreen
import dall.app.omniflow.ui.theme.OmniFlowTheme
import dall.app.omniflow.ui.tv.TvMainScreen
import dall.app.omniflow.ui.wear.WearMainScreen
import dall.app.omniflow.utils.DeviceTypeDetector

/**
 * Activity principal unificada para OmniFlow Files.
 * Detecta automáticamente el tipo de dispositivo y muestra la UI correspondiente.
 *
 * Soporta: Móvil, Android TV, Wear OS, Android Automotive
 */
class MainActivity : ComponentActivity() {

    private val viewModel: ServerViewModel by viewModels()

    // Tipo de dispositivo detectado
    private var deviceType by mutableStateOf(DeviceType.MOBILE)

    // Launcher para solicitar permisos
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Permisos manejados */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Detectar tipo de dispositivo
        deviceType = DeviceTypeDetector.detect(this)

        // Configurar ViewModel según plataforma
        viewModel.deviceType = deviceType
        viewModel.notificationActivityClass = MainActivity::class.java

        // Edge-to-edge solo para móvil
        if (deviceType == DeviceType.MOBILE) {
            enableEdgeToEdge()
        }

        // Solicitar permisos necesarios
        requestPermissions()

        setContent {
            OmniFlowApp(
                viewModel = viewModel,
                deviceType = deviceType
            )
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkNetworkStatus()
    }

    /**
     * Solicita los permisos necesarios para el funcionamiento de la app.
     */
    private fun requestPermissions() {
        val permissionsToRequest = mutableListOf<String>()

        // Permiso de notificaciones (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // Permisos de almacenamiento
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val mediaPermissions = listOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
            mediaPermissions.forEach { permission ->
                if (ContextCompat.checkSelfPermission(this, permission)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionsToRequest.add(permission)
                }
            }
        } else if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED
            ) {
                permissionsToRequest.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }

        if (permissionsToRequest.isNotEmpty()) {
            permissionLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }
}

/**
 * Composable raíz de la aplicación.
 * Muestra la UI correcta según el tipo de dispositivo.
 */
@Composable
fun OmniFlowApp(
    viewModel: ServerViewModel,
    deviceType: DeviceType
) {
    OmniFlowTheme(deviceType = deviceType) {
        when (deviceType) {
            DeviceType.MOBILE -> MobileMainScreen(viewModel = viewModel)
            DeviceType.TV -> TvMainScreen(viewModel = viewModel)
            DeviceType.WEAR -> WearMainScreen(viewModel = viewModel)
            DeviceType.AUTO -> AutoMainScreen(viewModel = viewModel)
        }
    }
}
