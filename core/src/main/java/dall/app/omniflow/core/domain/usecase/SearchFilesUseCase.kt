package dall.app.omniflow.core.domain.usecase

import dall.app.omniflow.core.filesystem.FileSystemManager
import dall.app.omniflow.core.model.FileItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Caso de uso para realizar búsquedas profundas en el sistema de archivos.
 */
class SearchFilesUseCase(
    private val fileSystemManager: FileSystemManager
) {
    suspend operator fun invoke(
        path: String,
        query: String,
        maxDepth: Int = 6
    ): List<FileItem> = withContext(Dispatchers.IO) {
        fileSystemManager.searchFilesByName(path, query, maxDepth)
    }

    suspend fun findFoldersWithExtensions(
        extensions: List<String>,
        maxDepth: Int = 4
    ): List<FileItem> = withContext(Dispatchers.IO) {
        fileSystemManager.findFoldersWithExtensions(extensions, maxDepth)
    }

    suspend fun findAllFilesByExtensions(
        extensions: List<String>,
        maxDepth: Int = 6
    ): List<FileItem> = withContext(Dispatchers.IO) {
        fileSystemManager.findAllFilesByExtensions(extensions, maxDepth)
    }
}
