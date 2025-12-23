package dall.app.omniflow.mobile.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Clase de tamaño de ventana según Material Design 3.
 */
enum class WindowSize {
    /** Pantallas pequeñas (< 600dp) - Móviles */
    COMPACT,
    /** Pantallas medianas (600dp - 840dp) - Tablets pequeñas */
    MEDIUM,
    /** Pantallas grandes (> 840dp) - Tablets grandes */
    EXPANDED
}

/**
 * Obtiene el tamaño de ventana actual basado en el ancho.
 */
@Composable
fun rememberWindowSizeClass(): WindowSize {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    
    return when {
        screenWidth < 600.dp -> WindowSize.COMPACT
        screenWidth < 840.dp -> WindowSize.MEDIUM
        else -> WindowSize.EXPANDED
    }
}

/**
 * Verifica si la pantalla es tipo tablet (Medium o Expanded).
 */
@Composable
fun isTablet(): Boolean {
    val windowSize = rememberWindowSizeClass()
    return windowSize == WindowSize.MEDIUM || windowSize == WindowSize.EXPANDED
}
