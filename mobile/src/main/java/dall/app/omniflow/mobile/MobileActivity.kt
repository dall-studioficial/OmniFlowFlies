package dall.app.omniflow.mobile

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import dall.app.omniflow.core.model.DeviceType
import dall.app.omniflow.core.preferences.AppPreferences
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.mobile.ui.MobileMainScreen
import dall.app.omniflow.mobile.ui.PermissionRequestScreen
import dall.app.omniflow.mobile.ui.theme.OmniFlowMobileTheme
import java.util.Locale

/**
 * Activity principal para la versión MOBILE (teléfonos y tablets).
 */
class MobileActivity : ComponentActivity() {

    private val serverViewModel: ServerViewModel by viewModels()
    private val fileViewModel: LocalFileViewModel by viewModels()
    private var hasStoragePermission by mutableStateOf(false)
    
    private lateinit var appPreferences: AppPreferences
    private var currentTheme by mutableStateOf(AppPreferences.THEME_SYSTEM)
    private var useDynamicColor by mutableStateOf(true)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.any { it }) {
            checkStoragePermission()
        }
    }

    private val manageStorageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { checkStoragePermission() }


    override fun attachBaseContext(newBase: Context) {
        // Obtenemos el idioma guardado ANTES de que la Activity se cree.
        val languageCode = AppPreferences(newBase).getLanguage()
        
        // Creamos una configuración con ese idioma.
        val locale = if (languageCode.isBlank() || languageCode == AppPreferences.LANGUAGE_SYSTEM) {
            // Si es el del sistema, no hacemos nada especial.
            newBase.resources.configuration.locales[0]
        } else {
            Locale(languageCode)
        }
        val config = Configuration(newBase.resources.configuration).apply {
            setLocale(locale)
        }
        
        // Creamos un nuevo contexto con esa configuración y se lo pasamos a la Activity.
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // La lógica de idioma ya no es necesaria aquí.
        appPreferences = AppPreferences(applicationContext)
        currentTheme = appPreferences.getTheme()
        useDynamicColor = appPreferences.getDynamicColor()

        serverViewModel.deviceType = DeviceType.MOBILE
        serverViewModel.notificationActivityClass = MobileActivity::class.java

        enableEdgeToEdge()
        checkStoragePermission()
        requestPermissions()

        setContent {
            val darkTheme = when (currentTheme) {
                AppPreferences.THEME_LIGHT -> false
                AppPreferences.THEME_DARK -> true
                else -> isSystemInDarkTheme()
            }
            
            OmniFlowMobileTheme(
                darkTheme = darkTheme,
                dynamicColor = useDynamicColor
            ) {
                if (!hasStoragePermission) {
                    PermissionRequestScreen { requestAllFilesAccess() }
                } else {
                    MobileMainScreen(
                        serverViewModel = serverViewModel,
                        fileViewModel = fileViewModel,
                        onThemeChanged = { newTheme ->
                            appPreferences.setTheme(newTheme)
                            currentTheme = newTheme
                        },
                        onDynamicColorChanged = { enabled ->
                            appPreferences.setDynamicColor(enabled)
                            useDynamicColor = enabled
                        },
                        onLanguageChanged = { langCode ->
                            updateLanguage(langCode)
                        }
                    )
                }
            }
        }
    }
    
    /**
     * Guarda el idioma y recrea la Activity para aplicar los cambios.
     * Esta es la implementación final y correcta.
     */
    private fun updateLanguage(languageCode: String) {
        // 1. Guardar la preferencia de forma síncrona (con .commit()).
        appPreferences.setLanguage(languageCode)

        // 2. Recrear la activity. La nueva lógica en attachBaseContext hará el resto.
        recreate()
    }

    override fun onResume() {
        super.onResume()
        checkStoragePermission()
        serverViewModel.checkNetworkStatus()
        if (hasStoragePermission) {
            fileViewModel.refresh()
        }
    }

    private fun checkStoragePermission() {
        hasStoragePermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) return

        val permissionsToRequest = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissionsToRequest.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        if (permissionsToRequest.isNotEmpty()) {
            permissionLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }

    private fun requestAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:$packageName")
                }
                manageStorageLauncher.launch(intent)
            } catch (e: Exception) {
                val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                manageStorageLauncher.launch(intent)
            }
        }
    }
}
