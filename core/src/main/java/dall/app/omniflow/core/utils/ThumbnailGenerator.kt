package dall.app.omniflow.core.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.util.LruCache
import java.io.File

/**
 * Generador de miniaturas con caché en memoria para imágenes, videos y carpetas.
 */
object ThumbnailGenerator {

    private const val DEFAULT_THUMBNAIL_SIZE = 200
    private const val MAX_CACHE_ENTRIES = 100

    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_ENTRIES) {}

    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "bmp", "gif")
    private val videoExtensions = setOf("mp4", "mkv", "avi", "mov", "webm", "3gp")

    fun generateThumbnail(context: Context, file: File): Bitmap? {
        if (!file.exists() || !file.isFile) return null

        val cacheKey = "${file.absolutePath}_${file.lastModified()}"
        cache.get(cacheKey)?.let { return it }

        val ext = file.extension.lowercase()
        val bitmap = when {
            ext in imageExtensions -> decodeSampledBitmap(file, DEFAULT_THUMBNAIL_SIZE, DEFAULT_THUMBNAIL_SIZE)
            ext in videoExtensions -> extractVideoThumbnail(file)
            else -> null
        }

        if (bitmap != null) {
            cache.put(cacheKey, bitmap)
        }
        return bitmap
    }

    fun getFirstImageFromFolder(folder: File): Bitmap? {
        if (!folder.exists() || !folder.isDirectory) return null
        val firstImage = folder.listFiles()
            ?.firstOrNull { it.isFile && it.extension.lowercase() in imageExtensions }
            ?: return null
        return decodeSampledBitmap(firstImage, DEFAULT_THUMBNAIL_SIZE, DEFAULT_THUMBNAIL_SIZE)
    }

    private fun decodeSampledBitmap(file: File, reqWidth: Int, reqHeight: Int): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, options)
            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
            options.inJustDecodeBounds = false
            BitmapFactory.decodeFile(file.absolutePath, options)
        } catch (e: Exception) {
            null
        }
    }

    private fun extractVideoThumbnail(file: File): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.frameAtTime
        } catch (e: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
