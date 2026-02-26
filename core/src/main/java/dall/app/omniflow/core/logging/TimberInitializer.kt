package dall.app.omniflow.core.logging

import android.content.Context
import androidx.startup.Initializer
import dall.app.omniflow.core.BuildConfig
import timber.log.Timber

/**
 * Inicializador para Timber usando App Startup.
 * Esto planta el árbol de depuración automáticamente en builds de depuración.
 */
class TimberInitializer : Initializer<Unit> {

    override fun create(context: Context) {
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
            Timber.d("Timber inicializado para el build de depuración.")
        } else {
            // En release, podrías plantar un árbol que envíe los logs a un servicio
            // como Firebase Crashlytics.
            // Timber.plant(CrashlyticsTree())
            Timber.d("Timber en modo de producción (sin logging a Logcat).")
        }
    }

    override fun dependencies(): List<Class<out Initializer<*>>> {
        // No hay dependencias para este inicializador
        return emptyList()
    }
}

