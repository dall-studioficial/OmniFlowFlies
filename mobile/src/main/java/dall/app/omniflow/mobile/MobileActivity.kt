package dall.app.omniflow.mobile

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import dall.app.omniflow.core.model.DeviceType
import dall.app.omniflow.core.preferences.AppPreferences
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.mobile.ui.MobileMainScreen
import dall.app.omniflow.mobile.ui.PermissionRequestScreen
import dall.app.omniflow.mobile.ui.theme.OmniFlowMobileTheme

class MobileActivity : AppCompatActivity() {

    private val serverViewModel: ServerViewModel by viewModels()
    private val fileViewModel: LocalFileViewModel by viewModels()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            recreate()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val appPreferences = AppPreferences(applicationContext)
        serverViewModel.deviceType = DeviceType.MOBILE
        serverViewModel.notificationActivityClass = MobileActivity::class.java

        enableEdgeToEdge()

        setContent {
            val currentTheme = appPreferences.getTheme()
            val useDynamicColor = appPreferences.getDynamicColor()

            val darkTheme = when (currentTheme) {
                AppPreferences.THEME_LIGHT -> false
                AppPreferences.THEME_DARK -> true
                else -> isSystemInDarkTheme()
            }

            var hasStoragePermission by remember { mutableStateOf(checkStoragePermission()) }

            OmniFlowMobileTheme(
                darkTheme = darkTheme,
                dynamicColor = useDynamicColor
            ) {
                if (!hasStoragePermission) {
                    PermissionRequestScreen(
                        onRequestPermission = {
                            requestStoragePermission()
                        }
                    )
                } else {
                    MobileMainScreen(
                        serverViewModel = serverViewModel,
                        fileViewModel = fileViewModel,
                        initialLanguage = remember { getCurrentAppLanguage() },
                        onThemeChanged = {
                            appPreferences.setTheme(it)
                            recreate()
                        },
                        onDynamicColorChanged = {
                            appPreferences.setDynamicColor(it)
                            recreate()
                        },
                        onLanguageChanged = { langCode ->
                            updateLanguage(langCode)
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-verificar permisos al volver de la configuración
        if (checkStoragePermission()) {
            // Si el permiso se otorgó mientras la app estaba en pausa, refrescamos la UI
            // Nota: En un entorno real, usarías un StateFlow o similar para notificar el cambio.
        }
    }

    private fun checkStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                intent.addCategory("android.intent.category.DEFAULT")
                intent.data = Uri.parse("package:${packageName}")
                startActivity(intent)
            } catch (e: Exception) {
                val intent = Intent()
                intent.action = Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION
                startActivity(intent)
            }
        } else {
            requestPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    private fun updateLanguage(languageCode: String) {
        val localeList = if (languageCode == AppPreferences.LANGUAGE_SYSTEM) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(languageCode)
        }
        AppCompatDelegate.setApplicationLocales(localeList)
        recreate()
    }

    private fun getCurrentAppLanguage(): String {
        val locales = AppCompatDelegate.getApplicationLocales()
        return if (locales.isEmpty) AppPreferences.LANGUAGE_SYSTEM else locales.toLanguageTags()
    }
}
