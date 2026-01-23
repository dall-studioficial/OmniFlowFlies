package dall.app.omniflow.core.utils

import android.app.ActivityManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
import java.text.DecimalFormat
import kotlin.math.log10
import kotlin.math.pow

/**
 * Información de almacenamiento o memoria.
 */
data class StorageInfo(
    val name: String,
    val totalBytes: Long,
    val freeBytes: Long,
    val usedBytes: Long,
    val totalFormatted: String,
    val freeFormatted: String,
    val usedFormatted: String,
    val usagePercent: Float
)

/**
 * Utilidades para obtener información de almacenamiento y memoria.
 */
object StorageUtils {
    
    /**
     * Obtiene información del almacenamiento interno.
     */
    fun getInternalStorageInfo(context: Context): StorageInfo {
        val internalPath = Environment.getDataDirectory()
        val stat = StatFs(internalPath.path)
        
        val totalBytes = stat.totalBytes
        val freeBytes = stat.availableBytes
        val usedBytes = totalBytes - freeBytes
        val usagePercent = if (totalBytes > 0) usedBytes.toFloat() / totalBytes.toFloat() else 0f
        
        return StorageInfo(
            name = "Internal Storage",
            totalBytes = totalBytes,
            freeBytes = freeBytes,
            usedBytes = usedBytes,
            totalFormatted = formatBytes(totalBytes),
            freeFormatted = formatBytes(freeBytes),
            usedFormatted = formatBytes(usedBytes),
            usagePercent = usagePercent
        )
    }
    
    /**
     * Obtiene información del almacenamiento externo (si existe).
     * 
     * Nota: Environment.getExternalStorageDirectory() está deprecated desde API 29,
     * pero se mantiene para compatibilidad con el resto de la app. En futuras versiones
     * se debe migrar a Context.getExternalFilesDir() o MediaStore API.
     */
    fun getExternalStorageInfo(): StorageInfo {
        return try {
            if (Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED) {
                val externalPath = Environment.getExternalStorageDirectory()
                val stat = StatFs(externalPath.path)
                
                val totalBytes = stat.totalBytes
                val freeBytes = stat.availableBytes
                val usedBytes = totalBytes - freeBytes
                val usagePercent = if (totalBytes > 0) usedBytes.toFloat() / totalBytes.toFloat() else 0f
                
                StorageInfo(
                    name = "External Storage",
                    totalBytes = totalBytes,
                    freeBytes = freeBytes,
                    usedBytes = usedBytes,
                    totalFormatted = formatBytes(totalBytes),
                    freeFormatted = formatBytes(freeBytes),
                    usedFormatted = formatBytes(usedBytes),
                    usagePercent = usagePercent
                )
            } else {
                // Si no hay almacenamiento externo, devolver info vacía
                StorageInfo(
                    name = "External Storage",
                    totalBytes = 0,
                    freeBytes = 0,
                    usedBytes = 0,
                    totalFormatted = "N/A",
                    freeFormatted = "N/A",
                    usedFormatted = "N/A",
                    usagePercent = 0f
                )
            }
        } catch (e: Exception) {
            // En caso de error, devolver info vacía
            StorageInfo(
                name = "External Storage",
                totalBytes = 0,
                freeBytes = 0,
                usedBytes = 0,
                totalFormatted = "N/A",
                freeFormatted = "N/A",
                usedFormatted = "N/A",
                usagePercent = 0f
            )
        }
    }
    
    /**
     * Obtiene información de la memoria RAM.
     */
    fun getRamInfo(context: Context): StorageInfo {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        
        val totalBytes = memoryInfo.totalMem
        val freeBytes = memoryInfo.availMem
        val usedBytes = totalBytes - freeBytes
        val usagePercent = if (totalBytes > 0) usedBytes.toFloat() / totalBytes.toFloat() else 0f
        
        return StorageInfo(
            name = "Memory (RAM)",
            totalBytes = totalBytes,
            freeBytes = freeBytes,
            usedBytes = usedBytes,
            totalFormatted = formatBytes(totalBytes),
            freeFormatted = formatBytes(freeBytes),
            usedFormatted = formatBytes(usedBytes),
            usagePercent = usagePercent
        )
    }
    
    /**
     * Formatea bytes a una representación legible (KB, MB, GB, etc.).
     */
    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt()
        val value = bytes / 1024.0.pow(digitGroups.toDouble())
        
        val df = DecimalFormat("#.##")
        return "${df.format(value)} ${units[digitGroups]}"
    }

    /**
     * Extensiones comunes para tipos de medios/documentos.
     */
    object Extensions {
        val IMAGES = listOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic")
        val VIDEOS = listOf("mp4", "mkv", "avi", "mov", "webm")
        val DOCUMENTS = listOf("pdf", "doc", "docx", "txt", "ppt", "pptx", "xls", "xlsx")
    }

    /**
     * Obtiene el almacenamiento total interno en bytes.
     */
    fun getTotalInternalStorage(): Long {
        val path = Environment.getDataDirectory()
        val stat = StatFs(path.path)
        return stat.totalBytes
    }

    /**
     * Obtiene el almacenamiento usado interno en bytes.
     */
    fun getUsedInternalStorage(): Long {
        val path = Environment.getDataDirectory()
        val stat = StatFs(path.path)
        return stat.totalBytes - stat.availableBytes
    }

    /**
     * Formatea el tamaño en bytes a una representación legible (KB, MB, GB, etc.).
     */
    fun formatSize(bytes: Long): String = formatBytes(bytes)
}
