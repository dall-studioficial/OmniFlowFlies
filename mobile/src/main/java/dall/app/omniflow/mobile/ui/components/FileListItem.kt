package dall.app.omniflow.mobile.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dall.app.omniflow.core.model.FileItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Item de archivo o carpeta en vista de lista.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileListItem(
    item: FileItem,
    isSelected: Boolean = false,
    isSelectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
        } else {
            Color.Transparent
        },
        label = "bgColor"
    )

    val scale by animateFloatAsState(
        targetValue = if (isSelected) 0.98f else 1f,
        label = "scale"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        colors = CardDefaults.cardColors(
            containerColor = backgroundColor
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isSelected) 2.dp else 0.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icono del archivo o checkbox de selección
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isSelectionMode) {
                    Icon(
                        imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                        contentDescription = if (isSelected) "Seleccionado" else "No seleccionado",
                        tint = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        },
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    FileIcon(item = item)
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Información del archivo
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Tamaño (solo para archivos)
                    if (!item.isDirectory) {
                        Text(
                            text = item.formattedSize,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }

                    // Fecha de modificación
                    Text(
                        text = formatDate(item.lastModified),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }

            // Indicador de carpeta (flecha)
            if (item.isDirectory && !isSelectionMode) {
                Icon(
                    imageVector = Icons.Filled.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Item de archivo o carpeta en vista de grid.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileGridItem(
    item: FileItem,
    isSelected: Boolean = false,
    isSelectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        label = "bgColor"
    )

    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Checkbox de selección
            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    contentAlignment = Alignment.TopEnd
                ) {
                    Icon(
                        imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Icono grande
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(
                        color = getFileIconColor(item).copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = getFileIcon(item),
                    contentDescription = null,
                    tint = getFileIconColor(item),
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Nombre del archivo
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Tamaño o tipo
            Text(
                text = if (item.isDirectory) "Carpeta" else item.formattedSize,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
    }
}

/**
 * Icono del archivo según su tipo.
 */
@Composable
fun FileIcon(
    item: FileItem,
    modifier: Modifier = Modifier,
    size: Int = 40
) {
    val iconColor = getFileIconColor(item)

    Box(
        modifier = modifier
            .size(size.dp)
            .background(
                color = iconColor.copy(alpha = 0.15f),
                shape = RoundedCornerShape(10.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = getFileIcon(item),
            contentDescription = if (item.isDirectory) "Carpeta" else "Archivo ${item.extension}",
            tint = iconColor,
            modifier = Modifier.size((size * 0.55).dp)
        )
    }
}

/**
 * Obtiene el icono según el tipo de archivo.
 */
private fun getFileIcon(item: FileItem): ImageVector {
    if (item.isDirectory) return Icons.Filled.Folder

    return when (item.extension?.lowercase()) {
        // Imágenes
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "svg" -> Icons.Filled.Image
        // Videos
        "mp4", "mkv", "avi", "mov", "wmv", "flv", "webm" -> Icons.Filled.VideoFile
        // Audio
        "mp3", "wav", "flac", "aac", "ogg", "wma", "m4a" -> Icons.Filled.AudioFile
        // Documentos
        "pdf" -> Icons.Filled.PictureAsPdf
        "doc", "docx", "txt", "rtf", "odt" -> Icons.Filled.Description
        // Por defecto
        else -> Icons.Filled.InsertDriveFile
    }
}

/**
 * Obtiene el color del icono según el tipo de archivo.
 */
private fun getFileIconColor(item: FileItem): Color {
    if (item.isDirectory) return Color(0xFF4FC3F7) // Azul claro

    return when (item.extension?.lowercase()) {
        // Imágenes - Verde
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "svg" -> Color(0xFF66BB6A)
        // Videos - Rojo/Naranja
        "mp4", "mkv", "avi", "mov", "wmv", "flv", "webm" -> Color(0xFFEF5350)
        // Audio - Púrpura
        "mp3", "wav", "flac", "aac", "ogg", "wma", "m4a" -> Color(0xFFAB47BC)
        // PDF - Rojo
        "pdf" -> Color(0xFFE53935)
        // Documentos - Azul
        "doc", "docx", "txt", "rtf", "odt" -> Color(0xFF42A5F5)
        // APK - Verde Android
        "apk" -> Color(0xFF8BC34A)
        // Archivos comprimidos - Amarillo
        "zip", "rar", "7z", "tar", "gz" -> Color(0xFFFFCA28)
        // Por defecto - Gris
        else -> Color(0xFF78909C)
    }
}

/**
 * Formatea la fecha de modificación.
 */
private fun formatDate(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp

    return when {
        diff < 60_000 -> "Ahora"
        diff < 3_600_000 -> "${diff / 60_000} min"
        diff < 86_400_000 -> "${diff / 3_600_000} h"
        diff < 604_800_000 -> "${diff / 86_400_000} días"
        else -> {
            val format = SimpleDateFormat("dd/MM/yy", Locale.getDefault())
            format.format(Date(timestamp))
        }
    }
}
