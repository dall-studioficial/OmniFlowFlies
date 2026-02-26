package dall.app.omniflow.core.filesystem

import android.content.Context
import android.os.Environment
import android.webkit.MimeTypeMap
import dall.app.omniflow.core.model.DirectoryResponse
import dall.app.omniflow.core.model.FileItem
import java.io.File
import java.io.InputStream

/**
 * Gestor del sistema de archivos.
 * Proporciona operaciones CRUD de archivos y directorios.
 */
class FileSystemManager(private val context: Context) {

    /** Directorio raíz para navegación de archivos */
    private val rootDirectory: File
        get() = Environment.getExternalStorageDirectory()

    /**
     * Lista el contenido de un directorio.
     *
     * @param path Ruta relativa al directorio raíz (vacío = raíz)
     * @return DirectoryResponse con la lista de archivos
     */
    fun listDirectory(path: String = ""): DirectoryResponse {
        val targetDir = getSafeFile(path)

        // Validar que el directorio está dentro del almacenamiento permitido
        if (!isPathSafe(targetDir)) {
            return DirectoryResponse(
                currentPath = path,
                parentPath = null,
                items = emptyList()
            )
        }

        val files = targetDir.listFiles()
            ?.filter { !it.name.startsWith(".") } // Ocultar archivos ocultos
            ?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
            ?.map { it.toFileItem() }
            ?: emptyList()

        val parentPath = if (path.isNotEmpty()) {
            targetDir.parentFile?.let { parent ->
                getRelativePath(parent)
            }
        } else null

        return DirectoryResponse(
            currentPath = path,
            parentPath = parentPath,
            items = files
        )
    }

    /**
     * Obtiene información de un archivo específico.
     */
    fun getFileInfo(path: String): FileItem? {
        val file = getSafeFile(path)
        return if (file.exists() && isPathSafe(file)) {
            file.toFileItem()
        } else null
    }

    /**
     * Lee el contenido de un archivo como bytes.
     */
    fun readFile(path: String): ByteArray? {
        val file = getSafeFile(path)
        return if (file.exists() && file.isFile && isPathSafe(file)) {
            try {
                file.readBytes()
            } catch (e: Exception) {
                null
            }
        } else null
    }

    /**
     * Obtiene el archivo físico para streaming.
     */
    fun getFile(path: String): File? {
        val file = getSafeFile(path)
        return if (file.exists() && file.isFile && isPathSafe(file)) {
            file
        } else null
    }

