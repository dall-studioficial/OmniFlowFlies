package dall.app.omniflow.core.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dall.app.omniflow.core.domain.usecase.FileOperationsUseCase
import dall.app.omniflow.core.domain.usecase.GetDirectoryContentsUseCase
import dall.app.omniflow.core.domain.usecase.SearchFilesUseCase
import dall.app.omniflow.core.filesystem.FileSystemManager
import dall.app.omniflow.core.filesystem.MediaType
import dall.app.omniflow.core.model.FileItem
import dall.app.omniflow.core.viewmodel.state.FileExplorerState
import dall.app.omniflow.core.viewmodel.state.SortBy
import dall.app.omniflow.core.viewmodel.state.ViewType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Stack

/**
 * ViewModel para exploración local de archivos.
 * Refactorizado para usar Casos de Uso (Clean Architecture).
 */
class LocalFileViewModel(application: Application) : AndroidViewModel(application) {

    private val fileSystemManager = FileSystemManager.getInstance(application)

    // Casos de Uso
    private val getDirectoryContentsUseCase = GetDirectoryContentsUseCase(fileSystemManager)
    private val fileOperationsUseCase = FileOperationsUseCase(fileSystemManager)
    private val searchFilesUseCase = SearchFilesUseCase(fileSystemManager)

    // Estado principal
    private val _state = MutableStateFlow<FileExplorerState>(FileExplorerState.Loading)
    val state: StateFlow<FileExplorerState> = _state.asStateFlow()

    // Configuraciones de vista
    private val _viewType = MutableStateFlow(ViewType.LIST)
    val viewType: StateFlow<ViewType> = _viewType.asStateFlow()

    private val _sortBy = MutableStateFlow(SortBy.NAME)
    val sortBy: StateFlow<SortBy> = _sortBy.asStateFlow()

    private val _sortAscending = MutableStateFlow(true)
    val sortAscending: StateFlow<Boolean> = _sortAscending.asStateFlow()

    private val _showHiddenFiles = MutableStateFlow(false)
    val showHiddenFiles: StateFlow<Boolean> = _showHiddenFiles.asStateFlow()

    // Modo selección y filtros
    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode: StateFlow<Boolean> = _isSelectionMode.asStateFlow()

    private val _activeFilter = MutableStateFlow<List<String>?>(null)
    val activeFilter: StateFlow<List<String>?> = _activeFilter.asStateFlow()

    // Búsqueda
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearchActive = MutableStateFlow(false)
    val isSearchActive: StateFlow<Boolean> = _isSearchActive.asStateFlow()

    // Navegación
    private val navigationStack = Stack<String>()
    private var currentPath: String = ""

    init {
        loadDirectory("")
    }

    /**
     * Carga el contenido de un directorio usando el caso de uso correspondiente.
     */
    fun loadDirectory(path: String) {
        viewModelScope.launch {
            _state.value = FileExplorerState.Loading
            try {
                val items = getDirectoryContentsUseCase(
                    path = path,
                    activeFilter = _activeFilter.value,
                    searchQuery = _searchQuery.value,
                    sortBy = _sortBy.value,
                    sortAscending = _sortAscending.value
                )

                val response = fileSystemManager.listDirectory(path)
                _state.value = FileExplorerState.Success(
                    currentPath = response.currentPath,
                    parentPath = response.parentPath,
                    items = items
                )
                currentPath = path
            } catch (e: Exception) {
                _state.value = FileExplorerState.Error("Error: ${e.message}")
            }
        }
    }

    // ========== NAVEGACIÓN ==========

    fun navigateTo(item: FileItem) {
        if (item.isDirectory) {
            navigationStack.push(currentPath)
            loadDirectory(item.path)
        }
    }

    fun canNavigateUp(): Boolean = (_state.value as? FileExplorerState.Success)?.parentPath != null

    fun navigateUp(): Boolean {
        val parent = (_state.value as? FileExplorerState.Success)?.parentPath
        return if (parent != null) {
            loadDirectory(parent)
            true
        } else false
    }

    fun navigateBack(): Boolean = if (navigationStack.isNotEmpty()) {
        loadDirectory(navigationStack.pop())
        true
    } else navigateUp()

    fun navigateToHome() {
        navigationStack.clear()
        loadDirectory("")
    }

    // ========== OPERACIONES DE ARCHIVO ==========

