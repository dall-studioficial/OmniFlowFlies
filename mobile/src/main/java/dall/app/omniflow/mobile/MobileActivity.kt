package dall.app.omniflow.mobile

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import dall.app.omniflow.core.model.DeviceType
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.mobile.ui.MobileMainScreen
import dall.app.omniflow.mobile.ui.PermissionRequestScreen
import dall.app.omniflow.mobile.ui.theme.OmniFlowMobileTheme

/**
 * Activity principal para la versión MOBILE (teléfonos y tablets).
 * Instancia los ViewModels desde :core usando ViewModels delegados.
 *
 * PATRÓN MVVM:
 * - View: MobileMainScreen (Compose)
 * - ViewModel: ServerViewModel, LocalFileViewModel (desde :core)
 * - Model: ServerState, FileItem, etc. (desde :core)
 */
class MobileActivity : ComponentActivity() {

    // ===== INYECCIÓN DE VIEWMODELS =====
    // Los ViewModels viven en :core pero se instancian aquí usando el delegado by viewModels()
    // Esto funciona porque extienden AndroidViewModel

    /** ViewModel para el servidor HTTP */
    private val serverViewModel: ServerViewModel by viewModels()

    /** ViewModel para el explorador de archivos local */
    private val fileViewModel: LocalFileViewModel by viewModels()

    // Estado de permisos (solo relevante para mobile)
    private var hasStoragePermission by mutableStateOf(false)

    // Launcher para permisos runtime
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val anyGranted = results.values.any { it }
        if (anyGranted) {
            checkStoragePermission()
        }
    }

    // Launcher para MANAGE_EXTERNAL_STORAGE (Android 11+)
    private val manageStorageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        checkStoragePermission()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configurar ViewModel del servidor para esta plataforma
        serverViewModel.deviceType = DeviceType.MOBILE
        serverViewModel.notificationActivityClass = MobileActivity::class.java

        enableEdgeToEdge()
        checkStoragePermission()
        requestPermissions()

        setContent {
            OmniFlowMobileTheme {
                if (!hasStoragePermission) {
                    PermissionRequestScreen(
                        onRequestPermission = { requestAllFilesAccess() }
                    )
                } else {
                    MobileMainScreen(
                        serverViewModel = serverViewModel,
                        fileViewModel = fileViewModel
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        checkStoragePermission()
        serverViewModel.checkNetworkStatus()

        // Refrescar el explorador de archivos si hay permisos
        if (hasStoragePermission) {
            fileViewModel.refresh()
        }
    }

    /**
     * Verifica el permiso de almacenamiento para Android 11+
     */
    private fun checkStoragePermission() {
        hasStoragePermission = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                Environment.isExternalStorageManager()
            }

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) ==
                        PackageManager.PERMISSION_GRANTED
            }

            else -> {
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.READ_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
    }

    /**
     * Solicita permisos según la versión de Android
     */
    private fun requestPermissions() {
        val permissionsToRequest = mutableListOf<String>()

        // Notificaciones (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }

            // Permisos de media
            listOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            ).forEach { permission ->
                if (ContextCompat.checkSelfPermission(
                        this,
                        permission
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionsToRequest.add(permission)
                }
            }
        } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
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

    /**
     * Solicita acceso a todos los archivos (Android 11+)
     */
    private fun requestAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:$packageName")
                }
                manageStorageLauncher.launch(intent)
            } catch (e: Exception) {
                try {
                    val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                    manageStorageLauncher.launch(intent)
                } catch (e2: Exception) {
                    // Fallback: asumir permisos concedidos para continuar
                    hasStoragePermission = true
                }
            }
        }
    }
}
