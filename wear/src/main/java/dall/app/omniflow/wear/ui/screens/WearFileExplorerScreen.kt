package dall.app.omniflow.wear.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Card
import androidx.wear.compose.material.CardDefaults
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import dall.app.omniflow.core.model.FileItem
import dall.app.omniflow.core.model.isImage
import dall.app.omniflow.core.viewmodel.state.FileExplorerState
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.wear.R
import dall.app.omniflow.wear.ui.components.WearImageViewer

/**
 * Pantalla de explorador de archivos para Wear OS.
 * Diseño ultra minimalista optimizado para pantallas pequeñas y redondas.
 * Usa ScalingLazyColumn para el efecto de escalado característico de Wear.
 */
@Composable
fun WearFileExplorerScreen(
    viewModel: LocalFileViewModel,
    onNavigateBack: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val listState = rememberScalingLazyListState()
    val context = LocalContext.current
    var imagePreview by remember { mutableStateOf<Pair<FileItem, Uri>?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        when (val currentState = state) {
            is FileExplorerState.Loading -> WearLoadingContent()
            is FileExplorerState.Error -> WearErrorContent(
                message = currentState.message,
                onRetry = { viewModel.refresh() }
            )

            is FileExplorerState.Success -> {
                if (currentState.items.isEmpty()) {
                    WearEmptyContent(onGoBack = { viewModel.navigateBack() })
                } else {
                    ScalingLazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Header con ruta actual
                        item {
                            WearPathHeader(
                                path = viewModel.getCurrentPathDisplay(),
                                canGoBack = currentState.parentPath != null,
                                onGoBack = { viewModel.navigateBack() },
                                onOpenAbout = onOpenAbout
                            )
                        }

                        // Lista de archivos
                        items(currentState.items, key = { it.path }) { item ->
                            WearFileItem(
                                item = item,
                                onClick = {
                                    if (item.isDirectory) {
                                        viewModel.navigateTo(item)
                                    } else {
                                        val uri = buildFileUri(context, viewModel, item)
                                        if (uri != null && item.isImage()) {
                                            imagePreview = item to uri
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    imagePreview?.let { (fileItem, uri) ->
        WearImageViewer(
            imageUri = uri,
            fileName = fileItem.name,
            onClose = { imagePreview = null }
        )
    }
}

@Composable
private fun WearPathHeader(
    path: String,
    canGoBack: Boolean,
    onGoBack: () -> Unit,
    onOpenAbout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "📁 $path",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colors.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        if (canGoBack) {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onGoBack,
                modifier = Modifier.size(width = 80.dp, height = 28.dp),
                colors = ButtonDefaults.secondaryButtonColors()
            ) {
                Text(
                    text = "← Atrás",
                    fontSize = 10.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Chip(
            onClick = onOpenAbout,
            colors = ChipDefaults.secondaryChipColors(),
            label = { Text(text = stringResource(R.string.nav_about), fontSize = 10.sp) }
        )
    }
}

@Composable
private fun WearFileItem(
    item: FileItem,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        backgroundPainter = CardDefaults.cardBackgroundPainter(
            startBackgroundColor = if (item.isDirectory)
                Color(0xFF00D9FF).copy(alpha = 0.15f)
            else
                Color(0xFF2A2A3E)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icono
            Text(
                text = getFileIcon(item),
                fontSize = 20.sp
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (item.isDirectory) "Carpeta" else item.formattedSize,
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.5f)
                )
            }

            // Flecha si es carpeta
            if (item.isDirectory) {
                Text(
                    text = "›",
                    fontSize = 16.sp,
                    color = MaterialTheme.colors.primary
                )
            }
        }
    }
}

@Composable
private fun WearLoadingContent() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(32.dp),
            indicatorColor = MaterialTheme.colors.primary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Cargando...",
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun WearErrorContent(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(16.dp)
    ) {
        Text(
            text = "⚠️",
            fontSize = 32.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Error",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFF5252)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier.size(width = 80.dp, height = 32.dp)
        ) {
            Text(text = "Reintentar", fontSize = 10.sp)
        }
    }
}

@Composable
private fun WearEmptyContent(onGoBack: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "📭",
            fontSize = 40.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Vacío",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = onGoBack,
            modifier = Modifier.size(width = 80.dp, height = 32.dp),
            colors = ButtonDefaults.secondaryButtonColors()
        ) {
            Text(text = "← Volver", fontSize = 10.sp)
        }
    }
}

/**
 * Obtiene el emoji del icono según el tipo de archivo.
 */
private fun getFileIcon(item: FileItem): String {
    if (item.isDirectory) return "📁"
    return when (item.extension?.lowercase()) {
        "jpg", "jpeg", "png", "gif", "webp" -> "🖼️"
        "mp4", "mkv", "avi", "mov" -> "🎬"
        "mp3", "wav", "flac", "aac" -> "🎵"
        "pdf" -> "📕"
        "doc", "docx", "txt" -> "📝"
        "zip", "rar", "7z" -> "📦"
        "apk" -> "📱"
        else -> "📄"
    }
}

private fun buildFileUri(
    context: android.content.Context,
    viewModel: LocalFileViewModel,
    item: FileItem
): Uri? {
    val file = viewModel.getFile(item.path) ?: return null
    return try {
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    } catch (_: Exception) {
        null
    }
}
