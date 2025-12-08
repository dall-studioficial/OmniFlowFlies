package dall.app.omniflow.mobile.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Colores de la marca OmniFlow
private val PrimaryDark = Color(0xFF1A1A2E)
private val AccentCyan = Color(0xFF00D9FF)
private val AccentGreen = Color(0xFF00FF88)
private val SurfaceDark = Color(0xFF0F0F1A)
private val OnSurfaceDark = Color(0xFFE0E0E0)
private val ErrorRed = Color(0xFFFF5252)

private val DarkColorScheme = darkColorScheme(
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

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0088AA),
    onPrimary = Color.White,
    secondary = Color(0xFF00AA66),
    onSecondary = Color.White,
    tertiary = Color(0xFF00AA66),
    background = Color(0xFFF5F5F5),
    surface = Color.White,
    onBackground = Color(0xFF1A1A2E),
    onSurface = Color(0xFF1A1A2E),
    error = ErrorRed,
    onError = Color.White
)

/**
 * Tema para la versión MOBILE de OmniFlow Files.
 * Soporta tema claro y oscuro según preferencias del sistema.
 */
@Composable
fun OmniFlowMobileTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
