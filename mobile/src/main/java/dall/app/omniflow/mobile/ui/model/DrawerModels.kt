package dall.app.omniflow.mobile.ui.model

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Representa un ítem del Navigation Drawer.
 *
 * @param id Identificador único del ítem
 * @param icon Icono del ítem
 * @param title Título principal
 * @param subtitle Subtítulo opcional (ej: "112 GB", "480 MB")
 */
data class DrawerItem(
    val id: String,
    val icon: ImageVector,
    val title: String,
    val subtitle: String? = null
)

/**
 * Representa una sección del Navigation Drawer con cabecera.
 *
 * @param header Texto de la cabecera de sección (ej: "STORAGES", "LIBRARY")
 * @param items Lista de ítems de esta sección
 */
data class DrawerSection(
    val header: String,
    val items: List<DrawerItem>
)
