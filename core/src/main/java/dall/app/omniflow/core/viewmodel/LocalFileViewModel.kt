package dall.app.omniflow.core.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dall.app.omniflow.core.filesystem.FileSystemManager
import dall.app.omniflow.core.model.FileItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Stack

/**
 * Estado de la UI del explorador de archivos local.
 */
sealed class FileExplorerState {
    /** Cargando contenido del directorio */
    data object Loading : FileExplorerState()

    /** Directorio cargado exitosamente */
    data class Success(
        val currentPath: String,
        val parentPath: String?,
        val items: List<FileItem>,
        val selectedItems: Set<String> = emptySet()
    ) : FileExplorerState()

    /** Error al cargar directorio */
    data class Error(val message: String) : FileExplorerState()
}

/**
 * Tipo de visualización de archivos.
 */
enum class ViewType {
    LIST, GRID
}

/**
 * Criterio de ordenamiento para archivos.
 */
enum class SortBy {
    NAME, SIZE, DATE, TYPE
}

/**
 * ViewModel para exploración local de archivos.
 * Implementa el patrón MVVM para navegación del sistema de archivos.
 *
 * Responsabilidades:
 * - Navegar entre directorios
 * - Gestionar selección de archivos
 * - Ordenar y filtrar archivos
 * - Operaciones CRUD (crear, renombrar, eliminar)
 */
class LocalFileViewModel(application: Application) : AndroidViewModel(application) {

    private val fileSystemManager = FileSystemManager.getInstance(application)

    // Estado principal del explorador
    private val _state = MutableStateFlow<FileExplorerState>(FileExplorerState.Loading)
    val state: StateFlow<FileExplorerState> = _state.asStateFlow()

    // Tipo de vista (lista o grid)
    private val _viewType = MutableStateFlow(ViewType.LIST)
    val viewType: StateFlow<ViewType> = _viewType.asStateFlow()

    // Criterio de ordenamiento
    private val _sortBy = MutableStateFlow(SortBy.NAME)
    val sortBy: StateFlow<SortBy> = _sortBy.asStateFlow()

    // Orden ascendente/descendente
    private val _sortAscending = MutableStateFlow(true)
    val sortAscending: StateFlow<Boolean> = _sortAscending.asStateFlow()

    // Mostrar archivos ocultos
    private val _showHiddenFiles = MutableStateFlow(false)
    val showHiddenFiles: StateFlow<Boolean> = _showHiddenFiles.asStateFlow()

    // Modo de selección múltiple
    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode: StateFlow<Boolean> = _isSelectionMode.asStateFlow()

    // Historial de navegación para volver atrás
    private val navigationStack = Stack<String>()

    // Ruta actual
    private var currentPath: String = ""

    init {
        // Cargar directorio raíz al iniciar
        loadDirectory("")
    }

    /**
     * Carga el contenido de un directorio.
     */
    fun loadDirectory(path: String) {
        viewModelScope.launch {
            _state.value = FileExplorerState.Loading

            withContext(Dispatchers.IO) {
                try {
                    val response = fileSystemManager.listDirectory(path)
                    val sortedItems = sortItems(response.items)

                    _state.value = FileExplorerState.Success(
                        currentPath = response.currentPath,
                        parentPath = response.parentPath,
                        items = sortedItems
                    )
                    currentPath = path
                } catch (e: Exception) {
                    _state.value = FileExplorerState.Error(
                        message = "Error al cargar directorio: ${e.message}"
                    )
                }
            }
        }
    }

    /**
     * Navega a un directorio hijo.
     */
    fun navigateTo(item: FileItem) {
        if (item.isDirectory) {
            navigationStack.push(currentPath)
            loadDirectory(item.path)
        }
    }

    /**
     * Navega al directorio padre.
     */
    fun navigateUp(): Boolean {
        val state = _state.value
        if (state is FileExplorerState.Success && state.parentPath != null) {
            loadDirectory(state.parentPath)
            return true
        }
        return false
    }

    /**
     * Navega hacia atrás en el historial.
     */
    fun navigateBack(): Boolean {
        return if (navigationStack.isNotEmpty()) {
            val previousPath = navigationStack.pop()
            loadDirectory(previousPath)
            true
        } else {
            navigateUp()
        }
    }

    /**
     * Refresca el directorio actual.
     */
    fun refresh() {
        loadDirectory(currentPath)
    }

    /**
     * Cambia el tipo de visualización.
     */
    fun toggleViewType() {
        _viewType.value = when (_viewType.value) {
            ViewType.LIST -> ViewType.GRID
            ViewType.GRID -> ViewType.LIST
        }
    }

    /**
     * Cambia el criterio de ordenamiento.
     */
    fun setSortBy(sort: SortBy) {
        _sortBy.value = sort
        refreshSorting()
    }

    /**
     * Alterna orden ascendente/descendente.
     */
    fun toggleSortOrder() {
        _sortAscending.value = !_sortAscending.value
        refreshSorting()
    }

