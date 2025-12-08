package dall.app.omniflow.wear.ui.theme

// 1. CAMBIA LOS IMPORTS (La clave del éxito)
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material.Colors       // <--- Clase de Wear
import androidx.wear.compose.material.MaterialTheme // <--- Clase de Wear

// Colores de la marca OmniFlow
private val PrimaryDark = Color(0xFF1A1A2E)
private val AccentCyan = Color(0xFF00D9FF)
private val AccentGreen = Color(0xFF00FF88)
private val SurfaceDark = Color(0xFF0F0F1A)
private val OnSurfaceDark = Color(0xFFE0E0E0)
private val ErrorRed = Color(0xFFFF5252)

// 2. DEFINE LA PALETA 'COLORS' (No existe darkColorScheme)
private val WearColorPalette = Colors(
    primary = AccentCyan,
    primaryVariant = AccentCyan.copy(alpha = 0.7f), // Wear usa variantes
    secondary = AccentGreen,
    secondaryVariant = AccentGreen,
    error = ErrorRed,
    surface = SurfaceDark,
    onPrimary = PrimaryDark,
    onSecondary = PrimaryDark,
    onSurface = OnSurfaceDark,
    onError = Color.White,
    background = Color.Black, // Vital para AMOLED (ahorra batería)
    onBackground = Color.White
)

/**
 * Tema para la versión WEAR OS de OmniFlow Files.
 */
@Composable
fun OmniFlowWearTheme(
    content: @Composable () -> Unit
) {
    // 3. USA EL MATERIAL THEME DE WEAR
    MaterialTheme(
        colors = WearColorPalette,
        // typography = WearTypography, // Si tuvieras tipografía personalizada
        content = content
    )
}