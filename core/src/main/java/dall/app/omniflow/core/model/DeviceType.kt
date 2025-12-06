package dall.app.omniflow.core.model

/**
 * Tipos de dispositivos soportados por OmniFlow Files.
 * Usado para personalizar la respuesta del servidor según el dispositivo.
 */
enum class DeviceType(val displayName: String) {
    MOBILE("Smartphone"),
    TV("Android TV"),
    WEAR("Wear OS"),
    AUTO("Android Auto");

    companion object {
        /** Obtiene el tipo de dispositivo por defecto */
        fun default(): DeviceType = MOBILE
    }
}
