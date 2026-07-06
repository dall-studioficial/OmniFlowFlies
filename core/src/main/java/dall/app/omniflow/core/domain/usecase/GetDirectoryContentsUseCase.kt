package dall.app.omniflow.core.domain.usecase

import dall.app.omniflow.core.filesystem.FileSystemManager
import dall.app.omniflow.core.model.FileItem
import dall.app.omniflow.core.viewmodel.state.SortBy

/**
 * Caso de uso para obtener y procesar el contenido de un directorio.
 */
class GetDirectoryContentsUseCase(
    private val fileSystemManager: FileSystemManager
) {
    /**
     * Obtiene los archivos de un directorio, aplicando filtros y ordenamiento opcionales.
     */
    suspend operator fun invoke(
        path: String,
        activeFilter: List<String>? = null,
        searchQuery: String = "",
        sortBy: SortBy = SortBy.NAME,
        sortAscending: Boolean = true
    ): List<FileItem> {
        val response = fileSystemManager.listDirectory(path)
        var items = response.items

        // 1. Aplicar filtro por extensión
        if (activeFilter != null) {
            items = items.filter { item ->
                item.isDirectory || item.extension?.lowercase() in activeFilter
            }
        }

        // 2. Aplicar búsqueda simple (si no es búsqueda profunda)
        if (searchQuery.isNotBlank()) {
            items = items.filter { item ->
                item.name.contains(searchQuery, ignoreCase = true)
            }
        }

        // 3. Ordenar
        return sortItems(items, sortBy, sortAscending)
    }

    /**
     * Ordena los items según el criterio especificado.
     */
    private fun sortItems(
        items: List<FileItem>,
        sortBy: SortBy,
        sortAscending: Boolean
    ): List<FileItem> {
        val comparator: Comparator<FileItem> = when (sortBy) {
            SortBy.NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            SortBy.SIZE -> compareBy { it.size }
            SortBy.DATE -> compareBy { it.lastModified }
            SortBy.TYPE -> compareBy { it.extension ?: "" }
        }

        // Siempre mostrar carpetas primero
        return items.sortedWith(
            compareBy<FileItem> { !it.isDirectory }
                .then(if (sortAscending) comparator else comparator.reversed())
        )
    }
}
