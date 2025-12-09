package dall.app.omniflow.tv.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dall.app.omniflow.core.model.ServerState
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.tv.ui.components.QrCodeImage

/**
 * Pantalla del servidor para Android TV.
 * Diseño elegante y compacto optimizado para pantallas grandes.
 */
@Composable
fun TvServerScreen(viewModel: ServerViewModel) {
    val serverState by viewModel.serverState.collectAsState()
    val focusRequester = remember { FocusRequester() }
    val isRunning = serverState is ServerState.Running

    val backgroundColor by animateColorAsState(
        targetValue = when (serverState) {
            is ServerState.Running -> Color(0xFF0A1F15)
            is ServerState.Error -> Color(0xFF1F0A0A)
            else -> Color(0xFF12121F)
        },
        label = "bgColor"
    )

    // Solicitar foco solo una vez cuando la pantalla aparece
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(horizontal = 80.dp, vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isRunning) {
            ServerActiveLayout(
                serverState = serverState as ServerState.Running,
                onStopServer = { viewModel.toggleServer() },
                focusRequester = focusRequester
            )
        } else {
            ServerInactiveLayout(
                serverState = serverState,
                onStartServer = { viewModel.toggleServer() },
                focusRequester = focusRequester
            )
        }
    }
}

@Composable
private fun ServerActiveLayout(
    serverState: ServerState.Running,
    onStopServer: () -> Unit,
    focusRequester: FocusRequester
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(60.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Panel izquierdo: QR Code
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Indicador de estado pequeño
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(Color(0xFF00FF88), CircleShape)
                )
                Text(
                    text = "ACTIVO",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF00FF88),
                    letterSpacing = 2.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // QR Code compacto
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(2.dp, Color(0xFF00FF88).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                QrCodeImage(
                    content = serverState.url,
                    size = 180.dp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Escanea para conectar",
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.5f)
            )
        }

        // Panel derecho: Info y controles
        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.width(380.dp)
        ) {
            // Título
            Text(
                text = "Servidor HTTP",
                fontSize = 16.sp,
                color = Color.White.copy(alpha = 0.5f),
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            // URL grande
            Text(
                text = serverState.url,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFF00FF88)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Info cards compactas
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                InfoChip(label = "Puerto", value = serverState.port.toString())
                InfoChip(label = "IP", value = serverState.ipAddress)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Instrucciones
            Text(
                text = "Abre esta URL en cualquier navegador\nconectado a la misma red WiFi",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.6f),
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Botón detener
            TvButton(
                text = "⏹  Detener",
                onClick = onStopServer,
                focusRequester = focusRequester,
                backgroundColor = Color(0xFFE53935),
                focusedColor = Color(0xFFFF5252)
            )
        }
    }
}

@Composable
private fun ServerInactiveLayout(
    serverState: ServerState,
    onStartServer: () -> Unit,
    focusRequester: FocusRequester
) {
    val isLoading = serverState is ServerState.Starting || serverState is ServerState.Stopping
    val hasError = serverState is ServerState.Error

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Icono con estado
        val indicatorColor by animateColorAsState(
            targetValue = when {
                hasError -> Color(0xFFFF5252)
                isLoading -> Color(0xFFFFAA00)
                else -> Color(0xFF555577)
            },
            label = "indicator"
        )

        Box(
            modifier = Modifier
                .size(80.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            indicatorColor.copy(alpha = 0.3f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(indicatorColor, CircleShape)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Título
        Text(
            text = "Servidor de Archivos",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF00D9FF)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Subtítulo / Estado
        Text(
            text = when (serverState) {
                is ServerState.Starting -> "Iniciando servidor..."
                is ServerState.Stopping -> "Deteniendo..."
                is ServerState.Error -> serverState.message
                else -> "Comparte archivos con otros dispositivos"
            },
            fontSize = 16.sp,
            color = if (hasError) Color(0xFFFF5252) else Color.White.copy(alpha = 0.6f)
        )

        Spacer(modifier = Modifier.height(40.dp))

        // Botón iniciar
        TvButton(
            text = if (isLoading) "⏳  Iniciando..." else "▶  Iniciar Servidor",
            onClick = onStartServer,
            enabled = !isLoading,
            focusRequester = focusRequester,
            backgroundColor = Color(0xFF00D9FF),
            focusedColor = Color(0xFF00EEFF),
            textColor = Color(0xFF0A0A15)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Hint de navegación
        Text(
            text = "Presiona OK para iniciar",
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.3f)
        )
    }
}

@Composable
private fun InfoChip(label: String, value: String) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text = label.uppercase(),
            fontSize = 10.sp,
            color = Color.White.copy(alpha = 0.4f),
            letterSpacing = 1.sp
        )
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            color = Color.White
        )
    }
}

/**
 * Botón elegante para TV con estados de foco visuales.
 */
@Composable
private fun TvButton(
    text: String,
    onClick: () -> Unit,
    focusRequester: FocusRequester,
    backgroundColor: Color,
    focusedColor: Color,
    textColor: Color = Color.White,
    enabled: Boolean = true
) {
    var isFocused by remember { mutableStateOf(false) }

    val bgColor by animateColorAsState(
        targetValue = when {
            !enabled -> backgroundColor.copy(alpha = 0.4f)
            isFocused -> focusedColor
            else -> backgroundColor
        },
        label = "bg"
    )

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.02f else 1f,
        label = "scale"
    )

    val borderWidth by animateFloatAsState(
        targetValue = if (isFocused) 3f else 0f,
        label = "border"
    )

    Box(
        modifier = Modifier
            .scale(scale)
            .focusRequester(focusRequester)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable(enabled = enabled)
            .onKeyEvent { event ->
                if (enabled && event.type == KeyEventType.KeyUp &&
                    (event.key == Key.Enter || event.key == Key.DirectionCenter)
                ) {
                    onClick()
                    true
                } else false
            }
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(
                width = borderWidth.dp,
                color = Color.White,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 32.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) textColor else textColor.copy(alpha = 0.5f)
        )
    }
}
