package dall.app.omniflow.tv.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dall.app.omniflow.core.model.ServerState
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.tv.ui.components.QrCodeImage

/**
 * Pantalla principal para ANDROID TV.
 * Diseñada para navegación con D-Pad y control remoto.
 */
@Composable
fun TvMainScreen(viewModel: ServerViewModel) {
    val serverState by viewModel.serverState.collectAsState()
    val focusRequester = remember { FocusRequester() }

    val isRunning = serverState is ServerState.Running

    val backgroundColor by animateColorAsState(
        targetValue = when (serverState) {
            is ServerState.Running -> Color(0xFF0A2A1A)
            is ServerState.Error -> Color(0xFF2A0A0A)
            else -> Color(0xFF1A1A2E)
        },
        label = "bgColor"
    )

    Box(
        modifier = Modifier.fillMaxSize().background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        if (isRunning) {
            TvServerActiveScreen(
                serverState = serverState as ServerState.Running,
                onStopServer = { viewModel.toggleServer() },
                focusRequester = focusRequester
            )
        } else {
            TvServerInactiveScreen(
                serverState = serverState,
                onStartServer = { viewModel.toggleServer() },
                focusRequester = focusRequester
            )
        }
    }
}

@Composable
private fun TvServerActiveScreen(
    serverState: ServerState.Running,
    onStopServer: () -> Unit,
    focusRequester: FocusRequester
) {
    Row(
        modifier = Modifier.fillMaxSize().padding(48.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Columna QR
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "📱 Escanea con tu móvil",
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(24.dp))
            QrCodeImage(
                content = serverState.url,
                size = 280.dp,
                modifier = Modifier.border(4.dp, Color(0xFF00FF88), RoundedCornerShape(20.dp))
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "O ingresa la URL manualmente",
                fontSize = 18.sp,
                color = Color.White.copy(alpha = 0.6f)
            )
        }

        // Columna Info
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(500.dp)
        ) {
            Box(
                modifier = Modifier.size(100.dp).background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF00FF88).copy(alpha = 0.4f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                ),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(50.dp).background(Color(0xFF00FF88), CircleShape))
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "✓ SERVIDOR ACTIVO",
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF00FF88)
            )
            Spacer(modifier = Modifier.height(32.dp))

            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF00FF88).copy(alpha = 0.15f))
                    .border(2.dp, Color(0xFF00FF88), RoundedCornerShape(16.dp))
                    .padding(24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "DIRECCIÓN DEL SERVIDOR",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.7f),
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = serverState.url,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF00FF88),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Puerto: ${serverState.port}",
                        fontSize = 20.sp,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text = "Abre esta dirección en cualquier navegador\nconectado a la misma red WiFi",
                fontSize = 20.sp,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                lineHeight = 28.sp
            )
            Spacer(modifier = Modifier.height(40.dp))

            Button(
                onClick = onStopServer,
                modifier = Modifier.size(width = 350.dp, height = 70.dp)
                    .focusRequester(focusRequester),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF5252),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(text = "⏹ DETENER SERVIDOR", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TvServerInactiveScreen(
    serverState: ServerState,
    onStartServer: () -> Unit,
    focusRequester: FocusRequester
) {
    val isLoading = serverState is ServerState.Starting || serverState is ServerState.Stopping

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(48.dp)
    ) {
        Text(text = "🗂️", fontSize = 100.sp)
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "OmniFlow Files",
            fontSize = 56.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Gestor de Archivos para TV",
            fontSize = 28.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.height(48.dp))

        val indicatorColor by animateColorAsState(
            targetValue = when (serverState) {
                is ServerState.Error -> Color(0xFFFF5252)
                is ServerState.Starting -> Color(0xFFFFAA00)
                else -> Color.Gray
            },
            label = "indicatorColor"
        )

        Box(
            modifier = Modifier.size(100.dp).background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        indicatorColor.copy(alpha = 0.3f),
                        Color.Transparent
                    )
                ), shape = CircleShape
            ),
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.size(50.dp).background(indicatorColor, CircleShape))
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = when (serverState) {
                is ServerState.Starting -> "INICIANDO..."
                is ServerState.Stopping -> "DETENIENDO..."
                is ServerState.Error -> "ERROR: ${serverState.message}"
                else -> "SERVIDOR DETENIDO"
            },
            fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = indicatorColor
        )

        Spacer(modifier = Modifier.height(48.dp))
        Button(
            onClick = onStartServer,
            enabled = !isLoading,
            modifier = Modifier.size(width = 400.dp, height = 80.dp).focusRequester(focusRequester),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(20.dp)
        ) {
            Text(
                text = if (isLoading) "INICIANDO..." else "▶ INICIAR SERVIDOR",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "Usa el control remoto para navegar • Presiona OK para seleccionar",
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
        )
    }
}
