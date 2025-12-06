package dall.app.omniflow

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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
 */
class MainActivity : ComponentActivity() {

    private val viewModel: ServerViewModel by viewModels()

    private var deviceType by mutableStateOf(DeviceType.MOBILE)

    // Estado de permisos
    private var hasStoragePermission by mutableStateOf(false)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        // Verificar si al menos uno fue otorgado
        val anyGranted = results.values.any { it }
        if (anyGranted) {
            checkStoragePermission()
        }
    }

    // Launcher para MANAGE_EXTERNAL_STORAGE (Settings) - Solo para móvil
    private val manageStorageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        checkStoragePermission()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        deviceType = DeviceTypeDetector.detect(this)
        viewModel.deviceType = deviceType
        viewModel.notificationActivityClass = MainActivity::class.java

        if (deviceType == DeviceType.MOBILE) {
            enableEdgeToEdge()
        }

        checkStoragePermission()
        requestPermissions()

        setContent {
            OmniFlowApp(
                viewModel = viewModel,
                deviceType = deviceType,
                hasStoragePermission = hasStoragePermission,
                onRequestPermission = { requestAllFilesAccess() }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        checkStoragePermission()
        viewModel.checkNetworkStatus()
    }

    /**
     * Verifica si tiene el permiso de acceso a archivos.
     * La lógica varía según el tipo de dispositivo y versión de Android.
     */
    private fun checkStoragePermission() {
        hasStoragePermission = when {
            // Para móvil en Android 11+: necesita MANAGE_EXTERNAL_STORAGE
            deviceType == DeviceType.MOBILE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                Environment.isExternalStorageManager()
            }
            // Para TV, Wear, Auto en Android 11+: usar permisos de media o READ_EXTERNAL_STORAGE
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                // Android 13+: verificar permisos de media
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.READ_MEDIA_IMAGES
                ) == PackageManager.PERMISSION_GRANTED ||
                        ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.READ_MEDIA_VIDEO
                        ) == PackageManager.PERMISSION_GRANTED ||
                        ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.READ_MEDIA_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
            }

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                // Android 11-12: En TV/Wear/Auto intentar con los permisos disponibles
                // Estos dispositivos suelen tener acceso más permisivo
                true // Permitir continuar, el FileSystemManager manejará los errores
            }

            else -> {
                // Android 10 y anteriores
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.READ_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
    }

    /**
     * Solicita permisos según el dispositivo y versión de Android.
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
        }

        // Permisos de almacenamiento según versión
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+: Permisos de media
            val mediaPermissions = listOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
            mediaPermissions.forEach { permission ->
                if (ContextCompat.checkSelfPermission(
                        this,
                        permission
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionsToRequest.add(permission)
                }
            }
        } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            // Android 10 y anteriores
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
     * Solicita acceso a todos los archivos.
     * Solo funciona en móvil con Android 11+.
     */
    private fun requestAllFilesAccess() {
        when {
            // Solo en móvil con Android 11+ usar MANAGE_EXTERNAL_STORAGE
            deviceType == DeviceType.MOBILE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                try {
                    val intent =
                        Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                            data = Uri.parse("package:$packageName")
                        }
                    manageStorageLauncher.launch(intent)
                } catch (e: Exception) {
                    try {
                        val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                        manageStorageLauncher.launch(intent)
                    } catch (e2: Exception) {
                        // Si falla, simplemente continuar
                        hasStoragePermission = true
                    }
                }
            }
            // En otros dispositivos, solicitar permisos normales
            else -> {
                requestPermissions()
                // Permitir continuar aunque no tenga todos los permisos
                hasStoragePermission = true
            }
        }
    }
}

/**
 * Composable raíz de la aplicación.
 */
@Composable
fun OmniFlowApp(
    viewModel: ServerViewModel,
    deviceType: DeviceType,
    hasStoragePermission: Boolean,
    onRequestPermission: () -> Unit
) {
    OmniFlowTheme(deviceType = deviceType) {
        // Solo mostrar pantalla de permisos en MÓVIL si no tiene el permiso
        if (!hasStoragePermission && deviceType == DeviceType.MOBILE) {
            PermissionRequestScreen(
                deviceType = deviceType,
                onRequestPermission = onRequestPermission
            )
        } else {
            // Pantalla principal según dispositivo
            when (deviceType) {
                DeviceType.MOBILE -> MobileMainScreen(viewModel = viewModel)
                DeviceType.TV -> TvMainScreen(viewModel = viewModel)
                DeviceType.WEAR -> WearMainScreen(viewModel = viewModel)
                DeviceType.AUTO -> AutoMainScreen(viewModel = viewModel)
            }
        }
    }
}

/**
 * Pantalla para solicitar el permiso de acceso a archivos.
 * Solo se muestra en dispositivos móviles.
 */
@Composable
fun PermissionRequestScreen(
    deviceType: DeviceType,
    onRequestPermission: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "📁",
            fontSize = 80.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Acceso a Archivos",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "OmniFlow Files necesita acceso a todos los archivos para poder explorar y compartir documentos, PDFs, fotos, videos y más.",
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            lineHeight = 24.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onRequestPermission,
            modifier = Modifier.size(width = 280.dp, height = 56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "Otorgar Permiso",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Se abrirá la configuración del sistema.\nActiva \"Permitir acceso a todos los archivos\".",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
            textAlign = TextAlign.Center
        )
    }
}