    fun createFolder(name: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = fileOperationsUseCase.createFolder(currentPath, name)
            onResult(success)
            if (success) refresh()
        }
    }

    fun renameFile(item: FileItem, newName: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = fileOperationsUseCase.renameFile(item.path, newName)
            onResult(success)
            if (success) refresh()
        }
    }

    fun deleteSelected(onResult: (Int, Int) -> Unit) {
        val state = _state.value
        if (state is FileExplorerState.Success && state.selectedItems.isNotEmpty()) {
            viewModelScope.launch {
                val (success, fail) = fileOperationsUseCase.deleteFiles(state.selectedItems)
                clearSelection()
                refresh()
                onResult(success, fail)
            }
        }
    }

    fun deleteFile(item: FileItem, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = fileOperationsUseCase.deleteFile(item.path)
            onResult(success)
            if (success) refresh()
        }
    }

    // ========== BÚSQUEDA Y FILTRADO ==========

    fun activateSearch() { _isSearchActive.value = true }

    fun deactivateSearch() {
        _isSearchActive.value = false
        _searchQuery.value = ""
        refresh()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            refresh()
            return
        }

        viewModelScope.launch {
            _state.value = FileExplorerState.Loading
            try {
                val searchResults = searchFilesUseCase(currentPath, query)
                _state.value = FileExplorerState.Success(
                    currentPath = "Resultados: \"$query\"",
                    parentPath = currentPath,
                    items = searchResults
                )
            } catch (e: Exception) {
                _state.value = FileExplorerState.Error("Error en búsqueda: ${e.message}")
            }
        }
    }

    fun showFoldersWithExtensions(extensions: List<String>, message: String = "") {
        navigationStack.clear()
        _activeFilter.value = extensions
        viewModelScope.launch {
            _state.value = FileExplorerState.Loading
            try {
                val folders = searchFilesUseCase.findFoldersWithExtensions(extensions)
                _state.value = FileExplorerState.Success(
                    currentPath = "Carpetas con $message",
                    parentPath = "",
                    items = folders
                )
            } catch (e: Exception) {
                _state.value = FileExplorerState.Error("Error: ${e.message}")
            }
        }
    }

    fun showCommonMediaFolders(type: MediaType) {
        viewModelScope.launch {
            _state.value = FileExplorerState.Loading
            try {
                val folders = fileSystemManager.listCommonMediaFolders(type)
                _state.value = FileExplorerState.Success(
                    currentPath = "Carpetas de ${type.name}",
                    parentPath = "",
                    items = folders
                )
            } catch (e: Exception) {
                _state.value = FileExplorerState.Error("Error: ${e.message}")
            }
        }
    }

    fun showAllFilesByExtensions(extensions: List<String>, message: String = "") {
        navigationStack.clear()
        _activeFilter.value = null
        viewModelScope.launch {
            _state.value = FileExplorerState.Loading
            try {
                val files = searchFilesUseCase.findAllFilesByExtensions(extensions)
                _state.value = FileExplorerState.Success(
                    currentPath = "Todos los $message",
                    parentPath = "",
                    items = files
                )
            } catch (e: Exception) {
                _state.value = FileExplorerState.Error("Error: ${e.message}")
            }
        }
    }

    // ========== UTILIDADES Y UI ==========

    fun refresh() = loadDirectory(currentPath)

    fun toggleViewType() {
        _viewType.value = if (_viewType.value == ViewType.LIST) ViewType.GRID else ViewType.LIST
    }

    fun setSortBy(sort: SortBy) {
        _sortBy.value = sort
        refresh()
    }

    fun toggleSortOrder() {
        _sortAscending.value = !_sortAscending.value
        refresh()
    }

    fun toggleShowHiddenFiles() {
        _showHiddenFiles.value = !_showHiddenFiles.value
        refresh()
    }

    fun toggleSelectionMode() {
        _isSelectionMode.value = !_isSelectionMode.value
        if (!_isSelectionMode.value) clearSelection()
    }

    fun toggleSelection(item: FileItem) {
        val state = _state.value
        if (state is FileExplorerState.Success) {
            val newSelection = state.selectedItems.toMutableSet()
            if (!newSelection.remove(item.path)) newSelection.add(item.path)
            _state.value = state.copy(selectedItems = newSelection)
        }
    }

    fun clearSelection() {
        val state = _state.value
        if (state is FileExplorerState.Success) {
            _state.value = state.copy(selectedItems = emptySet())
        }
        _isSelectionMode.value = false
    }

    fun selectAll() {
        val state = _state.value
        if (state is FileExplorerState.Success) {
            val allPaths = state.items.map { it.path }.toSet()
            _state.value = state.copy(selectedItems = allPaths)
        }
    }

    fun clearFilters() {
        _activeFilter.value = null
        _searchQuery.value = ""
        _isSearchActive.value = false
        refresh()
    }

    fun getFileInfo(path: String): FileItem? = fileSystemManager.getFileInfo(path)
    fun getFile(path: String) = fileSystemManager.getFile(path)

    fun getCurrentPathDisplay(): String = if (currentPath.isEmpty()) "Almacenamiento"
                                           else currentPath.split("/").lastOrNull() ?: currentPath

    fun getBreadcrumb(): List<Pair<String, String>> {
        val parts = mutableListOf("Almacenamiento" to "")
        if (currentPath.isNotEmpty()) {
            var acc = ""
            currentPath.split("/").forEach {
                acc = if (acc.isEmpty()) it else "$acc/$it"
                parts.add(it to acc)
            }
        }
        return parts
    }
}
