package dall.app.omniflow.automotive.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Colores de la marca OmniFlow - Tema oscuro para Automotive
private val PrimaryDark = Color(0xFF1A1A2E)
private val AccentCyan = Color(0xFF00D9FF)
private val AccentGreen = Color(0xFF00FF88)
private val SurfaceDark = Color(0xFF0F0F1A)
private val OnSurfaceDark = Color(0xFFE0E0E0)
private val ErrorRed = Color(0xFFFF5252)

private val AutomotiveDarkColorScheme = darkColorScheme(
    primary = AccentCyan,
    onPrimary = PrimaryDark,
    secondary = AccentGreen,
    onSecondary = PrimaryDark,
    tertiary = AccentGreen,
    background = PrimaryDark,
    surface = SurfaceDark,
    onBackground = OnSurfaceDark,
    onSurface = OnSurfaceDark,
    error = ErrorRed,
    onError = Color.White
)

/**
 * Tema para la versión AUTOMOTIVE de OmniFlow Files.
 * Siempre usa tema oscuro para mejor visibilidad en coches.
 * Los colores tienen alto contraste para uso seguro.
 */
@Composable
fun OmniFlowAutomotiveTheme(
    content: @Composable () -> Unit
) {
    // Automotive siempre usa tema oscuro para reducir distracciones
    MaterialTheme(
        colorScheme = AutomotiveDarkColorScheme,
        content = content
    )
}
