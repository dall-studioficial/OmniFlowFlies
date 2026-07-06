package dall.app.omniflow.automotive.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import dall.app.omniflow.core.model.FileItem
import dall.app.omniflow.core.model.isImage
import dall.app.omniflow.core.viewmodel.state.FileExplorerState
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.automotive.ui.components.AutoImageViewer

/**
 * Pantalla de explorador de archivos para Android Automotive.
 * Diseño con elementos EXTRA GRANDES y alto contraste para usar en vehículos.
 * Solo funciona cuando el vehículo está estacionado (Parked App).
 */
@Composable
fun AutomotiveFileExplorerScreen(
    viewModel: LocalFileViewModel,
    showEmptyBackButton: Boolean = true
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var imagePreview by remember { mutableStateOf<Pair<FileItem, Uri>?>(null) }

    // Manejar botón atrás
    BackHandler(enabled = state is FileExplorerState.Success) {
        viewModel.navigateBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
    ) {
        // Header con navegación
        AutomotiveExplorerHeader(
            path = viewModel.getCurrentPathDisplay(),
            canGoBack = (state as? FileExplorerState.Success)?.parentPath != null,
            onGoBack = { viewModel.navigateBack() },
            onRefresh = { viewModel.refresh() }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Contenido
        AnimatedContent(
            targetState = state,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.fillMaxSize(),
            label = "content"
        ) { currentState ->
            when (currentState) {
                is FileExplorerState.Loading -> AutomotiveLoadingContent()
                is FileExplorerState.Error -> AutomotiveErrorContent(
                    message = currentState.message,
                    onRetry = { viewModel.refresh() }
                )

                is FileExplorerState.Success -> {
                    if (currentState.items.isEmpty()) {
                        AutomotiveEmptyContent(
                            onGoBack = { viewModel.navigateBack() },
                            showBackButton = showEmptyBackButton
                        )
                    } else {
                        AutomotiveFileList(
                            items = currentState.items,
                            onItemClick = { item ->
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

    imagePreview?.let { (fileItem, uri) ->
        AutoImageViewer(
            imageUri = uri,
            fileName = fileItem.name,
            onClose = { imagePreview = null }
        )
    }
}

@Composable
private fun AutomotiveExplorerHeader(
    path: String,
    canGoBack: Boolean,
    onGoBack: () -> Unit,
    onRefresh: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (canGoBack) {
                IconButton(
                    onClick = onGoBack,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            Text(
                text = "📁",
                fontSize = 36.sp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = path,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(
            onClick = onRefresh,
            modifier = Modifier.size(56.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Refrescar",
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
private fun AutomotiveFileList(
    items: List<FileItem>,
    onItemClick: (FileItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items, key = { it.path }) { item ->
            AutomotiveFileItem(
                item = item,
                onClick = { onItemClick(item) }
            )
        }
    }
}

@Composable
private fun AutomotiveFileItem(
    item: FileItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (item.isDirectory)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            else
                MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icono grande
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(
                        color = getFileColor(item).copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = getFileIcon(item),
                    fontSize = 32.sp
                )
            }

            Spacer(modifier = Modifier.width(20.dp))

            // Info del archivo
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (item.isDirectory) "Carpeta" else item.formattedSize,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }

            // Flecha para carpetas
            if (item.isDirectory) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun AutomotiveLoadingContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                modifier = Modifier.size(64.dp),
                strokeWidth = 6.dp
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Cargando archivos...",
                fontSize = 24.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun AutomotiveErrorContent(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                text = "⚠️",
                fontSize = 80.sp
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = message,
                fontSize = 24.sp,
                color = Color(0xFFFF5252),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "Reintentar",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AutomotiveEmptyContent(onGoBack: () -> Unit, showBackButton: Boolean = true) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "📭",
                fontSize = 100.sp
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Carpeta vacía",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "No hay archivos en esta ubicación",
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(32.dp))
            if (showBackButton) {
                Button(
                    onClick = onGoBack,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        text = "← Volver",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

/**
 * Obtiene el emoji del icono según el tipo de archivo.
 */
private fun getFileIcon(item: FileItem): String {
    if (item.isDirectory) return "📁"
    return when (item.extension?.lowercase()) {
        "jpg", "jpeg", "png", "gif", "webp", "bmp" -> "🖼️"
        "mp4", "mkv", "avi", "mov", "wmv" -> "🎬"
        "mp3", "wav", "flac", "aac", "ogg" -> "🎵"
        "pdf" -> "📕"
        "doc", "docx", "txt", "rtf" -> "📝"
        "xls", "xlsx", "csv" -> "📊"
        "zip", "rar", "7z", "tar" -> "📦"
        "apk" -> "📱"
        else -> "📄"
    }
}

/**
 * Obtiene el color según el tipo de archivo.
 */
private fun getFileColor(item: FileItem): Color {
    if (item.isDirectory) return Color(0xFF4FC3F7)
    return when (item.extension?.lowercase()) {
        "jpg", "jpeg", "png", "gif", "webp" -> Color(0xFF66BB6A)
        "mp4", "mkv", "avi", "mov" -> Color(0xFFEF5350)
        "mp3", "wav", "flac", "aac" -> Color(0xFFAB47BC)
        "pdf" -> Color(0xFFE53935)
        "doc", "docx", "txt" -> Color(0xFF42A5F5)
        "zip", "rar", "7z" -> Color(0xFFFFCA28)
        else -> Color(0xFF78909C)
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
