package dall.app.omniflow.core.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Collections

/**
 * Utilidades para operaciones de red.
 * Proporciona métodos para obtener la IP local del dispositivo.
 */
object NetworkUtils {

    /**
     * Obtiene la dirección IP local del dispositivo.
     * Intenta múltiples métodos para garantizar compatibilidad.
     *
     * @param context Contexto de la aplicación
     * @return Dirección IP local o null si no está disponible
     */
    fun getLocalIpAddress(context: Context): String? {
        return getIpFromWifiManager(context)
            ?: getIpFromNetworkInterfaces()
    }

    /**
     * Obtiene la IP usando WifiManager (método más confiable en WiFi).
     */
    private fun getIpFromWifiManager(context: Context): String? {
        return try {
            val wifiManager = context.applicationContext
                .getSystemService(Context.WIFI_SERVICE) as? WifiManager

            val wifiInfo = wifiManager?.connectionInfo
            val ipInt = wifiInfo?.ipAddress ?: return null

            if (ipInt == 0) return null

            // Convertir int a formato de IP
            String.format(
                "%d.%d.%d.%d",
                ipInt and 0xff,
                ipInt shr 8 and 0xff,
                ipInt shr 16 and 0xff,
                ipInt shr 24 and 0xff
            )
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Obtiene la IP iterando interfaces de red (fallback).
     */
    private fun getIpFromNetworkInterfaces(): String? {
        return try {
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())

            for (networkInterface in interfaces) {
                val addresses = Collections.list(networkInterface.inetAddresses)

                for (address in addresses) {
                    if (!address.isLoopbackAddress && address is Inet4Address) {
                        return address.hostAddress
                    }
                }
            }
            null
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Verifica si el dispositivo está conectado a una red.
     */
    fun isNetworkAvailable(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE)
                as? ConnectivityManager ?: return false

        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false

        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    /**
     * Verifica si el dispositivo está conectado a WiFi.
     */
    fun isWifiConnected(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE)
                as? ConnectivityManager ?: return false

        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false

        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
}
