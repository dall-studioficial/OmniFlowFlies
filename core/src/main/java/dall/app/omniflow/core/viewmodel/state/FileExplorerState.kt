package dall.app.omniflow.core.viewmodel.state

import dall.app.omniflow.core.model.FileItem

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
