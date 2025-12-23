package dall.app.omniflow.mobile

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import dall.app.omniflow.core.preferences.AppPreferences
import java.util.Locale

/**
 * Clase Application para OmniFlow Mobile.
 * Se encarga de configurar el idioma antes de que se creen las actividades.
 */
class OmniFlowApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        // Aplicar idioma guardado antes de que se cree cualquier Activity
        val appPreferences = AppPreferences(this)
        val languageCode = appPreferences.getLanguage()
        
        applyLanguage(languageCode)
    }
    
    override fun attachBaseContext(base: Context) {
        val appPreferences = AppPreferences(base)
        val languageCode = appPreferences.getLanguage()
        
        // Aplicar idioma antes de que se cree el contexto
        val context = if (languageCode == AppPreferences.LANGUAGE_SYSTEM) {
            super.attachBaseContext(base)
            return
        } else {
            updateBaseContextLocale(base, languageCode)
        }
        
        super.attachBaseContext(context)
    }
    
    private fun applyLanguage(languageCode: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+ usa el método moderno
            if (languageCode == AppPreferences.LANGUAGE_SYSTEM) {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
            } else {
                val localeList = LocaleListCompat.forLanguageTags(languageCode)
                AppCompatDelegate.setApplicationLocales(localeList)
            }
        } else {
            // Android < 13 usa el método legacy
            if (languageCode != AppPreferences.LANGUAGE_SYSTEM) {
                val locale = Locale.forLanguageTag(languageCode)
                Locale.setDefault(locale)
                
                val configuration = resources.configuration
                configuration.setLocale(locale)
                @Suppress("DEPRECATION")
                resources.updateConfiguration(configuration, resources.displayMetrics)
            }
        }
    }
    
    private fun updateBaseContextLocale(context: Context, languageCode: String): Context {
        val locale = Locale.forLanguageTag(languageCode)
        Locale.setDefault(locale)
        
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        
        return context.createConfigurationContext(configuration)
    }
}
