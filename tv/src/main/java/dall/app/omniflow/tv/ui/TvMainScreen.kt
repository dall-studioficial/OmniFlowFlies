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
 * Barra lateral compacta para mejor aprovechamiento de pantalla.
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
            modifier = Modifier.width(260.dp) // Reducido de 320dp a 260dp
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1A1A2E))
                .padding(20.dp) // Reducido de 24dp para ganar espacio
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
                        title = stringResource(R.string.nav_images_es),
                        extensions = StorageUtils.Extensions.IMAGES
                    )
                    TvSection.VIDEOS -> TvMediaLibraryScreen(
                        viewModel = fileViewModel,
                        title = stringResource(R.string.nav_videos),
                        extensions = StorageUtils.Extensions.VIDEOS
                    )
                    TvSection.DOCUMENTS -> TvMediaLibraryScreen(
                        viewModel = fileViewModel,
                        title = stringResource(R.string.nav_documents_es),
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
        NavItem(TvSection.HOME, label = stringResource(R.string.nav_home_es), icon = Icons.Default.Home),
        NavItem(TvSection.EXPLORER, label = stringResource(R.string.nav_explorer), icon = Icons.Default.Folder),
        NavItem(TvSection.IMAGES, label = stringResource(R.string.nav_photos), icon = Icons.Default.Image),
        NavItem(TvSection.VIDEOS, label = stringResource(R.string.nav_videos), icon = Icons.Default.VideoLibrary),
        NavItem(TvSection.DOCUMENTS, label = stringResource(R.string.nav_docs), icon = Icons.Default.Description),
        NavItem(TvSection.SERVER, label = stringResource(R.string.nav_server_es), icon = Icons.Default.Cloud, showIndicator = isServerRunning),
        NavItem(TvSection.ABOUT, label = stringResource(R.string.nav_about_label), icon = Icons.Default.Info)
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(Color(0xFF0D0D16)) // Ligeramente más oscuro
            .padding(vertical = 20.dp, horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp) // Más compacto
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)) {
            Text(
                text = stringResource(R.string.app_title),
                color = Color(0xFF00D9FF),
                fontWeight = FontWeight.Black,
                fontSize = 20.sp,
                letterSpacing = 1.sp
            )
            Text(
                text = stringResource(R.string.app_subtitle),
                color = Color.White.copy(alpha = 0.4f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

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
        selected -> Color(0xFF00D9FF).copy(alpha = 0.12f)
        focused -> Color.White.copy(alpha = 0.05f)
        else -> Color.Transparent
    }
    val border = when {
        focused -> Color.White.copy(alpha = 0.8f)
        selected -> Color(0xFF00D9FF).copy(alpha = 0.4f)
        else -> Color.Transparent
    }
    val textColor = when {
        selected -> Color(0xFF00D9FF)
        focused -> Color.White
        else -> Color.White.copy(alpha = 0.6f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(width = 1.dp, color = border, shape = RoundedCornerShape(10.dp))
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .onKeyEvent { evt ->
                if (evt.type == KeyEventType.KeyUp && (evt.key == Key.Enter || evt.key == Key.DirectionCenter)) {
                    onSelect(); true
                } else false
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = item.icon, 
            contentDescription = null, 
            tint = textColor,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = item.label, 
            color = textColor, 
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
        if (item.showIndicator) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(Color(0xFF00FF88), CircleShape)
            )
        }
    }
}
