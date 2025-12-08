package dall.app.omniflow.tv.ui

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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Tab
import androidx.tv.material3.TabRow
import androidx.tv.material3.Text
import dall.app.omniflow.core.model.ServerState
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.tv.ui.screens.TvFileExplorerScreen
import dall.app.omniflow.tv.ui.screens.TvServerScreen

/**
 * Pantalla principal para ANDROID TV.
 * Contiene navegación con tabs entre Explorador y Servidor.
 * Diseñada para navegación con D-Pad y control remoto.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvMainScreen(
    serverViewModel: ServerViewModel,
    fileViewModel: LocalFileViewModel
) {
    val serverState by serverViewModel.serverState.collectAsState()
    val isServerRunning = serverState is ServerState.Running

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("📁 Explorador", "📡 Servidor")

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
                    fontSize = 40.sp
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "OmniFlow Files",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF00D9FF)
                    )
                    Text(
                        text = "Gestor de Archivos para TV",
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                }
            }

            // Tabs de navegación
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    modifier = Modifier.width(400.dp)
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onFocus = { selectedTab = index },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = title,
                                    fontSize = 18.sp,
                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selectedTab == index) Color(0xFF00D9FF) else Color.White
                                )
                                // Indicador de servidor activo
                                if (index == 1 && isServerRunning) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .background(Color(0xFF00FF88), CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }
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
                0 -> TvFileExplorerScreen(viewModel = fileViewModel)
                1 -> TvServerScreen(viewModel = serverViewModel)
            }
        }
    }
}
