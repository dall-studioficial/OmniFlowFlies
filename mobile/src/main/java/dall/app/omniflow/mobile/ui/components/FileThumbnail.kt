package dall.app.omniflow.mobile.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dall.app.omniflow.core.model.FileItem
import dall.app.omniflow.core.utils.ThumbnailGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Componente que muestra un thumbnail para archivos.
 * Soporta imágenes, videos, audio, PDF, APK y carpetas.
 * 
 * @param showFolderThumbnails Si true, muestra thumbnails de carpetas (primera imagen).
 *        Por defecto false (solo mostrar ícono de carpeta).
 */
@Composable
fun FileThumbnail(
    item: FileItem,
    rootPath: File,
    size: Dp = 48.dp,
    showFolderThumbnails: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var thumbnail by remember(item.path) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(item.path) { mutableStateOf(true) }

    // Cargar thumbnail en segundo plano
    LaunchedEffect(item.path, showFolderThumbnails) {
        isLoading = true
        thumbnail = withContext(Dispatchers.IO) {
            try {
                val file = File(rootPath, item.path)
                if (item.isDirectory) {
                    // Para carpetas, solo obtener thumbnail si está habilitado
                    if (showFolderThumbnails) {
                        ThumbnailGenerator.getFirstImageFromFolder(file)
                    } else {
                        null // No generar thumbnail, solo mostrar ícono
                    }
                } else {
                    // Para archivos, generar thumbnail según el tipo
                    ThumbnailGenerator.generateThumbnail(context, file)
                }
            } catch (e: Exception) {
                null
            }
        }
        isLoading = false
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        when {
            isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(size / 2),
                    strokeWidth = 2.dp
                )
            }
            thumbnail != null -> {
                Image(
                    bitmap = thumbnail!!.asImageBitmap(),
                    contentDescription = item.name,
                    modifier = Modifier.size(size),
                    contentScale = ContentScale.Crop
                )
            }
            else -> {
                // Fallback a icono según tipo
                Icon(
                    imageVector = getFileIcon(item),
                    contentDescription = item.name,
                    modifier = Modifier.size(size / 2),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Obtiene el icono apropiado según el tipo de archivo.
 */
private fun getFileIcon(item: FileItem): ImageVector {
    if (item.isDirectory) return Icons.Default.Folder

    return when (item.extension?.lowercase()) {
        in listOf("jpg", "jpeg", "png", "gif", "bmp", "webp", "heic", "heif") -> Icons.Default.Image
        in listOf("mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "3gp") -> Icons.Default.VideoFile
        in listOf("mp3", "wav", "flac", "aac", "ogg", "m4a", "wma", "opus") -> Icons.Default.AudioFile
        "pdf" -> Icons.Default.PictureAsPdf
        "apk" -> Icons.Default.Android
        in listOf("txt", "doc", "docx", "xls", "xlsx", "ppt", "pptx") -> Icons.Default.Description
        else -> Icons.Default.InsertDriveFile
    }
}
