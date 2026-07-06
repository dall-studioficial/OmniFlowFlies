package dall.app.omniflow.mobile.ui.screens

import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import dall.app.omniflow.core.model.FileItem
import dall.app.omniflow.core.model.isImage
import dall.app.omniflow.core.viewmodel.state.FileExplorerState
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.state.SortBy
import dall.app.omniflow.core.viewmodel.state.ViewType
import dall.app.omniflow.mobile.R
import dall.app.omniflow.mobile.ui.components.FileGridItem
import dall.app.omniflow.mobile.ui.components.FileListItem
import dall.app.omniflow.mobile.ui.components.FullscreenImageViewer
import dall.app.omniflow.mobile.ui.utils.isTablet
import kotlinx.coroutines.launch

/**
 * Pantalla de explorador de archivos local.
 * Permite navegar, ver y gestionar archivos del dispositivo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileExplorerScreen(
    viewModel: LocalFileViewModel,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onOpenDrawer: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val viewType by viewModel.viewType.collectAsState()
    val sortBy by viewModel.sortBy.collectAsState()
    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    val isSearchActive by viewModel.isSearchActive.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val isTabletDevice = isTablet()

    // Limpiar filtros y navegar al inicio al entrar en la pantalla de almacenamiento
    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.clearFilters()
        viewModel.navigateToHome()
    }

    // Diálogos
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf<FileItem?>(null) }
    var showDeleteDialog by remember { mutableStateOf<FileItem?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showOptionsMenu by remember { mutableStateOf(false) }
    var showFileOptionsSheet by remember { mutableStateOf<FileItem?>(null) }
    var imagePreview by remember { mutableStateOf<Pair<FileItem, Uri>?>(null) }

    // Manejar botón atrás SOLO si hay modo de selección O se puede navegar hacia atrás
    val currentState = state as? FileExplorerState.Success
    val canNavigateBack = currentState?.parentPath != null
    val shouldHandleBack = isSelectionMode || canNavigateBack

    BackHandler(enabled = shouldHandleBack) {
        if (isSelectionMode) {
            viewModel.clearSelection()
        } else {
            viewModel.navigateBack()
        }
    }

    Scaffold(
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0.dp),
        topBar = {
            if (isSelectionMode) {
                SelectionTopBar(
                    selectedCount = (state as? FileExplorerState.Success)?.selectedItems?.size ?: 0,
                    onClose = { viewModel.clearSelection() },
                    onSelectAll = { viewModel.selectAll() },
                    onDelete = {
                        viewModel.deleteSelected { success, fail ->
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (fail == 0) context.getString(
                                        R.string.message_files_deleted,
                                        success
                                    )
                                    else "$success/${success + fail}"
                                )
                            }
                        }
                    }
                )
            } else {
                // TopAppBar estándar con el nombre de la carpeta actual
                val currentPath = viewModel.getCurrentPathDisplay()
                val folderName = currentPath.substringAfterLast("/", currentPath)

                TopAppBar(
                    title = {
                        if (isSearchActive) {
                            // Barra de búsqueda expandida
                            TextField(
                                value = searchQuery,
                                onValueChange = { viewModel.updateSearchQuery(it) },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = {
                                    Text(stringResource(R.string.search_files))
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
                                text = folderName,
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

                            // Cambiar vista Lista/Grid
                            IconButton(onClick = { viewModel.toggleViewType() }) {
                                Icon(
                                    imageVector = if (viewType == ViewType.LIST) Icons.Default.GridView
                                    else Icons.Default.ViewList,
                                    contentDescription = stringResource(R.string.action_toggle_view)
                                )
                            }

                            // Menú de ordenamiento
                            Box {
                                IconButton(onClick = { showSortMenu = true }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Sort,
                                        contentDescription = stringResource(R.string.action_sort)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false }
                                ) {
                                    SortBy.entries.forEach { sort ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    when (sort) {
                                                        SortBy.NAME -> stringResource(R.string.sort_name)
                                                        SortBy.SIZE -> stringResource(R.string.sort_size)
                                                        SortBy.DATE -> stringResource(R.string.sort_date)
                                                        SortBy.TYPE -> stringResource(R.string.sort_type)
                                                    }
                                                )
                                            },
                                            onClick = {
                                                viewModel.setSortBy(sort)
                                                showSortMenu = false
                                            },
                                            leadingIcon = {
                                                if (sortBy == sort) {
                                                    Icon(
                                                        Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (!isSelectionMode && state is FileExplorerState.Success) {
                FloatingActionButton(
                    onClick = { showCreateFolderDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Default.CreateNewFolder, contentDescription = "Nueva carpeta")
                }
            }
        }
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
                            FileListContent(
                                items = currentState.items,
                                selectedItems = currentState.selectedItems,
                                viewType = viewType,
                                isSelectionMode = isSelectionMode,
                                onItemClick = { item ->
                                    if (isSelectionMode) {
                                        viewModel.toggleSelection(item)
                                    } else if (item.isDirectory) {
                                        viewModel.navigateTo(item)
                                    } else {
                                        val uri = buildFileUri(context, viewModel, item)
                                        if (uri != null && item.isImage()) {
                                            imagePreview = item to uri
                                        } else {
                                            openFile(context, viewModel, item)
                                        }
                                    }
                                },
                                onItemLongClick = { item ->
                                    if (!isSelectionMode) {
                                        showFileOptionsSheet = item
                                    } else {
                                        viewModel.toggleSelection(item)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Diálogo crear carpeta
    if (showCreateFolderDialog) {
        CreateFolderDialog(
            onDismiss = { showCreateFolderDialog = false },
            onCreate = { name ->
                viewModel.createFolder(name) { success ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (success) context.getString(R.string.message_folder_created)
                            else context.getString(R.string.message_error, "")
                        )
                    }
                }
                showCreateFolderDialog = false
            }
        )
    }

    // Diálogo renombrar
    showRenameDialog?.let { item ->
        RenameDialog(
            currentName = item.name,
            onDismiss = { showRenameDialog = null },
            onRename = { newName ->
                viewModel.renameFile(item, newName) { success ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (success) "✓ Renombrado" else "✗ Error al renombrar"
                        )
                    }
                }
                showRenameDialog = null
            }
        )
    }

    // Diálogo eliminar
    showDeleteDialog?.let { item ->
        DeleteConfirmDialog(
            itemName = item.name,
            isDirectory = item.isDirectory,
            onDismiss = { showDeleteDialog = null },
            onConfirm = {
                viewModel.deleteFile(item) { success ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (success) "✓ Eliminado" else "✗ Error al eliminar"
                        )
                    }
                }
                showDeleteDialog = null
            }
        )
    }

    // Bottom sheet de opciones de archivo
    showFileOptionsSheet?.let { item ->
        FileOptionsBottomSheet(
            item = item,
            onDismiss = { showFileOptionsSheet = null },
            onOpen = {
                if (item.isDirectory) {
                    viewModel.navigateTo(item)
                } else {
                    val uri = buildFileUri(context, viewModel, item)
                    if (uri != null && item.isImage()) {
                        imagePreview = item to uri
                    } else {
                        openFile(context, viewModel, item)
                    }
                }
                showFileOptionsSheet = null
            },
            onRename = {
                showRenameDialog = item
                showFileOptionsSheet = null
            },
            onDelete = {
                showDeleteDialog = item
                showFileOptionsSheet = null
            },
            onSelect = {
                viewModel.toggleSelectionMode()
                viewModel.toggleSelection(item)
                showFileOptionsSheet = null
            }
        )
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
 * Abre un archivo con la aplicación apropiada.
 */
