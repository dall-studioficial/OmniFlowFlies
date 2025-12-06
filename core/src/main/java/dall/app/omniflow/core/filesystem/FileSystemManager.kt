package dall.app.omniflow.core.filesystem

import android.content.Context
import android.os.Environment
import android.webkit.MimeTypeMap
import dall.app.omniflow.core.model.DirectoryResponse
import dall.app.omniflow.core.model.FileItem
import java.io.File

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
        val targetDir = if (path.isEmpty()) {
            rootDirectory
        } else {
            File(rootDirectory, path)
        }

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
        val file = File(rootDirectory, path)
        return if (file.exists() && isPathSafe(file)) {
            file.toFileItem()
        } else null
    }

    /**
     * Lee el contenido de un archivo como bytes.
     */
    fun readFile(path: String): ByteArray? {
        val file = File(rootDirectory, path)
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
        val file = File(rootDirectory, path)
        return if (file.exists() && file.isFile && isPathSafe(file)) {
            file
        } else null
    }

    /**
     * Renombra un archivo o carpeta.
     *
     * @param path Ruta del archivo actual
     * @param newName Nuevo nombre para el archivo
     * @return FileItem actualizado si fue exitoso, null si falló
     */
    fun renameFile(path: String, newName: String): FileItem? {
        val file = File(rootDirectory, path)

        if (!file.exists() || !isPathSafe(file)) {
            return null
        }

        // Validar nombre nuevo
        if (newName.isBlank() || newName.contains("/") || newName.contains("\\")) {
            return null
        }

        val newFile = File(file.parentFile, newName)

        // Verificar que no exista un archivo con ese nombre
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
     * Elimina un archivo o carpeta (recursivamente si es directorio).
     *
     * @param path Ruta del archivo a eliminar
     * @return true si se eliminó correctamente, false si falló
     */
    fun deleteFile(path: String): Boolean {
        val file = File(rootDirectory, path)

        if (!file.exists() || !isPathSafe(file)) {
            return false
        }

        // Prevenir eliminar el directorio raíz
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
     * Crea una nueva carpeta.
     *
     * @param parentPath Ruta del directorio padre
     * @param folderName Nombre de la nueva carpeta
     * @return FileItem de la carpeta creada, null si falló
     */
    fun createFolder(parentPath: String, folderName: String): FileItem? {
        val parentDir = if (parentPath.isEmpty()) {
            rootDirectory
        } else {
            File(rootDirectory, parentPath)
        }

        if (!parentDir.exists() || !parentDir.isDirectory || !isPathSafe(parentDir)) {
            return null
        }

        // Validar nombre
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

    /**
     * Verifica que la ruta esté dentro del directorio permitido.
     * Previene ataques de path traversal.
     */
    private fun isPathSafe(file: File): Boolean {
        return try {
            file.canonicalPath.startsWith(rootDirectory.canonicalPath)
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

    /**
     * Convierte un File a FileItem.
     */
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

    /**
     * Obtiene el MIME type de un archivo basado en su extensión.
     */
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
