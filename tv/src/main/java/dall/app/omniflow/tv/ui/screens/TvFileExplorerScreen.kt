package dall.app.omniflow.tv.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import dall.app.omniflow.core.model.FileItem
import dall.app.omniflow.core.model.isImage
import dall.app.omniflow.core.viewmodel.state.FileExplorerState
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.tv.R
import dall.app.omniflow.tv.ui.components.TvImageViewer

/**
 * Pantalla de explorador de archivos para Android TV.
 * Optimizada para navegación con D-Pad y control remoto.
 * Usa componentes de tv-foundation y tv-material.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvFileExplorerScreen(
    viewModel: LocalFileViewModel,
    showEmptyBackButton: Boolean = true
) {
    val state by viewModel.state.collectAsState()
    val focusRequester = remember { FocusRequester() }
    val context = LocalContext.current
    var imagePreview by remember { mutableStateOf<Pair<FileItem, Uri>?>(null) }

    // Manejar botón atrás del control remoto
    BackHandler(enabled = state is FileExplorerState.Success) {
        viewModel.navigateBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1A2E))
            .padding(48.dp)
    ) {
        // Header con breadcrumb
        TvBreadcrumbHeader(
            breadcrumb = viewModel.getBreadcrumb(),
            onNavigateTo = { path -> viewModel.loadDirectory(path) }
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Contenido principal
        AnimatedContent(
            targetState = state,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "content"
        ) { currentState ->
            when (currentState) {
                is FileExplorerState.Loading -> TvLoadingContent()
                is FileExplorerState.Error -> TvErrorContent(
                    message = currentState.message,
                    onRetry = { viewModel.refresh() }
                )

                is FileExplorerState.Success -> {
                    if (currentState.items.isEmpty()) {
                        TvEmptyContent(
                            onGoBack = { viewModel.navigateBack() },
                            showBackButton = showEmptyBackButton
                        )
                    } else {
                        TvFileGrid(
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
                            },
                            focusRequester = focusRequester
                        )
                    }
                }
            }
        }
    }

    imagePreview?.let { (fileItem, uri) ->
        TvImageViewer(
            imageUri = uri,
            fileName = fileItem.name,
            onClose = { imagePreview = null }
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvBreadcrumbHeader(
    breadcrumb: List<Pair<String, String>>,
    onNavigateTo: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "📁",
            fontSize = 36.sp
        )
        Spacer(modifier = Modifier.width(16.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            breadcrumb.forEachIndexed { index, (name, _) ->
                if (index > 0) {
                    Text(
                        text = "›",
                        fontSize = 24.sp,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                }
                Text(
                    text = name,
                    fontSize = if (index == breadcrumb.lastIndex) 28.sp else 22.sp,
                    fontWeight = if (index == breadcrumb.lastIndex) FontWeight.Bold else FontWeight.Normal,
                    color = if (index == breadcrumb.lastIndex) Color(0xFF00D9FF) else Color.White.copy(
                        alpha = 0.7f
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Contador de items
        Text(
            text = stringResource(R.string.explorer_navigation_hint),
            fontSize = 16.sp,
            color = Color.White.copy(alpha = 0.4f)
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvFileGrid(
    items: List<FileItem>,
    onItemClick: (FileItem) -> Unit,
    focusRequester: FocusRequester
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 200.dp),
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(items, key = { it.path }) { item ->
            TvFileCard(
                item = item,
                onClick = { onItemClick(item) },
                modifier = if (items.indexOf(item) == 0) {
                    Modifier.focusRequester(focusRequester)
                } else Modifier
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvFileCard(
    item: FileItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(160.dp),
        colors = CardDefaults.colors(
            containerColor = Color(0xFF0F0F1A),
            focusedContainerColor = Color(0xFF00D9FF).copy(alpha = 0.2f)
        ),
        shape = CardDefaults.shape(shape = RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Icono grande
            Text(
                text = getFileIcon(item),
                fontSize = 48.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Nombre del archivo
            Text(
                text = item.name,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            // Tamaño o tipo
            Text(
                text = if (item.isDirectory) stringResource(R.string.explorer_folder) else item.formattedSize,
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.5f)
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvLoadingContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                modifier = Modifier.size(64.dp),
                color = Color(0xFF00D9FF)
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.explorer_loading),
                fontSize = 24.sp,
                color = Color.White.copy(alpha = 0.7f)
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvErrorContent(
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
            Text(text = "⚠️", fontSize = 80.sp)
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = message,
                fontSize = 24.sp,
                color = Color(0xFFFF5252),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
            Card(
                onClick = onRetry,
                colors = CardDefaults.colors(containerColor = Color(0xFF00D9FF))
            ) {
                Text(
                    text = stringResource(R.string.explorer_retry),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A1A2E),
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvEmptyContent(onGoBack: () -> Unit, showBackButton: Boolean = true) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "📭", fontSize = 100.sp)
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.explorer_empty_title),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.explorer_empty_desc),
                fontSize = 20.sp,
                color = Color.White.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(32.dp))
            if (showBackButton) {
                Card(
                    onClick = onGoBack,
                    colors = CardDefaults.colors(containerColor = Color(0xFF00D9FF).copy(alpha = 0.2f))
                ) {
                    Text(
                        text = stringResource(R.string.explorer_back),
                        fontSize = 20.sp,
                        color = Color(0xFF00D9FF),
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp)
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
        "kt", "java" -> "☕"
        "py" -> "🐍"
        "js", "ts" -> "🟨"
        "html", "htm" -> "🌐"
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
