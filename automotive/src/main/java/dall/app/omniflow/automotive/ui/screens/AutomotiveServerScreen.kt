package dall.app.omniflow.automotive.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
 * Pantalla del servidor para Android Automotive.
 * Diseño con botones EXTRA GRANDES y alto contraste.
 *
 * NOTA: Esta es una "Parked App" - solo funciona cuando el vehículo está estacionado.
 */
@Composable
fun AutomotiveServerScreen(viewModel: ServerViewModel) {
    val serverState by viewModel.serverState.collectAsState()
    // En un auto real, esto vendría de CarUxRestrictionsManager
    val isParked = remember { mutableStateOf(true) }

    val isRunning = serverState is ServerState.Running
    val isLoading = serverState is ServerState.Starting || serverState is ServerState.Stopping

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Header
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "📡", fontSize = 64.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Servidor de Archivos",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Comparte archivos con otros dispositivos",
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Advertencia si está conduciendo
            AnimatedVisibility(
                visible = !isParked.value,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFF5252).copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = Color(0xFFFF5252)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = "CONDUCIENDO",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFF5252)
                            )
                            Text(
                                text = "Estaciona para usar esta función",
                                fontSize = 16.sp,
                                color = Color(0xFFFF5252).copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            // Contenido principal (solo si está estacionado)
            AnimatedVisibility(
                visible = isParked.value,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Indicador de estado
                    val indicatorColor by animateColorAsState(
                        targetValue = when {
                            isRunning -> Color(0xFF00FF88)
                            serverState is ServerState.Error -> Color(0xFFFF5252)
                            isLoading -> Color(0xFFFFAA00)
                            else -> Color.Gray
                        },
                        label = "color"
                    )

                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        indicatorColor.copy(alpha = 0.4f), Color.Transparent
                                    )
                                ), shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(modifier = Modifier
                            .size(50.dp)
                            .background(indicatorColor, CircleShape))
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = when (serverState) {
                            is ServerState.Running -> "SERVIDOR ACTIVO"
                            is ServerState.Starting -> "INICIANDO..."
                            is ServerState.Stopping -> "DETENIENDO..."
                            is ServerState.Error -> "ERROR"
                            is ServerState.Stopped -> "SERVIDOR DETENIDO"
                        },
                        fontSize = 24.sp, fontWeight = FontWeight.Bold, color = indicatorColor
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // URL del servidor
                    if (serverState is ServerState.Running) {
                        val url = (serverState as ServerState.Running).url
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = url,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Accede desde cualquier navegador",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // Botón gigante
                    Button(
                        onClick = { viewModel.toggleServer() },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRunning) Color(0xFFFF5252) else MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = when {
                                    isLoading -> if (isRunning) "DETENIENDO..." else "INICIANDO..."
                                    isRunning -> "DETENER SERVIDOR"
                                    else -> "INICIAR SERVIDOR"
                                },
                                fontSize = 28.sp, fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Estado del vehículo
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (isParked.value) Icons.Default.LocalParking else Icons.Default.DirectionsCar,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = if (isParked.value) Color(0xFF00FF88) else Color(0xFFFFAA00)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isParked.value) "Vehículo estacionado" else "Vehículo en movimiento",
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            }
        }
    }
}
