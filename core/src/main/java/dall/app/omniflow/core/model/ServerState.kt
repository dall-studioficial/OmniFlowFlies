package dall.app.omniflow.core.model

/**
 * Estados posibles del servidor HTTP local.
 * Utilizado para comunicar el estado entre el Service y los ViewModels.
 */
sealed class ServerState {
    /** Servidor detenido */
    data object Stopped : ServerState()

    /** Servidor iniciándose */
    data object Starting : ServerState()

    /** Servidor ejecutándose correctamente */
    data class Running(
        val ipAddress: String,
        val port: Int,
        val token: String = ""
    ) : ServerState() {
        /** URL completa para acceder al servidor */
        val url: String get() = "http://$ipAddress:$port"

        /** URL con token de sesión para acceso autenticado (ej. código QR) */
        val authenticatedUrl: String get() = if (token.isNotEmpty()) "$url/?token=$token" else url
    }

    /** Error al iniciar o durante la ejecución */
    data class Error(val message: String) : ServerState()

    /** Servidor deteniéndose */
    data object Stopping : ServerState()
}
