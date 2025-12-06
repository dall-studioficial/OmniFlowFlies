package dall.app.omniflow.core.model

import kotlinx.serialization.Serializable

/**
 * Representa un archivo o directorio del sistema de archivos.
 * Modelo para la API REST del servidor.
 */
@Serializable
data class FileItem(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Long,
    val mimeType: String? = null
) {
    /** Extensión del archivo (null para directorios) */
    val extension: String?
        get() = if (isDirectory) null else name.substringAfterLast('.', "").takeIf {
            it.isNotEmpty() && it != name
        }

    /** Tamaño formateado para mostrar en UI */
    val formattedSize: String
        get() = when {
            size < 1024 -> "$size B"
            size < 1024 * 1024 -> "${size / 1024} KB"
            size < 1024 * 1024 * 1024 -> "${size / (1024 * 1024)} MB"
            else -> "${size / (1024 * 1024 * 1024)} GB"
        }
}

/**
 * Respuesta de la API para listar directorios.
 */
@Serializable
data class DirectoryResponse(
    val currentPath: String,
    val parentPath: String?,
    val items: List<FileItem>
)

/**
 * Modelo para logs del servidor.
 */
data class ServerLog(
    val timestamp: Long = System.currentTimeMillis(),
    val level: LogLevel,
    val message: String
)

enum class LogLevel {
    INFO, WARNING, ERROR, DEBUG
}
