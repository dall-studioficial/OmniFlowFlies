package dall.app.omniflow.ui.wear

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dall.app.omniflow.core.model.ServerState
import dall.app.omniflow.core.viewmodel.ServerViewModel

/**
 * Pantalla principal para WEAR OS.
 * Diseño ultra minimalista con botón gigante toggle.
 */
@Composable
fun WearMainScreen(viewModel: ServerViewModel) {
    val serverState by viewModel.serverState.collectAsState()

    val isRunning = serverState is ServerState.Running
    val isLoading = serverState is ServerState.Starting || serverState is ServerState.Stopping
    val hasError = serverState is ServerState.Error

    val buttonColor by animateColorAsState(
        targetValue = when {
            isRunning -> Color(0xFF00FF88)
            hasError -> Color(0xFFFF5252)
            isLoading -> Color(0xFFFFAA00)
            else -> Color(0xFF00D9FF)
        },
        label = "buttonColor"
    )

    val buttonScale by animateFloatAsState(
        targetValue = if (isLoading) 0.9f else 1f,
        label = "scale"
    )

    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Botón gigante
            Box(
                modifier = Modifier
                    .size(130.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                buttonColor.copy(alpha = 0.3f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = { viewModel.toggleServer() },
                    enabled = !isLoading,
                    modifier = Modifier.size(100.dp).scale(buttonScale),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = buttonColor,
                        contentColor = Color.Black
                    ),
                    shape = CircleShape
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = when {
                                isLoading -> "⏳"
                                isRunning -> "⏹"
                                hasError -> "⚠"
                                else -> "▶"
                            },
                            fontSize = 28.sp
                        )
                        Text(
                            text = when {
                                isLoading -> "..."
                                isRunning -> "OFF"
                                hasError -> "!"
                                else -> "ON"
                            },
                            fontSize = 14.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Estado e IP
            when (serverState) {
                is ServerState.Running -> {
                    val ip = (serverState as ServerState.Running).ipAddress
                    val port = (serverState as ServerState.Running).port
                    Text(
                        text = ip,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = ":$port",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                    )
                }

                is ServerState.Error -> {
                    Text(
                        text = "Error",
                        fontSize = 12.sp,
                        color = Color(0xFFFF5252),
                        textAlign = TextAlign.Center
                    )
                }

                is ServerState.Stopped -> {
                    Text(
                        text = "Servidor",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                    Text(
                        text = "detenido",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                }

                else -> {
                    Text(text = "...", fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f))
                }
            }
        }
    }
}
