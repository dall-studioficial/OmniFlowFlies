package dall.app.omniflow.mobile.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dall.app.omniflow.mobile.R
import dall.app.omniflow.mobile.ui.model.AppDrawerSection

/**
 * Contenido del Navigation Drawer principal.
 */
@Composable
fun MainDrawerContent(
    selectedSection: AppDrawerSection,
    onSectionSelected: (AppDrawerSection) -> Unit
) {
    var storageExpanded by remember { mutableStateOf(true) }
    var librariesExpanded by remember { mutableStateOf(true) }
    var toolsExpanded by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp)
        )

        DrawerCategoryHeader(
            title = stringResource(R.string.category_storage),
            expanded = storageExpanded,
            onClick = { storageExpanded = !storageExpanded }
        )

        AnimatedVisibility(visible = storageExpanded, enter = expandVertically(), exit = shrinkVertically()) {
            Column {
                DrawerMenuItem(Icons.Default.Home, stringResource(R.string.nav_home), selectedSection == AppDrawerSection.HOME) { onSectionSelected(AppDrawerSection.HOME) }
                DrawerMenuItem(Icons.Default.Storage, stringResource(R.string.nav_storage), selectedSection == AppDrawerSection.ALMACENAMIENTO) { onSectionSelected(AppDrawerSection.ALMACENAMIENTO) }
            }
        }

        DrawerCategoryHeader(stringResource(R.string.category_libraries), librariesExpanded) { librariesExpanded = !librariesExpanded }

        AnimatedVisibility(visible = librariesExpanded, enter = expandVertically(), exit = shrinkVertically()) {
            Column {
                DrawerMenuItem(Icons.Default.Image, stringResource(R.string.nav_images), selectedSection == AppDrawerSection.IMAGENES) { onSectionSelected(AppDrawerSection.IMAGENES) }
                DrawerMenuItem(Icons.Default.VideoLibrary, stringResource(R.string.nav_videos), selectedSection == AppDrawerSection.VIDEOS) { onSectionSelected(AppDrawerSection.VIDEOS) }
                DrawerMenuItem(Icons.Default.Description, stringResource(R.string.nav_documents), selectedSection == AppDrawerSection.DOCUMENTOS) { onSectionSelected(AppDrawerSection.DOCUMENTOS) }
            }
        }

        DrawerCategoryHeader(stringResource(R.string.category_tools), toolsExpanded) { toolsExpanded = !toolsExpanded }

        AnimatedVisibility(visible = toolsExpanded, enter = expandVertically(), exit = shrinkVertically()) {
            Column {
                DrawerMenuItem(Icons.Default.Cloud, stringResource(R.string.nav_server), selectedSection == AppDrawerSection.SERVIDOR) { onSectionSelected(AppDrawerSection.SERVIDOR) }
                DrawerMenuItem(Icons.Default.Settings, stringResource(R.string.nav_settings), selectedSection == AppDrawerSection.AJUSTES) { onSectionSelected(AppDrawerSection.AJUSTES) }
                DrawerMenuItem(Icons.Default.Info, stringResource(R.string.nav_about), selectedSection == AppDrawerSection.ACERCA) { onSectionSelected(AppDrawerSection.ACERCA) }
            }
        }
    }
}

@Composable
private fun DrawerCategoryHeader(title: String, expanded: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 28.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Icon(
            imageVector = if (expanded) Icons.Default.ExpandMore else Icons.Default.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DrawerMenuItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    NavigationDrawerItem(
        icon = { Icon(icon, contentDescription = null) },
        label = { Text(label) },
        selected = selected,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary
        )
    )
}
