package dall.app.omniflow.mobile.util

import android.content.Context
import android.content.res.Configuration
import dall.app.omniflow.core.preferences.AppPreferences
import java.util.Locale

/**
 * [OBSOLETO] Este fichero ha quedado obsoleto y su contenido se ha comentado para evitar errores de compilación.
 * La gestión de idioma ahora se centraliza en MobileActivity usando AppCompatDelegate para evitar conflictos.
 */
fun Context.createUpdatedContext(): Context {
    // NO USAR: Esta lógica está deprecada.
    // La gestión del idioma se realiza ahora a través de AppCompatDelegate para asegurar
    // la sincronización con los ajustes del sistema operativo ("Más info").
    // Dejar este código resultaría en un conflicto de "dos mandos a distancia" para el idioma.
    /*
    val languageCode = AppPreferences(this).getLanguage()

    if (languageCode.isBlank() || languageCode == AppPreferences.LANGUAGE_SYSTEM) {
        return this
    }

    val locale = Locale(languageCode)
    Locale.setDefault(locale)

    val configuration = Configuration(this.resources.configuration)
    configuration.setLocale(locale)
    return this.createConfigurationContext(configuration)
    */
    return this // Devuelve el contexto original sin modificarlo.
}
