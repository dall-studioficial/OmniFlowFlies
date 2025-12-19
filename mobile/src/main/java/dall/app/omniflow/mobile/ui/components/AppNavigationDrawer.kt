package dall.app.omniflow.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dall.app.omniflow.mobile.ui.model.DrawerItem
import dall.app.omniflow.mobile.ui.model.DrawerSection

/**
 * Drawer Sheet personalizado con el contenido completo del Navigation Drawer.
 */
@Composable
fun AppDrawerContent(
    selectedItemId: String,
    onItemSelected: (DrawerItem) -> Unit,
    modifier: Modifier = Modifier,
    internalStorageSize: String = "...",
    systemStorageSize: String = "..."
) {
    ModalDrawerSheet(
        modifier = modifier,
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            // Header del Drawer
            DrawerHeader()

            Spacer(modifier = Modifier.height(8.dp))

            // Renderizar todas las secciones con datos dinámicos
            getDrawerSections(
                internalStorageSize = internalStorageSize,
                systemStorageSize = systemStorageSize
            ).forEach { section ->
                DrawerSectionHeader(title = section.header)
                section.items.forEach { item ->
                    DrawerMenuItem(
                        item = item,
                        selected = item.id == selectedItemId,
                        onClick = { onItemSelected(item) }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

/**
 * Header del Navigation Drawer (Icono + Título de la app).
 */
@Composable
private fun DrawerHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Icono de la app
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "📱",
                fontSize = 28.sp
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Título
        Text(
            text = "OmniFlow",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

/**
 * Cabecera de sección (ej: "STORAGES", "LIBRARY", "FOLDERS").
 */
@Composable
private fun DrawerSectionHeader(title: String) {
    Text(
        text = title,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    )
}

/**
 * Ítem individual del Navigation Drawer.
 * Muestra icono, título y subtítulo opcional.
 */
@Composable
private fun DrawerMenuItem(
    item: DrawerItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        icon = {
            Icon(
                imageVector = item.icon,
                contentDescription = item.title,
                modifier = Modifier.size(24.dp)
            )
        },
        label = {
            Column {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge
                )
                // Mostrar subtítulo si existe
                item.subtitle?.let { subtitle ->
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        },
        selected = selected,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            unselectedContainerColor = Color.Transparent
        )
    )
}

/**
 * Define todas las secciones y sus ítems del Navigation Drawer.
 * Usa datos dinámicos de almacenamiento.
 */
private fun getDrawerSections(
    internalStorageSize: String = "...",
    systemStorageSize: String = "..."
): List<DrawerSection> {
    return listOf(
        // SECCIÓN: STORAGES
        DrawerSection(
            header = "STORAGES",
            items = listOf(
                DrawerItem(
                    id = "home",
                    icon = Icons.Default.Home,
                    title = "Home"
                ),
                DrawerItem(
                    id = "internal_storage",
                    icon = Icons.Default.Save,
                    title = "Internal Storage",
                    subtitle = internalStorageSize
                ),
                DrawerItem(
                    id = "system_storage",
                    icon = Icons.Default.PhoneAndroid,
                    title = "System Storage",
                    subtitle = systemStorageSize
                ),
                DrawerItem(
                    id = "rooted_storage",
                    icon = Icons.Default.Tag,
                    title = "Rooted Storage",
                    subtitle = "empty"
                )
            )
        ),

        // SECCIÓN: LIBRARY
        DrawerSection(
            header = "LIBRARY",
            items = listOf(
                DrawerItem(
                    id = "recent",
                    icon = Icons.Default.Schedule,
                    title = "Recent"
                ),
                DrawerItem(
                    id = "favorites",
                    icon = Icons.Default.Star,
                    title = "Favorites"
                ),
                DrawerItem(
                    id = "images",
                    icon = Icons.Default.Image,
                    title = "Images"
                ),
                DrawerItem(
                    id = "video",
                    icon = Icons.Default.VideoFile,
                    title = "Video"
                ),
                DrawerItem(
                    id = "audio",
                    icon = Icons.Default.AudioFile,
                    title = "Audio"
                ),
                DrawerItem(
                    id = "documents",
                    icon = Icons.Default.Description,
                    title = "Documents"
                ),
                DrawerItem(
                    id = "archives",
                    icon = Icons.Default.Archive,
                    title = "Archives"
                ),
                DrawerItem(
                    id = "apk",
                    icon = Icons.Default.SdCard,
                    title = "APK"
                ),
                DrawerItem(
                    id = "trash",
                    icon = Icons.Default.Delete,
                    title = "Trash"
                )
            )
        ),

        // SECCIÓN: FOLDERS
        DrawerSection(
            header = "FOLDERS",
            items = listOf(
                DrawerItem(
                    id = "downloads",
                    icon = Icons.Default.FolderOpen,
                    title = "Downloads"
                )
            )
        )
    )
}
