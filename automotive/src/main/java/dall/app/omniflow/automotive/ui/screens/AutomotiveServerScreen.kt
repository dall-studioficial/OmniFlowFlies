package dall.app.omniflow.automotive.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dall.app.omniflow.automotive.R
import dall.app.omniflow.automotive.ui.components.QrCodeImage
import dall.app.omniflow.core.model.ServerState
import dall.app.omniflow.core.viewmodel.ServerViewModel

@Composable
fun AutomotiveServerScreen(viewModel: ServerViewModel) {
    val serverState by viewModel.serverState.collectAsState()
    val isWifiConnected by viewModel.isWifiConnected.collectAsState()
    val scrollState = rememberScrollState()
    val isParked = remember { mutableStateOf(true) }
    val isRunning = serverState is ServerState.Running
    val isLoading = serverState is ServerState.Starting || serverState is ServerState.Stopping

    val indicatorColor by animateColorAsState(
        targetValue = when {
            isRunning -> Color(0xFF00E676)
            serverState is ServerState.Error -> Color(0xFFFF5252)
            isLoading -> Color(0xFFFFC400)
            else -> MaterialTheme.colorScheme.outline
        },
        label = "serverIndicator"
    )

    val statusTextRes = when (serverState) {
        is ServerState.Running -> R.string.server_status_active
        is ServerState.Starting -> R.string.server_status_starting
        is ServerState.Stopping -> R.string.server_status_stopping
        is ServerState.Error -> R.string.server_status_error
        else -> R.string.server_status_stopped
    }

    val subtitle = when (serverState) {
        is ServerState.Error -> (serverState as ServerState.Error).message
        else -> stringResource(R.string.server_subtitle)
    }

    LaunchedEffect(Unit) {
        viewModel.checkNetworkStatus()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            ServerHeroCard(
                statusText = stringResource(statusTextRes),
                subtitle = subtitle,
                indicatorColor = indicatorColor,
                isWifiConnected = isWifiConnected,
                onRefreshNetwork = { viewModel.checkNetworkStatus() }
            )

            AnimatedVisibility(visible = !isParked.value, enter = fadeIn(), exit = fadeOut()) {
                VehicleWarningCard(
                    title = stringResource(R.string.server_warning_vehicle_title),
                    message = stringResource(R.string.server_warning_vehicle_message)
                )
            }

            AnimatedVisibility(visible = !isWifiConnected, enter = fadeIn(), exit = fadeOut()) {
                WifiWarningCard(message = stringResource(R.string.server_warning_wifi_message))
            }

            ServerDetailsSection(serverState = serverState)

            ServerActionButtons(
                isRunning = isRunning,
                isLoading = isLoading,
                onToggle = { viewModel.toggleServer() },
                onRefreshNetwork = { viewModel.checkNetworkStatus() }
            )

            ServerTipsCard()
        }
    }
}

@Composable
private fun ServerHeroCard(
    statusText: String,
    subtitle: String,
    indicatorColor: Color,
    isWifiConnected: Boolean,
    onRefreshNetwork: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(32.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            Color.Transparent
                        )
                    )
                )
                .padding(28.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = stringResource(R.string.server_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .background(indicatorColor, CircleShape)
                    )
                    Text(
                        text = statusText,
                        fontWeight = FontWeight.SemiBold,
                        color = indicatorColor,
                        letterSpacing = 1.sp
                    )
                }
                NetworkBadge(isWifiConnected = isWifiConnected, onRefresh = onRefreshNetwork)
            }
        }
    }
}

@Composable
private fun NetworkBadge(isWifiConnected: Boolean, onRefresh: () -> Unit) {
    val (iconTint, label) = if (isWifiConnected) {
        Color(0xFF00E676) to stringResource(R.string.server_network_connected)
    } else {
        MaterialTheme.colorScheme.error to stringResource(R.string.server_network_disconnected)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(iconTint.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = Icons.Default.Wifi, contentDescription = null, tint = iconTint)
            }
            Column {
                Text(text = stringResource(R.string.server_network_label), style = MaterialTheme.typography.labelSmall)
                Text(text = label, fontWeight = FontWeight.SemiBold, color = iconTint)
            }
        }
        OutlinedButton(onClick = onRefresh, shape = RoundedCornerShape(20.dp)) {
            Icon(imageVector = Icons.Default.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.widthIn(min = 8.dp))
            Text(text = stringResource(R.string.server_network_refresh))
        }
    }
}

@Composable
private fun ServerDetailsSection(serverState: ServerState) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = stringResource(R.string.server_details_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        when (serverState) {
            is ServerState.Running -> RunningDetails(serverState)
            is ServerState.Error -> ErrorDetails(message = serverState.message)
            else -> IdleDetails()
        }
    }
}

@Composable
private fun RunningDetails(serverState: ServerState.Running) {
    val configuration = LocalConfiguration.current
    val stacked = configuration.screenWidthDp < 1280

    if (stacked) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            UrlCard(url = serverState.url)
            QrCard(url = serverState.url)
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UrlCard(url = serverState.url, modifier = Modifier.weight(1f))
            QrCard(url = serverState.url, modifier = Modifier.weight(0.9f))
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
        ServerInfoChip(
            label = stringResource(R.string.server_details_ip_label),
            value = serverState.ipAddress,
            modifier = Modifier.weight(1f)
        )
        ServerInfoChip(
            label = stringResource(R.string.server_details_port_label),
            value = serverState.port.toString(),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun UrlCard(url: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = stringResource(R.string.server_details_url_label), style = MaterialTheme.typography.labelMedium)
            Text(
                text = url,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                fontSize = 28.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.server_details_url_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QrCard(url: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = stringResource(R.string.server_qr_label), style = MaterialTheme.typography.labelMedium)
            QrCodeImage(content = url, size = 220.dp)
            Text(
                text = stringResource(R.string.server_details_qr_hint),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ErrorDetails(message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.server_status_error),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Text(text = message, color = MaterialTheme.colorScheme.onErrorContainer)
        }
    }
}

@Composable
private fun IdleDetails() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                text = stringResource(R.string.server_details_empty_message),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ServerInfoChip(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(text = label.uppercase(), style = MaterialTheme.typography.labelSmall)
            Text(text = value, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ServerActionButtons(
    isRunning: Boolean,
    isLoading: Boolean,
    onToggle: () -> Unit,
    onRefreshNetwork: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = stringResource(R.string.server_actions_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val primaryLabel = when {
                isLoading -> stringResource(R.string.server_action_loading)
                isRunning -> stringResource(R.string.server_action_stop)
                else -> stringResource(R.string.server_action_start)
            }
            Button(
                onClick = onToggle,
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(text = primaryLabel, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onRefreshNetwork,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Icon(imageVector = Icons.Default.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.widthIn(min = 8.dp))
                Text(text = stringResource(R.string.server_action_refresh_network))
            }
        }
    }
}

@Composable
private fun ServerTipsCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.server_tips_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            TipRow(text = stringResource(R.string.server_tip_same_network))
            TipRow(text = stringResource(R.string.server_tip_keep_awake))
            TipRow(text = stringResource(R.string.server_tip_share_qr))
        }
    }
}

@Composable
private fun TipRow(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(text = text, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun VehicleWarningCard(title: String, message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
            Column {
                Text(text = title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                Text(text = message, color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
    }
}

@Composable
private fun WifiWarningCard(message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = Icons.Default.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(text = message, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
