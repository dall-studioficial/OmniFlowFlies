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
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import dall.app.omniflow.core.model.DeviceType
import dall.app.omniflow.core.preferences.AppPreferences
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.mobile.ui.MobileMainScreen
import dall.app.omniflow.mobile.ui.PermissionRequestScreen
import dall.app.omniflow.mobile.ui.theme.OmniFlowMobileTheme

/**
 * Activity principal para la versión MOBILE.
 * DEBE heredar de AppCompatActivity para que el cambio de idioma funcione correctamente.
 */
class MobileActivity : AppCompatActivity() { // <- LA SOLUCIÓN DEFINITIVA Y CORRECTA.

    private val serverViewModel: ServerViewModel by viewModels()
    private val fileViewModel: LocalFileViewModel by viewModels()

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

            // Leemos el idioma actual directamente desde el sistema oficial de Android.
            val currentLanguage = remember { getCurrentAppLanguage() }
            
            OmniFlowMobileTheme(
                darkTheme = darkTheme,
                dynamicColor = useDynamicColor
            ) {
                // La UI para solicitar permisos se manejará internamente si es necesario.
                MobileMainScreen(
                    serverViewModel = serverViewModel,
                    fileViewModel = fileViewModel,
                    initialLanguage = currentLanguage,
                    onThemeChanged = {
                        appPreferences.setTheme(it)
                        recreate() // Recrear para aplicar el cambio de tema.
                    },
                    onDynamicColorChanged = {
                        appPreferences.setDynamicColor(it)
                        recreate() // Recrear para aplicar el cambio de color dinámico.
                    },
                    onLanguageChanged = { langCode ->
                        updateLanguage(langCode)
                    }
                )
            }
        }
    }
    
    /**
     * Cambia el idioma de la aplicación y recrea la Activity.
     * Esta es la implementación final, correcta y simple.
     */
    private fun updateLanguage(languageCode: String) {
        val localeList = if (languageCode == AppPreferences.LANGUAGE_SYSTEM) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(languageCode)
        }
        // Guardamos el idioma en el almacenamiento oficial y unificado de Android.
        AppCompatDelegate.setApplicationLocales(localeList)
        // El recreate() ahora funcionará como se espera porque estamos en una AppCompatActivity.
        recreate()
    }

    /**
     * Obtiene el código del idioma actual desde el sistema oficial de Android.
     */
    private fun getCurrentAppLanguage(): String {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (locales.isEmpty) {
            return AppPreferences.LANGUAGE_SYSTEM
        }
        return locales.toLanguageTags()
    }
}
