package dall.app.omniflow.tv.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dall.app.omniflow.core.model.ServerState
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.tv.ui.screens.TvFileExplorerScreen
import dall.app.omniflow.tv.ui.screens.TvHomeScreen
import dall.app.omniflow.tv.ui.screens.TvServerScreen

/**
 * Pantalla principal para ANDROID TV.
 * Navegación con tabs entre Home, Explorador y Servidor.
 * Los tabs solo cambian con OK/Enter, no con el foco.
 */
@Composable
fun TvMainScreen(
    serverViewModel: ServerViewModel,
    fileViewModel: LocalFileViewModel
) {
    val serverState by serverViewModel.serverState.collectAsState()
    val isServerRunning = serverState is ServerState.Running

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1A2E))
    ) {
        // Header con título y tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0F0F1A))
                .padding(horizontal = 48.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Logo y título
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "🗂️",
                    fontSize = 32.sp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "OmniFlow Files",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF00D9FF)
                    )
                    Text(
                        text = "Gestor de Archivos",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                }
            }

            // Tabs de navegación personalizados
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvTab(
                    text = "🏠 Home",
                    isSelected = selectedTab == 0,
                    showIndicator = false,
                    onClick = { selectedTab = 0 }
                )
                TvTab(
                    text = "📁 Explorador",
                    isSelected = selectedTab == 1,
                    showIndicator = false,
                    onClick = { selectedTab = 1 }
                )
                TvTab(
                    text = "📡 Servidor",
                    isSelected = selectedTab == 2,
                    showIndicator = isServerRunning,
                    onClick = { selectedTab = 2 }
                )
            }
        }

        // Contenido según tab seleccionado
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.fillMaxSize(),
            label = "tabContent"
        ) { tab ->
            when (tab) {
                0 -> TvHomeScreen(
                    // TODO: Implementar navegación a bibliotecas específicas en futuras versiones
                    // Por ahora, estas pantallas no existen en el módulo TV
                    onNavigateToImages = { /* Pendiente: crear TvImagesScreen */ },
                    onNavigateToVideos = { /* Pendiente: crear TvVideosScreen */ },
                    onNavigateToDocuments = { /* Pendiente: crear TvDocumentsScreen */ },
                    onNavigateToServer = { selectedTab = 2 }
                )
                1 -> TvFileExplorerScreen(viewModel = fileViewModel)
                2 -> TvServerScreen(viewModel = serverViewModel)
            }
        }
    }
}

/**
 * Tab personalizado para TV.
 * Solo cambia de pantalla al presionar OK/Enter, NO al recibir foco.
 */
@Composable
private fun TvTab(
    text: String,
    isSelected: Boolean,
    showIndicator: Boolean,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    val backgroundColor = when {
        isSelected -> Color(0xFF00D9FF).copy(alpha = 0.15f)
        isFocused -> Color.White.copy(alpha = 0.1f)
        else -> Color.Transparent
    }

    val borderColor = when {
        isFocused -> Color.White
        isSelected -> Color(0xFF00D9FF).copy(alpha = 0.5f)
        else -> Color.Transparent
    }

    val textColor = when {
        isSelected -> Color(0xFF00D9FF)
        isFocused -> Color.White
        else -> Color.White.copy(alpha = 0.7f)
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(8.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.Enter || event.key == Key.DirectionCenter)
                ) {
                    onClick()
                    true
                } else false
            }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = text,
                fontSize = 16.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = textColor
            )
            // Indicador de servidor activo
            if (showIndicator) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(Color(0xFF00FF88), CircleShape)
                )
            }
        }
    }
}