    /**
     * Renombra un archivo o carpeta.
     */
    fun renameFile(path: String, newName: String): FileItem? {
        val file = getSafeFile(path)

        if (!file.exists() || !isPathSafe(file)) {
            return null
        }

        if (newName.isBlank() || newName.contains("/") || newName.contains("\\")) {
            return null
        }

        val newFile = File(file.parentFile, newName)

        if (newFile.exists()) {
            return null
        }

        return try {
            if (file.renameTo(newFile)) {
                newFile.toFileItem()
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Elimina un archivo o carpeta.
     */
    fun deleteFile(path: String): Boolean {
        val file = getSafeFile(path)

        if (!file.exists() || !isPathSafe(file)) {
            return false
        }

        if (file.canonicalPath == rootDirectory.canonicalPath) {
            return false
        }

        return try {
            if (file.isDirectory) {
                file.deleteRecursively()
            } else {
                file.delete()
            }
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Busca carpetas que contienen archivos con extensiones específicas.
     */
    fun findFoldersWithExtensions(extensions: List<String>, maxDepth: Int = 3): List<FileItem> {
        val foldersWithContent = mutableSetOf<File>()
        
        fun searchRecursive(directory: File, currentDepth: Int) {
            if (currentDepth > maxDepth || !directory.exists() || !directory.isDirectory) return
            
            try {
                var hasMatchingFiles = false
                val subfolders = mutableListOf<File>()
                
                directory.listFiles()?.forEach { file ->
                    when {
                        file.isFile -> {
                            val ext = file.extension.lowercase()
                            if (ext in extensions) {
                                hasMatchingFiles = true
                            }
                        }
                        file.isDirectory && !file.name.startsWith(".") -> {
                            subfolders.add(file)
                        }
                    }
                }
                
                if (hasMatchingFiles) {
                    foldersWithContent.add(directory)
                }
                
                subfolders.forEach { subfolder ->
                    searchRecursive(subfolder, currentDepth + 1)
                }
            } catch (e: Exception) {
            }
        }
        
        searchRecursive(rootDirectory, 0)
        
        return foldersWithContent
            .sortedBy { it.name.lowercase() }
            .map { it.toFileItem() }
    }

    /**
     * Busca y devuelve TODOS los archivos con las extensiones especificadas.
     */
    fun findAllFilesByExtensions(extensions: List<String>, maxDepth: Int = 6): List<FileItem> {
        val matchingFiles = mutableListOf<File>()
        
        fun searchRecursive(directory: File, currentDepth: Int) {
            if (currentDepth > maxDepth || !directory.exists() || !directory.isDirectory) return
            
            try {
                directory.listFiles()?.forEach { file ->
                    when {
                        file.isFile -> {
                            val ext = file.extension.lowercase()
                            if (ext in extensions) {
                                matchingFiles.add(file)
                            }
                        }
                        file.isDirectory && !file.name.startsWith(".") -> {
                            searchRecursive(file, currentDepth + 1)
                        }
                    }
                }
            } catch (e: Exception) {
            }
        }
        
        searchRecursive(rootDirectory, 0)
        
        return matchingFiles
            .sortedBy { it.name.lowercase() }
            .map { it.toFileItem() }
    }

    /**
     * Busca archivos por nombre.
     */
    fun searchFilesByName(path: String = "", query: String, maxDepth: Int = 6): List<FileItem> {
        if (query.isBlank()) return emptyList()
        
        val startDirectory = getSafeFile(path)
        
        if (!startDirectory.exists() || !startDirectory.isDirectory) {
            return emptyList()
        }
        
        val matchingFiles = mutableListOf<File>()
        
        fun searchRecursive(directory: File, currentDepth: Int) {
            if (currentDepth > maxDepth || !directory.exists() || !directory.isDirectory) return
            
            try {
                directory.listFiles()?.forEach { file ->
                    if (file.name.contains(query, ignoreCase = true)) {
                        matchingFiles.add(file)
                    }
                    if (file.isDirectory && !file.name.startsWith(".")) {
                        searchRecursive(file, currentDepth + 1)
                    }
                }
            } catch (e: Exception) {
            }
        }
        
        searchRecursive(startDirectory, 0)
        
        return matchingFiles
            .sortedBy { it.name.lowercase() }
            .map { it.toFileItem() }
    }

    /**
     * Lista directorios comunes.
     */
    fun listCommonMediaFolders(type: MediaType): List<FileItem> {
        val commonFolders = when (type) {
            MediaType.IMAGES -> listOf("DCIM", "Pictures", "Screenshots", "Camera")
            MediaType.VIDEOS -> listOf("DCIM", "Movies", "Video")
            MediaType.AUDIO -> listOf("Music", "Podcasts", "Recordings")
            MediaType.DOCUMENTS -> listOf("Documents", "Download")
            MediaType.DOWNLOADS -> listOf("Download")
        }
        
        return commonFolders
            .mapNotNull { folderName ->
                val folder = File(rootDirectory, folderName)
                if (folder.exists() && folder.isDirectory) {
                    folder.toFileItem()
                } else null
            }
    }

    /**
     * Crea una nueva carpeta.
     */
    fun createFolder(parentPath: String, folderName: String): FileItem? {
        val parentDir = getSafeFile(parentPath)

        if (!parentDir.exists() || !parentDir.isDirectory || !isPathSafe(parentDir)) {
            return null
        }

        if (folderName.isBlank() || folderName.contains("/") || folderName.contains("\\")) {
            return null
        }

        val newFolder = File(parentDir, folderName)

        if (newFolder.exists()) {
            return null
        }

        return try {
            if (newFolder.mkdir()) {
                newFolder.toFileItem()
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    sealed class SaveResult {
        data class Success(val file: FileItem) : SaveResult()
        data class Error(val reason: String) : SaveResult()
    }

    /** Guarda un archivo subido en el directorio indicado. */
    fun saveFile(parentPath: String, originalName: String, inputStream: InputStream, overwrite: Boolean = false): SaveResult {
        val targetDir = getSafeFile(parentPath)

        if (!ensureDirectory(targetDir)) {
            val errorReason = if (!isPathSafe(targetDir)) "Ruta no permitida" else "Sin acceso al directorio"
            return SaveResult.Error(errorReason)
        }

        val safeName = sanitizeFileName(originalName) ?: return SaveResult.Error("Nombre de archivo inválido")

        var destination = File(targetDir, safeName)
        if (!overwrite && destination.exists()) {
            destination = findAvailableName(destination)
        }

        if (!isPathSafe(destination)) return SaveResult.Error("Ruta de destino fuera del almacenamiento")

        return try {
            destination.outputStream().use { output ->
                inputStream.copyTo(output)
            }
            SaveResult.Success(destination.toFileItem())
        } catch (e: Exception) {
            SaveResult.Error(e.message ?: "Error de escritura en disco")
        }
    }

    /**
     * Helper para obtener un File de forma segura evitando rutas absolutas accidentales.
     */
    private fun getSafeFile(path: String): File {
        val cleanPath = path.trim().removePrefix("/").removePrefix("\\")
        return if (cleanPath.isEmpty()) rootDirectory else File(rootDirectory, cleanPath)
    }

    /**
     * Verifica que la ruta esté dentro del directorio permitido.
     */
    private fun isPathSafe(file: File): Boolean {
        return try {
            val rootPath = rootDirectory.canonicalPath
            val filePath = file.canonicalPath
            filePath == rootPath || filePath.startsWith(rootPath + File.separator)
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Obtiene la ruta relativa al directorio raíz.
     */
    private fun getRelativePath(file: File): String {
        return file.canonicalPath
            .removePrefix(rootDirectory.canonicalPath)
            .removePrefix(File.separator)
    }

    private fun ensureDirectory(dir: File): Boolean {
        return try {
            if (!dir.exists()) dir.mkdirs()
            dir.exists() && dir.isDirectory && isPathSafe(dir)
        } catch (e: Exception) {
            false
        }
    }

    private fun sanitizeFileName(name: String): String? {
        val cleaned = name.substringAfterLast("/", name)
            .substringAfterLast("\\", name)
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .trim()
        return if (cleaned.isBlank()) null else cleaned.take(255)
    }

    private fun findAvailableName(base: File): File {
        val parent = base.parentFile
        val name = base.nameWithoutExtension
        val ext = base.extension.let { if (it.isNotEmpty()) ".${it}" else "" }
        var counter = 1
        var candidate = base
        while (candidate.exists()) {
            candidate = File(parent, "$name ($counter)$ext")
            counter++
        }
        return candidate
    }

    private fun File.toFileItem(): FileItem {
        return FileItem(
            name = name,
            path = getRelativePath(this),
            isDirectory = isDirectory,
            size = if (isFile) length() else 0,
            lastModified = lastModified(),
            mimeType = if (isFile) getMimeType(name) else null
        )
    }

    private fun getMimeType(fileName: String): String? {
        val extension = fileName.substringAfterLast('.', "")
        return if (extension.isNotEmpty()) {
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.lowercase())
        } else null
    }

    companion object {
        @Volatile
        private var instance: FileSystemManager? = null

        fun getInstance(context: Context): FileSystemManager {
            return instance ?: synchronized(this) {
                instance ?: FileSystemManager(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }
}

enum class MediaType {
    IMAGES, VIDEOS, AUDIO, DOCUMENTS, DOWNLOADS
}
