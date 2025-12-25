package dall.app.omniflow.mobile

import android.app.Application

/**
 * Clase Application para OmniFlow Mobile.
 * No debe contener lógica de idioma para evitar conflictos con AppCompatDelegate.
 */
class OmniFlowApplication : Application() {
    // Dejar vacío. AppCompatDelegate gestionará el estado del idioma automáticamente.
}
