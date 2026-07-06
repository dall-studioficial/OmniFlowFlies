package dall.app.omniflow.automotive.ui.screens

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

/**
 * Pantalla de bibliotecas (Imágenes/Videos/Documentos) para Automotive.
 * Reutiliza el explorador aplicando filtro por extensiones, igual que Mobile/TV.
 */
@Composable
fun AutomotiveMediaLibraryScreen(
    viewModel: LocalFileViewModel,
    title: String,
    extensions: List<String>
) {
    LaunchedEffect(extensions) {
        val mediaName = title.lowercase()
        viewModel.showFoldersWithExtensions(extensions, mediaName)
    }

    val state by viewModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F1115))
            .padding(16.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        when (state) {
            is FileExplorerState.Loading -> Text(
                text = "Cargando...",
                color = Color.White.copy(alpha = 0.7f)
            )
            else -> AutomotiveFileExplorerScreen(viewModel = viewModel, showEmptyBackButton = false)
        }
    }
}