private fun openFile(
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

        context.startActivity(
            Intent.createChooser(
                intent,
                context.getString(R.string.action_share)
            )
        )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExplorerTopBar(
    currentPath: String,
    canNavigateUp: Boolean,
    viewType: ViewType,
    onNavigateUp: () -> Unit,
    onToggleView: () -> Unit,
    onRefresh: () -> Unit,
    showSortMenu: Boolean,
    onShowSortMenu: (Boolean) -> Unit,
    sortBy: SortBy,
    onSortBy: (SortBy) -> Unit,
    showOptionsMenu: Boolean,
    onShowOptionsMenu: (Boolean) -> Unit,
    onOpenDrawer: () -> Unit = {},
    isTabletDevice: Boolean = false
) {
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = currentPath,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        navigationIcon = {
            if (canNavigateUp) {
                IconButton(onClick = onNavigateUp) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver"
                    )
                }
            } else if (!isTabletDevice) {
                // Botón del menú cuando estás en la raíz (solo en móviles)
                IconButton(onClick = onOpenDrawer) {
                    Icon(
                        Icons.Default.Menu,
                        contentDescription = stringResource(R.string.action_open_menu)
                    )
                }
            }
        },
        actions = {
            // Cambiar vista
            IconButton(onClick = onToggleView) {
                Icon(
                    imageVector = if (viewType == ViewType.LIST) Icons.Default.GridView
                    else Icons.Default.ViewList,
                    contentDescription = "Cambiar vista"
                )
            }

            // Ordenar
            Box {
                IconButton(onClick = { onShowSortMenu(true) }) {
                    Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Ordenar")
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { onShowSortMenu(false) }
                ) {
                    SortBy.entries.forEach { sort ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = when (sort) {
                                            SortBy.NAME -> "Nombre"
                                            SortBy.SIZE -> "Tamaño"
                                            SortBy.DATE -> "Fecha"
                                            SortBy.TYPE -> "Tipo"
                                        }
                                    )
                                    if (sortBy == sort) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            },
                            onClick = {
                                onSortBy(sort)
                                onShowSortMenu(false)
                            }
                        )
                    }
                }
            }

            // Refrescar
            IconButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = "Refrescar")
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionTopBar(
    selectedCount: Int,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onDelete: () -> Unit
) {
    TopAppBar(
        title = {
            Text(
                text = stringResource(R.string.selected_count, selectedCount),
                fontWeight = FontWeight.SemiBold
            )
        },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(R.string.action_cancel)
                )
            }
        },
        actions = {
            IconButton(onClick = onSelectAll) {
                Icon(
                    Icons.Default.SelectAll,
                    contentDescription = stringResource(R.string.action_select_all)
                )
            }
            IconButton(
                onClick = onDelete,
                enabled = selectedCount > 0
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = if (selectedCount > 0) Color(0xFFFF5252)
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    )
}

