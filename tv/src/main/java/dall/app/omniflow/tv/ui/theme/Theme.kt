package dall.app.omniflow.tv.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Colores de la marca OmniFlow - Tema oscuro para TV
private val PrimaryDark = Color(0xFF1A1A2E)
private val AccentCyan = Color(0xFF00D9FF)
private val AccentGreen = Color(0xFF00FF88)
private val SurfaceDark = Color(0xFF0F0F1A)
private val OnSurfaceDark = Color(0xFFE0E0E0)
private val ErrorRed = Color(0xFFFF5252)

private val TvDarkColorScheme = darkColorScheme(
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
 * Tema para la versión TV de OmniFlow Files.
 * Siempre usa tema oscuro para mejor visualización en televisores.
 */
@Composable
fun OmniFlowTvTheme(
    content: @Composable () -> Unit
) {
    // TV siempre usa tema oscuro para mejor contraste en pantallas grandes
    MaterialTheme(
        colorScheme = TvDarkColorScheme,
        content = content
    )
}
