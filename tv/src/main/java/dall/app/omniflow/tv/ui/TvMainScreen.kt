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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dall.app.omniflow.core.model.ServerState
import dall.app.omniflow.core.utils.StorageUtils
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.tv.R
import dall.app.omniflow.tv.ui.screens.TvAboutScreen
import dall.app.omniflow.tv.ui.screens.TvFileExplorerScreen
import dall.app.omniflow.tv.ui.screens.TvHomeScreen
import dall.app.omniflow.tv.ui.screens.TvMediaLibraryScreen
import dall.app.omniflow.tv.ui.screens.TvServerScreen

private enum class TvSection { HOME, EXPLORER, IMAGES, VIDEOS, DOCUMENTS, SERVER, ABOUT }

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

    var selectedSection by rememberSaveable { mutableStateOf(TvSection.HOME) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F1A))
    ) {
        NavigationPanel(
            selected = selectedSection,
            isServerRunning = isServerRunning,
            onSelect = { selectedSection = it },
            modifier = Modifier.width(320.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1A1A2E))
                .padding(24.dp)
        ) {
            AnimatedContent(
                targetState = selectedSection,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tvContent"
            ) { section ->
                when (section) {
                    TvSection.HOME -> TvHomeScreen(
                        onNavigateToImages = { selectedSection = TvSection.IMAGES },
                        onNavigateToVideos = { selectedSection = TvSection.VIDEOS },
                        onNavigateToDocuments = { selectedSection = TvSection.DOCUMENTS },
                        onNavigateToServer = { selectedSection = TvSection.SERVER }
                    )
                    TvSection.EXPLORER -> TvFileExplorerScreen(viewModel = fileViewModel)
                    TvSection.IMAGES -> TvMediaLibraryScreen(
                        viewModel = fileViewModel,
                        title = "Imágenes",
                        extensions = StorageUtils.Extensions.IMAGES
                    )
                    TvSection.VIDEOS -> TvMediaLibraryScreen(
                        viewModel = fileViewModel,
                        title = "Videos",
                        extensions = StorageUtils.Extensions.VIDEOS
                    )
                    TvSection.DOCUMENTS -> TvMediaLibraryScreen(
                        viewModel = fileViewModel,
                        title = "Documentos",
                        extensions = StorageUtils.Extensions.DOCUMENTS
                    )
                    TvSection.SERVER -> TvServerScreen(viewModel = serverViewModel)
                    TvSection.ABOUT -> TvAboutScreen(onBack = { selectedSection = TvSection.HOME })
                }
            }
        }
    }

    LaunchedEffect(selectedSection) {
        if (selectedSection == TvSection.EXPLORER) {
            fileViewModel.loadDirectory("")
            fileViewModel.deactivateSearch()
        }
    }
}

@Composable
private fun NavigationPanel(
    selected: TvSection,
    isServerRunning: Boolean,
    onSelect: (TvSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        NavItem(TvSection.HOME, label = "Home", icon = Icons.Default.Home),
        NavItem(TvSection.EXPLORER, label = "Explorador", icon = Icons.Default.Folder),
        NavItem(TvSection.IMAGES, label = "Imágenes", icon = Icons.Default.Image),
        NavItem(TvSection.VIDEOS, label = "Videos", icon = Icons.Default.VideoLibrary),
        NavItem(TvSection.DOCUMENTS, label = "Documentos", icon = Icons.Default.Description),
        NavItem(TvSection.SERVER, label = "Servidor", icon = Icons.Default.Cloud, showIndicator = isServerRunning),
        NavItem(TvSection.ABOUT, label = stringResource(R.string.nav_about), icon = Icons.Default.Info)
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(Color(0xFF12121F))
            .padding(vertical = 24.dp, horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "OmniFlow Files",
            color = Color(0xFF00D9FF),
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = "Android TV",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 20.dp)
        )

        items.forEach { item ->
            NavItemRow(
                item = item,
                selected = item.section == selected,
                onSelect = { onSelect(item.section) }
            )
        }
    }
}

private data class NavItem(
    val section: TvSection,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val showIndicator: Boolean = false
)

@Composable
private fun NavItemRow(
    item: NavItem,
    selected: Boolean,
    onSelect: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    val bg = when {
        selected -> Color(0xFF00D9FF).copy(alpha = 0.15f)
        focused -> Color.White.copy(alpha = 0.08f)
        else -> Color.Transparent
    }
    val border = when {
        focused -> Color.White
        selected -> Color(0xFF00D9FF).copy(alpha = 0.6f)
        else -> Color.Transparent
    }
    val textColor = when {
        selected -> Color(0xFF00D9FF)
        focused -> Color.White
        else -> Color.White.copy(alpha = 0.75f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(width = 1.dp, color = border, shape = RoundedCornerShape(12.dp))
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .onKeyEvent { evt ->
                if (evt.type == KeyEventType.KeyUp && (evt.key == Key.Enter || evt.key == Key.DirectionCenter)) {
                    onSelect(); true
                } else false
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = item.icon, contentDescription = null, tint = textColor)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = item.label, color = textColor, fontWeight = FontWeight.SemiBold)
        }
        if (item.showIndicator) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(Color(0xFF00FF88), CircleShape)
            )
        }
    }
}
