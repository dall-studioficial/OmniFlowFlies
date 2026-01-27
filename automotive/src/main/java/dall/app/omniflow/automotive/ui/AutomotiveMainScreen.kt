package dall.app.omniflow.automotive.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.MaterialTheme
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
import dall.app.omniflow.automotive.R
import dall.app.omniflow.automotive.ui.screens.AutomotiveAboutScreen
import dall.app.omniflow.automotive.ui.screens.AutomotiveFileExplorerScreen
import dall.app.omniflow.automotive.ui.screens.AutomotiveHomeScreen
import dall.app.omniflow.automotive.ui.screens.AutomotiveMediaLibraryScreen
import dall.app.omniflow.automotive.ui.screens.AutomotiveServerScreen
import dall.app.omniflow.core.model.ServerState
import dall.app.omniflow.core.utils.StorageUtils
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.ServerViewModel

private enum class AutoSection { HOME, EXPLORER, IMAGES, VIDEOS, DOCUMENTS, SERVER, ABOUT }

/**
 * Pantalla principal para ANDROID AUTOMOTIVE OS.
 * Contiene navegación entre Explorador y Servidor.
 * Diseño con elementos EXTRA GRANDES y alto contraste para usar en vehículos.
 */
@Composable
fun AutomotiveMainScreen(
    serverViewModel: ServerViewModel,
    fileViewModel: LocalFileViewModel
) {
    val serverState by serverViewModel.serverState.collectAsState()
    val isServerRunning = serverState is ServerState.Running

    var selectedSection by rememberSaveable { mutableStateOf(AutoSection.HOME) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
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
                .background(MaterialTheme.colorScheme.surface)
                .padding(24.dp)
        ) {
            AnimatedContent(
                targetState = selectedSection,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "autoContent"
            ) { section ->
                when (section) {
                    AutoSection.HOME -> AutomotiveHomeScreen(
                        serverViewModel = serverViewModel,
                        onNavigateToExplorer = { selectedSection = AutoSection.EXPLORER },
                        onNavigateToImages = { selectedSection = AutoSection.IMAGES },
                        onNavigateToVideos = { selectedSection = AutoSection.VIDEOS },
                        onNavigateToDocuments = { selectedSection = AutoSection.DOCUMENTS },
                        onNavigateToServer = { selectedSection = AutoSection.SERVER }
                    )
                    AutoSection.EXPLORER -> AutomotiveFileExplorerScreen(viewModel = fileViewModel)
                    AutoSection.IMAGES -> AutomotiveMediaLibraryScreen(
                        viewModel = fileViewModel,
                        title = stringResource(R.string.nav_images),
                        extensions = StorageUtils.Extensions.IMAGES
                    )
                    AutoSection.VIDEOS -> AutomotiveMediaLibraryScreen(
                        viewModel = fileViewModel,
                        title = stringResource(R.string.nav_videos),
                        extensions = StorageUtils.Extensions.VIDEOS
                    )
                    AutoSection.DOCUMENTS -> AutomotiveMediaLibraryScreen(
                        viewModel = fileViewModel,
                        title = stringResource(R.string.nav_documents),
                        extensions = StorageUtils.Extensions.DOCUMENTS
                    )
                    AutoSection.SERVER -> AutomotiveServerScreen(viewModel = serverViewModel)
                    AutoSection.ABOUT -> AutomotiveAboutScreen(onBack = { selectedSection = AutoSection.HOME })
                }
            }
        }
    }

    LaunchedEffect(selectedSection) {
        if (selectedSection == AutoSection.EXPLORER) {
            fileViewModel.loadDirectory("")
            fileViewModel.deactivateSearch()
        }
    }
}

@Composable
private fun NavigationPanel(
    selected: AutoSection,
    isServerRunning: Boolean,
    onSelect: (AutoSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        NavItem(AutoSection.HOME, stringResource(R.string.nav_home), Icons.Default.Home),
        NavItem(AutoSection.EXPLORER, stringResource(R.string.nav_explorer), Icons.Default.Folder),
        NavItem(AutoSection.IMAGES, stringResource(R.string.nav_images), Icons.Default.Image),
        NavItem(AutoSection.VIDEOS, stringResource(R.string.nav_videos), Icons.Default.VideoLibrary),
        NavItem(AutoSection.DOCUMENTS, stringResource(R.string.nav_documents), Icons.Default.Description),
        NavItem(AutoSection.SERVER, stringResource(R.string.nav_server), Icons.Default.Cloud, showIndicator = isServerRunning),
        NavItem(AutoSection.ABOUT, stringResource(R.string.nav_about), Icons.Default.Info)
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 24.dp, horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.app_name),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = "Automotive",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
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
    val section: AutoSection,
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
        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        focused -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        else -> Color.Transparent
    }
    val border = when {
        focused -> MaterialTheme.colorScheme.onSurface
        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
        else -> Color.Transparent
    }
    val textColor = when {
        selected -> MaterialTheme.colorScheme.primary
        focused -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
    }

    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(width = 1.dp, color = border, shape = RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interaction,
                indication = null
            ) { onSelect() }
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