    /**
     * Alterna mostrar archivos ocultos.
     */
    fun toggleShowHiddenFiles() {
        _showHiddenFiles.value = !_showHiddenFiles.value
        refresh()
    }

    /**
     * Activa/desactiva modo de selección múltiple.
     */
    fun toggleSelectionMode() {
        _isSelectionMode.value = !_isSelectionMode.value
        if (!_isSelectionMode.value) {
            clearSelection()
        }
    }

    /**
     * Selecciona/deselecciona un archivo.
     */
    fun toggleSelection(item: FileItem) {
        val state = _state.value
        if (state is FileExplorerState.Success) {
            val newSelection = state.selectedItems.toMutableSet()
            if (newSelection.contains(item.path)) {
                newSelection.remove(item.path)
            } else {
                newSelection.add(item.path)
            }
            _state.value = state.copy(selectedItems = newSelection)
        }
    }

    /**
     * Selecciona todos los archivos.
     */
    fun selectAll() {
        val state = _state.value
        if (state is FileExplorerState.Success) {
            val allPaths = state.items.map { it.path }.toSet()
            _state.value = state.copy(selectedItems = allPaths)
        }
    }

    /**
     * Limpia la selección.
     */
    fun clearSelection() {
        val state = _state.value
        if (state is FileExplorerState.Success) {
            _state.value = state.copy(selectedItems = emptySet())
        }
        _isSelectionMode.value = false
    }

    /**
     * Crea una nueva carpeta.
     */
    fun createFolder(name: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                fileSystemManager.createFolder(currentPath, name)
            }
            onResult(result != null)
            if (result != null) {
                refresh()
            }
        }
    }

    /**
     * Renombra un archivo o carpeta.
     */
    fun renameFile(item: FileItem, newName: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                fileSystemManager.renameFile(item.path, newName)
            }
            onResult(result != null)
            if (result != null) {
                refresh()
            }
        }
    }

    /**
     * Elimina archivos seleccionados.
     */
    fun deleteSelected(onResult: (Int, Int) -> Unit) {
        val state = _state.value
        if (state is FileExplorerState.Success && state.selectedItems.isNotEmpty()) {
            viewModelScope.launch {
                var successCount = 0
                var failCount = 0

                withContext(Dispatchers.IO) {
                    state.selectedItems.forEach { path ->
                        if (fileSystemManager.deleteFile(path)) {
                            successCount++
                        } else {
                            failCount++
                        }
                    }
                }

                clearSelection()
                refresh()
                onResult(successCount, failCount)
            }
        }
    }

    /**
     * Elimina un archivo específico.
     */
    fun deleteFile(item: FileItem, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                fileSystemManager.deleteFile(item.path)
            }
            onResult(result)
            if (result) {
                refresh()
            }
        }
    }

    /**
     * Obtiene información de un archivo.
     */
    fun getFileInfo(path: String): FileItem? {
        return fileSystemManager.getFileInfo(path)
    }

    /**
     * Obtiene el archivo físico para operaciones externas.
     */
    fun getFile(path: String) = fileSystemManager.getFile(path)

    /**
     * Ordena los items según el criterio actual.
     */
    private fun sortItems(items: List<FileItem>): List<FileItem> {
        val comparator: Comparator<FileItem> = when (_sortBy.value) {
            SortBy.NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            SortBy.SIZE -> compareBy { it.size }
            SortBy.DATE -> compareBy { it.lastModified }
            SortBy.TYPE -> compareBy { it.extension ?: "" }
        }

        // Siempre mostrar carpetas primero
        val sorted = items.sortedWith(
            compareBy<FileItem> { !it.isDirectory }
                .then(if (_sortAscending.value) comparator else comparator.reversed())
        )

        return sorted
    }

    /**
     * Reaplica el ordenamiento a los items actuales.
     */
    private fun refreshSorting() {
        val state = _state.value
        if (state is FileExplorerState.Success) {
            val sortedItems = sortItems(state.items)
            _state.value = state.copy(items = sortedItems)
        }
    }

    /**
     * Obtiene la ruta actual formateada para mostrar.
     */
    fun getCurrentPathDisplay(): String {
        return if (currentPath.isEmpty()) {
            "Almacenamiento"
        } else {
            currentPath.split("/").lastOrNull() ?: currentPath
        }
    }

    /**
     * Obtiene el breadcrumb de la ruta actual.
     */
    fun getBreadcrumb(): List<Pair<String, String>> {
        val parts = mutableListOf<Pair<String, String>>()
        parts.add("Almacenamiento" to "")

        if (currentPath.isNotEmpty()) {
            val pathParts = currentPath.split("/")
            var accumulatedPath = ""
            pathParts.forEach { part ->
                accumulatedPath = if (accumulatedPath.isEmpty()) part else "$accumulatedPath/$part"
                parts.add(part to accumulatedPath)
            }
        }

        return parts
    }
}