@Composable
private fun BreadcrumbBar(
    breadcrumb: List<Pair<String, String>>,
    onNavigateTo: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        breadcrumb.forEachIndexed { index, (name, path) ->
            if (index > 0) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }

            val isLast = index == breadcrumb.lastIndex
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isLast) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(enabled = !isLast) { onNavigateTo(path) }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun FileListContent(
    items: List<FileItem>,
    selectedItems: Set<String>,
    viewType: ViewType,
    isSelectionMode: Boolean,
    onItemClick: (FileItem) -> Unit,
    onItemLongClick: (FileItem) -> Unit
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
                        isSelected = selectedItems.contains(item.path),
                        isSelectionMode = isSelectionMode,
                        onClick = { onItemClick(item) },
                        onLongClick = { onItemLongClick(item) }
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
                        isSelected = selectedItems.contains(item.path),
                        isSelectionMode = isSelectionMode,
                        onClick = { onItemClick(item) },
                        onLongClick = { onItemLongClick(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.loading_files),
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
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                text = "⚠️",
                fontSize = 48.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onRetry) {
                Text(stringResource(R.string.action_refresh))
            }
        }
    }
}

@Composable
private fun EmptyContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                text = "📁",
                fontSize = 64.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.empty_folder),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.empty_folder),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun CreateFolderDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var folderName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.CreateNewFolder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(stringResource(R.string.dialog_create_folder_title)) },
        text = {
            OutlinedTextField(
                value = folderName,
                onValueChange = { folderName = it },
                label = { Text(stringResource(R.string.dialog_folder_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onCreate(folderName) },
                enabled = folderName.isNotBlank()
            ) {
                Text(stringResource(R.string.action_create_folder))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun RenameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit
) {
    var newName by remember { mutableStateOf(currentName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.Edit,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(stringResource(R.string.dialog_rename_title)) },
        text = {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                label = { Text(stringResource(R.string.dialog_new_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onRename(newName) },
                enabled = newName.isNotBlank() && newName != currentName
            ) {
                Text(stringResource(R.string.action_rename))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun DeleteConfirmDialog(
    itemName: String,
    isDirectory: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.Delete,
                contentDescription = null,
                tint = Color(0xFFFF5252)
            )
        },
        title = { Text(stringResource(R.string.dialog_delete_title)) },
        text = {
            Text(
                text = "${stringResource(R.string.dialog_delete_message)}\n\n\"$itemName\""
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF5252)
                )
            ) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FileOptionsBottomSheet(
    item: FileItem,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onSelect: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
// Header con info del archivo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                dall.app.omniflow.mobile.ui.components.FileIcon(item = item, size = 48)
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (item.isDirectory) stringResource(R.string.folder) else item.formattedSize,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

// Opciones
            BottomSheetOption(
                icon = if (item.isDirectory) Icons.Default.ChevronRight else Icons.Default.ChevronRight,
                text = if (item.isDirectory) stringResource(R.string.action_open) else stringResource(
                    R.string.action_open_with
                ),
                onClick = onOpen
            )
            BottomSheetOption(
                icon = Icons.Default.SelectAll,
                text = stringResource(R.string.action_select_all),
                onClick = onSelect
            )
            BottomSheetOption(
                icon = Icons.Default.Edit,
                text = stringResource(R.string.action_rename),
                onClick = onRename
            )
            BottomSheetOption(
                icon = Icons.Default.Delete,
                text = stringResource(R.string.action_delete),
                textColor = Color(0xFFFF5252),
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun BottomSheetOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = textColor
        )
    }
}
