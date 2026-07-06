package dall.app.omniflow.core.domain.usecase

import dall.app.omniflow.core.filesystem.FileSystemManager
import dall.app.omniflow.core.model.FileItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Caso de uso para realizar operaciones CRUD en el sistema de archivos.
 */
class FileOperationsUseCase(
    private val fileSystemManager: FileSystemManager
) {
    suspend fun createFolder(parentPath: String, name: String): Boolean = withContext(Dispatchers.IO) {
        fileSystemManager.createFolder(parentPath, name) != null
    }

    suspend fun renameFile(path: String, newName: String): Boolean = withContext(Dispatchers.IO) {
        fileSystemManager.renameFile(path, newName) != null
    }

    suspend fun deleteFiles(paths: Set<String>): Pair<Int, Int> = withContext(Dispatchers.IO) {
        var successCount = 0
        var failCount = 0
        paths.forEach { path ->
            if (fileSystemManager.deleteFile(path)) {
                successCount++
            } else {
                failCount++
            }
        }
        successCount to failCount
    }

    suspend fun deleteFile(path: String): Boolean = withContext(Dispatchers.IO) {
        fileSystemManager.deleteFile(path)
    }
}
