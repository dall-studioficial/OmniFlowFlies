package dall.app.omniflow.core.model

import kotlinx.serialization.Serializable

/**
 * Representa el resultado de la subida de un archivo individual.
 *
 * @param status "ok" o "error".
 * @param name Nombre del archivo original.
 * @param reason Motivo del fallo (si status es "error").
 */
@Serializable
data class FileUploadResult(
    val status: String,
    val name: String,
    val reason: String? = null
)

/**
 * Respuesta completa de la API para la operación de subida.
 *
 * @param success true si TODOS los archivos se subieron correctamente.
 * @param results Lista con el resultado de cada archivo.
 */
@Serializable
data class UploadApiResponse(
    val success: Boolean,
    val results: List<FileUploadResult>
)
