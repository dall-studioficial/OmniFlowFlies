package dall.app.omniflow.wear.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import dall.app.omniflow.core.model.ServerState
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.wear.ui.screens.WearFileExplorerScreen
import dall.app.omniflow.wear.ui.screens.WearServerScreen

/**
 * Pantalla principal para WEAR OS.
 * Contiene navegación simple entre Explorador y Servidor.
 * Diseño ultra minimalista para pantallas pequeñas.
 */
@Composable
fun WearMainScreen(
    serverViewModel: ServerViewModel,
    fileViewModel: LocalFileViewModel
) {
    val serverState by serverViewModel.serverState.collectAsState()
    val isServerRunning = serverState is ServerState.Running

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Contenido principal
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.fillMaxSize(),
            label = "tabContent"
        ) { tab ->
            when (tab) {
                0 -> WearFileExplorerScreen(
                    viewModel = fileViewModel,
                    onNavigateBack = { /* Back handling */ }
                )

                1 -> WearServerScreen(viewModel = serverViewModel)
            }
        }

        // Barra de navegación inferior (siempre visible)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Botón Explorador
                WearNavButton(
                    icon = "📁",
                    label = "Arch",
                    isSelected = selectedTab == 0,
                    showIndicator = false,
                    onClick = { selectedTab = 0 }
                )

                // Botón Servidor
                WearNavButton(
                    icon = "📡",
                    label = "Srv",
                    isSelected = selectedTab == 1,
                    showIndicator = isServerRunning,
                    onClick = { selectedTab = 1 }
                )
            }
        }
    }
}

@Composable
private fun WearNavButton(
    icon: String,
    label: String,
    isSelected: Boolean,
    showIndicator: Boolean,
    onClick: () -> Unit
) {
    Box {
        Button(
            onClick = onClick,
            modifier = Modifier.size(48.dp),
            colors = ButtonDefaults.buttonColors(
                backgroundColor = if (isSelected)
                    MaterialTheme.colors.primary.copy(alpha = 0.3f)
                else
                    Color(0xFF2A2A3E)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = icon,
                    fontSize = 16.sp
                )
                Text(
                    text = label,
                    fontSize = 8.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colors.primary else Color.White.copy(alpha = 0.6f)
                )
            }
        }

        // Indicador de servidor activo
        if (showIndicator) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(Color(0xFF00FF88), CircleShape)
                    .align(Alignment.TopEnd)
            )
        }
    }
}
