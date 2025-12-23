package dall.app.omniflow.mobile.util

import android.content.Context
import android.content.res.Configuration
import dall.app.omniflow.core.preferences.AppPreferences
import java.util.Locale

/**
 * Crea un nuevo contexto con la configuración de idioma actualizada según las preferencias.
 * Este método es la forma correcta de aplicar un idioma en cualquier Activity, ya que
 * se usa en `attachBaseContext` antes de que la UI se infle.
 */
fun Context.createUpdatedContext(): Context {
    // Obtenemos el código de idioma guardado en las preferencias.
    val languageCode = AppPreferences(this).getLanguage()

    // Si el idioma es el del sistema o no hay nada guardado, devolvemos el contexto original sin tocarlo.
    if (languageCode.isBlank() || languageCode == AppPreferences.LANGUAGE_SYSTEM) {
        return this
    }

    // Creamos un Locale con el código de idioma (ej: "es", "en", "ko").
    val locale = Locale(languageCode)
    Locale.setDefault(locale)

    // Creamos una nueva configuración con el Locale y la aplicamos al contexto que devolveremos.
    val configuration = Configuration(this.resources.configuration)
    configuration.setLocale(locale)
    return this.createConfigurationContext(configuration)
}
