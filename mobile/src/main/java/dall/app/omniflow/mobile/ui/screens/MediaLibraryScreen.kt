package dall.app.omniflow.mobile.ui.screens

import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dall.app.omniflow.mobile.R
import androidx.core.content.FileProvider
import dall.app.omniflow.core.model.FileItem
import dall.app.omniflow.core.model.isImage
import dall.app.omniflow.core.utils.StorageUtils
import dall.app.omniflow.core.viewmodel.state.FileExplorerState
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.state.ViewType
import dall.app.omniflow.mobile.ui.components.FileGridItem
import dall.app.omniflow.mobile.ui.components.FileListItem
import dall.app.omniflow.mobile.ui.components.FullscreenImageViewer
import dall.app.omniflow.mobile.ui.utils.isTablet
import kotlinx.coroutines.launch

/**
 * Pantalla para mostrar bibliotecas de medios (Imágenes, Videos, etc.).
 * Muestra todas las carpetas que contienen archivos del tipo especificado.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaLibraryScreen(
    viewModel: LocalFileViewModel,
    title: String,
    extensions: List<String>,
    snackbarHostState: SnackbarHostState,
    onOpenDrawer: () -> Unit
) {
    var imagePreview by remember { mutableStateOf<Pair<FileItem, Uri>?>(null) }
    val state by viewModel.state.collectAsState()
    val viewType by viewModel.viewType.collectAsState()
    val isSearchActive by viewModel.isSearchActive.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val isTabletDevice = isTablet()

    // Cargar carpetas con el tipo de archivo especificado al entrar
    LaunchedEffect(Unit) {
        val mediaTypeName = when {
            extensions == StorageUtils.Extensions.IMAGES -> "imágenes"
            extensions == StorageUtils.Extensions.VIDEOS -> "videos"
            extensions == StorageUtils.Extensions.DOCUMENTS -> "documentos"
            else -> "archivos"
        }
        viewModel.showFoldersWithExtensions(extensions, mediaTypeName)
    }

    // Manejar botón atrás SOLO cuando NO estamos en el nivel raíz
    val currentState = state as? FileExplorerState.Success
    val isAtRoot = currentState?.currentPath?.startsWith("Carpetas con") == true
    
    BackHandler(enabled = state is FileExplorerState.Success && !isAtRoot) {
        // Desde cualquier carpeta dentro de la vista filtrada, SIEMPRE volver a la vista raíz filtrada
        val mediaTypeName = when {
            extensions == StorageUtils.Extensions.IMAGES -> "imágenes"
            extensions == StorageUtils.Extensions.VIDEOS -> "videos"
            extensions == StorageUtils.Extensions.DOCUMENTS -> "documentos"
            else -> "archivos"
        }
        viewModel.showFoldersWithExtensions(extensions, mediaTypeName)
    }

    Scaffold(
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0.dp),
        topBar = {
            TopAppBar(
                title = {
                    if (isSearchActive) {
                        // Barra de búsqueda expandida
                        TextField(
                            value = searchQuery,
                            onValueChange = { viewModel.updateSearchQuery(it) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text(stringResource(if (title == context.getString(R.string.nav_images)) R.string.search_images else R.string.search_videos))
                            },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                                unfocusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                                focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                                unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent
                            )
                        )
                    } else {
                        Text(
                            text = title,
                            fontWeight = FontWeight.Medium
                        )
                    }
                },
                navigationIcon = {
                    if (isSearchActive) {
                        // Botón de cerrar búsqueda
                        IconButton(onClick = { viewModel.deactivateSearch() }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.action_close)
                            )
                        }
                    } else if (!isTabletDevice) {
                        IconButton(onClick = onOpenDrawer) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = stringResource(R.string.action_open_menu)
                            )
                        }
                    }
                },
                actions = {
                    if (!isSearchActive) {
                        // Botón de búsqueda
                        IconButton(onClick = { viewModel.activateSearch() }) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = stringResource(R.string.action_search)
                            )
                        }
                        
                        // Cambiar vista
                        IconButton(onClick = { viewModel.toggleViewType() }) {
                            Icon(
                                imageVector = if (viewType == ViewType.LIST) Icons.Default.GridView
                                              else Icons.Default.ViewList,
                                contentDescription = stringResource(R.string.action_toggle_view)
                            )
                        }

                        // Refrescar
                        IconButton(onClick = {
                            val mediaTypeName = when {
                                extensions == StorageUtils.Extensions.IMAGES -> "imágenes"
                                extensions == StorageUtils.Extensions.VIDEOS -> "videos"
                                extensions == StorageUtils.Extensions.DOCUMENTS -> "documentos"
                                else -> "archivos"
                            }
                            viewModel.showFoldersWithExtensions(extensions, mediaTypeName)
                        }) {
                            Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.action_refresh))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            AnimatedContent(
                targetState = state,
                transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                },
                label = "content"
            ) { currentState ->
                when (currentState) {
                    is FileExplorerState.Loading -> {
                        LoadingContent()
                    }
                    is FileExplorerState.Error -> {
                        ErrorContent(
                            message = currentState.message,
                            onRetry = { viewModel.refresh() }
                        )
                    }
                    is FileExplorerState.Success -> {
                        if (currentState.items.isEmpty()) {
                            EmptyContent()
                        } else {
                            MediaFileListContent(
                                items = currentState.items,
                                viewType = viewType,
                                onItemClick = { item ->
                                    if (item.isDirectory) {
                                        viewModel.navigateTo(item)
                                    } else {
                                        val uri = buildFileUri(context, viewModel, item)
                                        if (uri != null && item.isImage()) {
                                            imagePreview = item to uri
                                        } else {
                                            openMediaFile(context, viewModel, item)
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
        FullscreenImageViewer(
            imageUri = uri,
            fileName = fileItem.name,
            onClose = { imagePreview = null }
        )
    }
}

/**
 * Contenido de lista de archivos para bibliotecas de medios (sin modo de selección).
 */
