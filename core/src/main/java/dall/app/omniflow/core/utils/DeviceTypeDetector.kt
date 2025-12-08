package dall.app.omniflow.core.utils

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import dall.app.omniflow.core.model.DeviceType

/**
 * Detecta el tipo de dispositivo en runtime.
 * Usado para mostrar la UI correcta según la plataforma.
 *
 * Este detector puede ser útil en el módulo :core para configuraciones
 * del servidor o comportamientos específicos por plataforma.
 */
object DeviceTypeDetector {

    /**
     * Detecta el tipo de dispositivo actual.
     *
     * @param context Contexto de la aplicación
     * @return DeviceType correspondiente al dispositivo
     */
    fun detect(context: Context): DeviceType {
        return when {
            isWearOS(context) -> DeviceType.WEAR
            isTV(context) -> DeviceType.TV
            isAutomotive(context) -> DeviceType.AUTO
            else -> DeviceType.MOBILE
        }
    }

    /**
     * Verifica si el dispositivo es Wear OS.
     */
    fun isWearOS(context: Context): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH)
    }

    /**
     * Verifica si el dispositivo es Android TV.
     */
    fun isTV(context: Context): Boolean {
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        return uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
                context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    }

    /**
     * Verifica si el dispositivo es Android Automotive.
     */
    fun isAutomotive(context: Context): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_AUTOMOTIVE)
    }

    /**
     * Verifica si el dispositivo es un teléfono o tablet.
     */
    fun isMobile(context: Context): Boolean {
        return !isWearOS(context) && !isTV(context) && !isAutomotive(context)
    }

    /**
     * Obtiene el nombre legible del tipo de dispositivo.
     */
    fun getDeviceName(context: Context): String {
        return detect(context).displayName
    }
}
