package dall.app.omniflow.wear.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.wear.ui.screens.WearAboutScreen
import dall.app.omniflow.wear.ui.screens.WearFileExplorerScreen

/**
 * Pantalla principal para WEAR OS.
 * Solo explorador de archivos (sin servidor para reducir peso en reloj).
 */
@Composable
fun WearMainScreen(
    fileViewModel: LocalFileViewModel
) {
    var showAbout by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        if (showAbout) {
            WearAboutScreen(onClose = { showAbout = false })
        } else {
            WearFileExplorerScreen(
                viewModel = fileViewModel,
                onNavigateBack = { /* back handling opcional */ },
                onOpenAbout = { showAbout = true }
            )
        }
    }
}