@Composable
private fun MediaFileListContent(
    items: List<FileItem>,
    viewType: ViewType,
    onItemClick: (FileItem) -> Unit
) {
    when (viewType) {
        ViewType.LIST -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(items, key = { it.path }) { item ->
                    FileListItem(
                        item = item,
                        isSelected = false,
                        isSelectionMode = false,
                        showFolderThumbnails = true,
                        onClick = { onItemClick(item) },
                        onLongClick = { /* No hacer nada */ }
                    )
                }
            }
        }
        ViewType.GRID -> {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 90.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items, key = { it.path }) { item ->
                    FileGridItem(
                        item = item,
                        isSelected = false,
                        isSelectionMode = false,
                        showFolderThumbnails = true,
                        onClick = { onItemClick(item) },
                        onLongClick = { /* No hacer nada */ }
                    )
                }
            }
        }
    }
}

/**
 * Abre un archivo de medios con la aplicación apropiada.
 */
private fun openMediaFile(
    context: android.content.Context,
    viewModel: LocalFileViewModel,
    item: FileItem
) {
    val file = viewModel.getFile(item.path) ?: return
    if (item.isImage()) return

    try {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val mimeType = item.mimeType
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(item.extension)
            ?: "*/*"

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(intent, "Abrir con"))
    } catch (e: Exception) {
        // Si no hay app disponible, mostrar mensaje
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

@Composable
private fun LoadingContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        androidx.compose.foundation.layout.Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
            androidx.compose.material3.CircularProgressIndicator()
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
            Text(
                text = "Buscando carpetas...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun ErrorContent(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                text = "⚠️",
                style = MaterialTheme.typography.displayLarge
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                color = MaterialTheme.colorScheme.error
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
            androidx.compose.material3.Button(onClick = onRetry) {
                Text("Reintentar")
            }
        }
    }
}

@Composable
private fun EmptyContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                text = "📁",
                style = MaterialTheme.typography.displayLarge
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
            Text(
                text = "No se encontraron carpetas",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
            Text(
                text = "No hay carpetas con este tipo de archivos",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}
