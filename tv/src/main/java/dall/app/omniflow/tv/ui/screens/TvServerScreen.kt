package dall.app.omniflow.tv.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dall.app.omniflow.core.model.ServerState
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.tv.R
import dall.app.omniflow.tv.ui.components.QrCodeImage

/**
 * Pantalla del servidor optimizada para Android TV.
 * Diseño ultra compacto para aprovechar mejor el espacio y evitar elementos gigantes.
 */
@Composable
fun TvServerScreen(viewModel: ServerViewModel) {
    val serverState by viewModel.serverState.collectAsState()
    val focusRequester = remember { FocusRequester() }
    val isRunning = serverState is ServerState.Running

    val backgroundColor by animateColorAsState(
        targetValue = when (serverState) {
            is ServerState.Running -> Color(0xFF060D0A)
            is ServerState.Error -> Color(0xFF140707)
            else -> Color(0xFF080810)
        },
        label = "bgColor"
    )

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(horizontal = 32.dp, vertical = 24.dp),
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
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(40.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Sección QR - Tamaño compacto
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.width(IntrinsicSize.Min)
        ) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(12.dp),
                shadowElevation = 8.dp
            ) {
                Box(modifier = Modifier.padding(8.dp)) {
                    QrCodeImage(
                        content = serverState.url,
                        size = 140.dp
                    )
                }
            }
            Text(
                text = stringResource(R.string.server_scan_hint),
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.5f),
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center
            )
        }

        // Sección de Datos
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(Color(0xFF00E676), CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.server_status_active),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF00E676),
                    letterSpacing = 1.sp
                )
            }

            // URL principal - Compacta
            Text(
                text = serverState.url,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Info Items en una sola línea
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InfoItem(
                    label = stringResource(R.string.server_info_ip),
                    value = serverState.ipAddress,
                    modifier = Modifier.weight(1f)
                )
                InfoItem(
                    label = stringResource(R.string.server_info_port_label),
                    value = serverState.port.toString()
                )
            }

            Text(
                text = stringResource(R.string.server_instructions).replace("\n", " "),
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.5f),
                lineHeight = 18.sp
            )

            TvButton(
                text = stringResource(R.string.server_stop_button),
                onClick = onStopServer,
                focusRequester = focusRequester,
                backgroundColor = Color(0xFFC62828),
                focusedColor = Color(0xFFE53935),
                leadingIcon = Icons.Filled.Stop
            )
        }
    }
}

@Composable
private fun InfoItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$label: ",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.3f)
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val accentColor = when {
            hasError -> Color(0xFFFF5252)
            isLoading -> Color(0xFFFFC107)
            else -> Color(0xFF00C6FF)
        }

        Box(
            modifier = Modifier
                .size(60.dp)
                .background(accentColor.copy(alpha = 0.1f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(accentColor, CircleShape)
            )
        }

        Text(
            text = stringResource(R.string.server_files_title),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Text(
            text = when (serverState) {
                is ServerState.Starting -> stringResource(R.string.server_state_starting)
                is ServerState.Stopping -> stringResource(R.string.server_state_stopping)
                is ServerState.Error -> serverState.message
                else -> stringResource(R.string.server_state_idle)
            },
            fontSize = 14.sp,
            color = if (hasError) Color(0xFFFF5252) else Color.White.copy(alpha = 0.5f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        TvButton(
            text = if (isLoading) stringResource(R.string.server_button_starting) else stringResource(R.string.server_button_start),
            onClick = onStartServer,
            enabled = !isLoading,
            focusRequester = focusRequester,
            backgroundColor = accentColor,
            focusedColor = if (hasError) Color(0xFFFF8A80) else Color(0xFF40D8FF),
            textColor = if (isLoading || hasError) Color.White else Color(0xFF0A0D12),
            leadingIcon = if (isLoading) null else Icons.Filled.PlayArrow
        )
    }
}

@Composable
private fun TvButton(
    text: String,
    onClick: () -> Unit,
    focusRequester: FocusRequester,
    backgroundColor: Color,
    focusedColor: Color,
    textColor: Color = Color.White,
    enabled: Boolean = true,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    var isFocused by remember { mutableStateOf(false) }

    val currentBgColor by animateColorAsState(
        targetValue = if (isFocused) focusedColor else backgroundColor,
        label = "bg"
    )

    Box(
        modifier = Modifier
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
            .clip(RoundedCornerShape(8.dp))
            .background(if (enabled) currentBgColor else currentBgColor.copy(alpha = 0.3f))
            .then(
                if (isFocused) Modifier.border(2.dp, Color.White, RoundedCornerShape(8.dp))
                else Modifier
            )
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}
