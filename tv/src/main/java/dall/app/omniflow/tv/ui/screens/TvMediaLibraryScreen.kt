package dall.app.omniflow.tv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dall.app.omniflow.core.viewmodel.state.FileExplorerState
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.tv.ui.screens.TvFileExplorerScreen

/**
 * Pantalla de biblioteca de medios (Imágenes/Videos/Documentos) para TV.
 * Reutiliza el FileViewModel aplicando filtro por extensiones, igual que en Mobile.
 */
@Composable
fun TvMediaLibraryScreen(
    viewModel: LocalFileViewModel,
    title: String,
    extensions: List<String>
) {
    // Al entrar, aplicamos filtro y cargamos carpetas con esas extensiones
    LaunchedEffect(extensions) {
        val mediaName = title.lowercase()
        viewModel.showFoldersWithExtensions(extensions, mediaName)
    }

    val state by viewModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1A2E))
            .padding(16.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = title,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        // Reutilizamos la pantalla del explorador para renderizar la lista actual del ViewModel
        // (ya filtrada por extensiones)
        when (state) {
            is FileExplorerState.Loading -> {
                Text(text = "Cargando...", color = Color.White.copy(alpha = 0.7f))
            }
            else -> TvFileExplorerScreen(viewModel = viewModel, showEmptyBackButton = false)
        }
    }
}
