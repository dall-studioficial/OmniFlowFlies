package dall.app.omniflow.mobile.ui.screens

import android.content.Intent
import android.webkit.MimeTypeMap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import dall.app.omniflow.core.model.FileItem
import dall.app.omniflow.core.viewmodel.FileExplorerState
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.SortBy
import dall.app.omniflow.core.viewmodel.ViewType
import dall.app.omniflow.mobile.ui.components.FileGridItem
import dall.app.omniflow.mobile.ui.components.FileListItem
import kotlinx.coroutines.launch

/**
 * Pantalla de explorador de archivos local.
 * Permite navegar, ver y gestionar archivos del dispositivo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileExplorerScreen(
    viewModel: LocalFileViewModel
) {
    val state by viewModel.state.collectAsState()
    val viewType by viewModel.viewType.collectAsState()
    val sortBy by viewModel.sortBy.collectAsState()
    val isSelectionMode by viewModel.isSelectionMode.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Diálogos
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf<FileItem?>(null) }
    var showDeleteDialog by remember { mutableStateOf<FileItem?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showOptionsMenu by remember { mutableStateOf(false) }
    var showFileOptionsSheet by remember { mutableStateOf<FileItem?>(null) }

    // Manejar botón atrás
    BackHandler(enabled = state is FileExplorerState.Success) {
        if (isSelectionMode) {
            viewModel.clearSelection()
        } else {
            viewModel.navigateBack()
        }
    }

    Scaffold(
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
                                    if (fail == 0) "✓ $success elementos eliminados"
                                    else "Eliminados: $success, Fallidos: $fail"
                                )
                            }
                        }
                    }
                )
            } else {
                ExplorerTopBar(
                    currentPath = viewModel.getCurrentPathDisplay(),
                    canNavigateUp = (state as? FileExplorerState.Success)?.parentPath != null,
                    viewType = viewType,
                    onNavigateUp = { viewModel.navigateUp() },
                    onToggleView = { viewModel.toggleViewType() },
                    onRefresh = { viewModel.refresh() },
                    showSortMenu = showSortMenu,
                    onShowSortMenu = { showSortMenu = it },
                    sortBy = sortBy,
                    onSortBy = { viewModel.setSortBy(it) },
                    showOptionsMenu = showOptionsMenu,
                    onShowOptionsMenu = { showOptionsMenu = it }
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Breadcrumb
            if (state is FileExplorerState.Success) {
                BreadcrumbBar(
                    breadcrumb = viewModel.getBreadcrumb(),
                    onNavigateTo = { path -> viewModel.loadDirectory(path) }
                )
            }

            // Contenido principal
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
                                        // Abrir archivo
                                        openFile(context, viewModel, item)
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
                            if (success) "✓ Carpeta creada" else "✗ Error al crear carpeta"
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
                    openFile(context, viewModel, item)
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
    onShowOptionsMenu: (Boolean) -> Unit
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
                text = "$selectedCount seleccionados",
                fontWeight = FontWeight.SemiBold
            )
        },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "Cancelar selección")
            }
        },
        actions = {
            IconButton(onClick = onSelectAll) {
                Icon(Icons.Default.SelectAll, contentDescription = "Seleccionar todo")
            }
            IconButton(
                onClick = onDelete,
                enabled = selectedCount > 0
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Eliminar",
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
                columns = GridCells.Adaptive(minSize = 100.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                text = "Cargando archivos...",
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
                Text("Reintentar")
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
                text = "Carpeta vacía",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "No hay archivos ni carpetas aquí",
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
        title = { Text("Nueva carpeta") },
        text = {
            OutlinedTextField(
                value = folderName,
                onValueChange = { folderName = it },
                label = { Text("Nombre de la carpeta") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onCreate(folderName) },
                enabled = folderName.isNotBlank()
            ) {
                Text("Crear")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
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
        title = { Text("Renombrar") },
        text = {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                label = { Text("Nuevo nombre") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onRename(newName) },
                enabled = newName.isNotBlank() && newName != currentName
            ) {
                Text("Renombrar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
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
        title = { Text("Eliminar ${if (isDirectory) "carpeta" else "archivo"}") },
        text = {
            Text(
                text = "¿Estás seguro de eliminar \"$itemName\"?" +
                        if (isDirectory) "\n\nTodo el contenido será eliminado permanentemente." else ""
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF5252)
                )
            ) {
                Text("Eliminar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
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
                        text = if (item.isDirectory) "Carpeta" else item.formattedSize,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Opciones
            BottomSheetOption(
                icon = if (item.isDirectory) Icons.Default.ChevronRight else Icons.Default.ChevronRight,
                text = if (item.isDirectory) "Abrir" else "Abrir con...",
                onClick = onOpen
            )
            BottomSheetOption(
                icon = Icons.Default.SelectAll,
                text = "Seleccionar",
                onClick = onSelect
            )
            BottomSheetOption(
                icon = Icons.Default.Edit,
                text = "Renombrar",
                onClick = onRename
            )
            BottomSheetOption(
                icon = Icons.Default.Delete,
                text = "Eliminar",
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
