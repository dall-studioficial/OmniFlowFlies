package dall.app.omniflow.mobile.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.ClipboardManager
import kotlinx.coroutines.CoroutineScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dall.app.omniflow.mobile.R
import dall.app.omniflow.core.utils.StorageUtils
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.mobile.ui.screens.DocumentsLibraryScreen
import dall.app.omniflow.mobile.ui.screens.FileExplorerScreen
import dall.app.omniflow.mobile.ui.screens.HomeScreen
import dall.app.omniflow.mobile.ui.screens.MediaLibraryScreen
import dall.app.omniflow.mobile.ui.screens.ServerScreen
import dall.app.omniflow.mobile.ui.screens.SettingsScreen
import dall.app.omniflow.mobile.ui.utils.isTablet
import kotlinx.coroutines.launch

/**
 * Pantalla principal para dispositivos MÓVILES.
 * Usa un Navigation Drawer para navegar entre secciones.
 * 
 * PATRÓN MVVM:
 * - View: Esta pantalla y las screens (FileExplorerScreen, ServerScreen, etc.)
 * - ViewModel: ServerViewModel, LocalFileViewModel
 * - Model: FileItem, ServerState, etc.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileMainScreen(
    serverViewModel: ServerViewModel,
    fileViewModel: LocalFileViewModel,
    onThemeChanged: (String) -> Unit = {},
    onDynamicColorChanged: (Boolean) -> Unit = {},
    onLanguageChanged: (String) -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    
    // Sección seleccionada (por defecto HOME)
    var selectedSection by rememberSaveable { mutableStateOf(DrawerSection.HOME) }
    
    // Detectar si es tablet
    val isTabletDevice = isTablet()

    // Manejar el botón Atrás: si no estás en HOME, vuelve a HOME
    BackHandler(enabled = selectedSection != DrawerSection.HOME) {
        selectedSection = DrawerSection.HOME
    }

    if (isTabletDevice) {
        // Layout para tablets: Drawer permanente fijo a la izquierda
        PermanentNavigationDrawer(
            drawerContent = {
                PermanentDrawerSheet(
                    modifier = Modifier.width(280.dp),
                    drawerContainerColor = MaterialTheme.colorScheme.surface
                ) {
                    DrawerContent(
                        selectedSection = selectedSection,
                        onSectionSelected = { section ->
                            selectedSection = section
                        }
                    )
                }
            }
        ) {
            TabletContent(
                selectedSection = selectedSection,
                serverViewModel = serverViewModel,
                fileViewModel = fileViewModel,
                snackbarHostState = snackbarHostState,
                clipboardManager = clipboardManager,
                onThemeChanged = onThemeChanged,
                onDynamicColorChanged = onDynamicColorChanged,
                onLanguageChanged = onLanguageChanged,
                onSectionChanged = { section ->
                    selectedSection = section
                },
                scope = scope
            )
        }
    } else {
        // Layout para móviles: Drawer modal deslizable
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet {
                    DrawerContent(
                        selectedSection = selectedSection,
                        onSectionSelected = { section ->
                            selectedSection = section
                            scope.launch {
                                drawerState.close()
                            }
                        }
                    )
                }
            }
        ) {
                    Box(modifier = Modifier.fillMaxSize()) {
            when (selectedSection) {
                DrawerSection.HOME -> {
                    HomeScreen(
                        fileViewModel = fileViewModel,
                        serverViewModel = serverViewModel,
                        snackbarHostState = snackbarHostState,
                        onNavigateToImages = {
                            selectedSection = DrawerSection.IMAGENES
                            scope.launch { drawerState.close() }
                        },
                        onNavigateToVideos = {
                            selectedSection = DrawerSection.VIDEOS
                            scope.launch { drawerState.close() }
                        },
                        onNavigateToDocuments = {
                            selectedSection = DrawerSection.DOCUMENTOS
                            scope.launch { drawerState.close() }
                        },
                        onNavigateToServer = {
                            selectedSection = DrawerSection.SERVIDOR
                            scope.launch { drawerState.close() }
                        },
                        onNavigateToStorage = {
                            selectedSection = DrawerSection.ALMACENAMIENTO
                            scope.launch { drawerState.close() }
                        },
                        onNavigateToSettings = {
                            selectedSection = DrawerSection.AJUSTES
                        },
                        onOpenDrawer = {
                            scope.launch { drawerState.open() }
                        }
                    )
                }
                DrawerSection.ALMACENAMIENTO -> {
                    FileExplorerScreen(
                        viewModel = fileViewModel,
                        snackbarHostState = snackbarHostState,
                        onOpenDrawer = {
                            scope.launch {
                                drawerState.open()
                            }
                        }
                    )
                }
                DrawerSection.IMAGENES -> {
                    MediaLibraryScreen(
                        viewModel = fileViewModel,
                        title = stringResource(R.string.nav_images),
                        extensions = StorageUtils.Extensions.IMAGES,
                        snackbarHostState = snackbarHostState,
                        onOpenDrawer = {
                            scope.launch {
                                drawerState.open()
                            }
                        }
                    )
                }
                DrawerSection.VIDEOS -> {
                    MediaLibraryScreen(
                        viewModel = fileViewModel,
                        title = stringResource(R.string.nav_videos),
                        extensions = StorageUtils.Extensions.VIDEOS,
                        snackbarHostState = snackbarHostState,
                        onOpenDrawer = {
                            scope.launch {
                                drawerState.open()
                            }
                        }
                    )
                }
                DrawerSection.DOCUMENTOS -> {
                    DocumentsLibraryScreen(
                        viewModel = fileViewModel,
                        snackbarHostState = snackbarHostState,
                        onOpenDrawer = {
                            scope.launch {
                                drawerState.open()
                            }
                        }
                    )
                }
                DrawerSection.SERVIDOR -> {
                    ServerScreen(
                        viewModel = serverViewModel,
                        snackbarHostState = snackbarHostState,
                        onOpenDrawer = {
                            scope.launch {
                                drawerState.open()
                            }
                        },
                        onCopyUrl = { url ->
                            clipboardManager.setText(AnnotatedString(url))
                            scope.launch {
                                snackbarHostState.showSnackbar(context.getString(R.string.message_url_copied))
                            }
                        }
                    )
                }
                DrawerSection.AJUSTES -> {
                    SettingsScreen(
                        fileViewModel = fileViewModel,
                        snackbarHostState = snackbarHostState,
                        onThemeChanged = onThemeChanged,
                        onDynamicColorChanged = onDynamicColorChanged,
                        onLanguageChanged = onLanguageChanged,
                        onNavigateBack = {
                            selectedSection = DrawerSection.HOME
                        }
                    )
                }
            }
        }
        }
    }
}

/**
 * Contenido para tablets (sin necesidad de botón de menú).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TabletContent(
    selectedSection: DrawerSection,
    serverViewModel: ServerViewModel,
    fileViewModel: LocalFileViewModel,
    snackbarHostState: SnackbarHostState,
    clipboardManager: ClipboardManager,
    onThemeChanged: (String) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onLanguageChanged: (String) -> Unit,
    onSectionChanged: (DrawerSection) -> Unit,
    scope: CoroutineScope
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (selectedSection) {
                DrawerSection.HOME -> {
                    HomeScreen(
                        fileViewModel = fileViewModel,
                        serverViewModel = serverViewModel,
                        snackbarHostState = snackbarHostState,
                        onNavigateToImages = {
                            onSectionChanged(DrawerSection.IMAGENES)
                        },
                        onNavigateToVideos = {
                            onSectionChanged(DrawerSection.VIDEOS)
                        },
                        onNavigateToDocuments = {
                            onSectionChanged(DrawerSection.DOCUMENTOS)
                        },
                        onNavigateToServer = {
                            onSectionChanged(DrawerSection.SERVIDOR)
                        },
                        onNavigateToStorage = {
                            onSectionChanged(DrawerSection.ALMACENAMIENTO)
                        },
                        onNavigateToSettings = {
                            onSectionChanged(DrawerSection.AJUSTES)
                        },
                        onOpenDrawer = { /* No drawer button in tablet */ }
                    )
                }
                DrawerSection.ALMACENAMIENTO -> {
                    FileExplorerScreen(
                        viewModel = fileViewModel,
                        snackbarHostState = snackbarHostState,
                        onOpenDrawer = { /* No drawer button in tablet */ }
                    )
                }
                DrawerSection.IMAGENES -> {
                    MediaLibraryScreen(
                        viewModel = fileViewModel,
                        title = context.getString(R.string.nav_images),
                        extensions = dall.app.omniflow.core.utils.StorageUtils.Extensions.IMAGES,
                        snackbarHostState = snackbarHostState,
                        onOpenDrawer = { /* No drawer button in tablet */ }
                    )
                }
                DrawerSection.VIDEOS -> {
                    MediaLibraryScreen(
                        viewModel = fileViewModel,
                        title = context.getString(R.string.nav_videos),
                        extensions = dall.app.omniflow.core.utils.StorageUtils.Extensions.VIDEOS,
                        snackbarHostState = snackbarHostState,
                        onOpenDrawer = { /* No drawer button in tablet */ }
                    )
                }
                DrawerSection.DOCUMENTOS -> {
                    DocumentsLibraryScreen(
                        viewModel = fileViewModel,
                        snackbarHostState = snackbarHostState,
                        onOpenDrawer = { /* No drawer button in tablet */ }
                    )
                }
                DrawerSection.SERVIDOR -> {
                    ServerScreen(
                        viewModel = serverViewModel,
                        snackbarHostState = snackbarHostState,
                        onOpenDrawer = { /* No drawer button in tablet */ },
                        onCopyUrl = { url ->
                            clipboardManager.setText(AnnotatedString(url))
                            scope.launch {
                                snackbarHostState.showSnackbar(context.getString(R.string.message_url_copied))
                            }
                        }
                    )
                }
                DrawerSection.AJUSTES -> {
                    SettingsScreen(
                        fileViewModel = fileViewModel,
                        snackbarHostState = snackbarHostState,
                        onThemeChanged = onThemeChanged,
                        onDynamicColorChanged = onDynamicColorChanged,
                        onLanguageChanged = onLanguageChanged,
                        onNavigateBack = { /* Not used in tablet */ }
                    )
                }
            }
        }
    }
}

/**
 * Contenido del Navigation Drawer.
 */
@Composable
private fun DrawerContent(
    selectedSection: DrawerSection,
    onSectionSelected: (DrawerSection) -> Unit
) {
    // Estados de expansión (inicialmente todas expandidas)
    var almacenamientoExpanded by remember { mutableStateOf(true) }
    var bibliotecasExpanded by remember { mutableStateOf(true) }
    var toolsExpanded by remember { mutableStateOf(true) }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp)
    ) {
        // Encabezado
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp)
        )
        
        // Categoría: ALMACENAMIENTO
        DrawerCategoryHeader(
            title = stringResource(R.string.category_storage),
            expanded = almacenamientoExpanded,
            onClick = { almacenamientoExpanded = !almacenamientoExpanded }
        )
        
        AnimatedVisibility(
            visible = almacenamientoExpanded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column {
                DrawerMenuItem(
                    icon = Icons.Default.Home,
                    label = stringResource(R.string.nav_home),
                    selected = selectedSection == DrawerSection.HOME,
                    onClick = { onSectionSelected(DrawerSection.HOME) }
                )
                DrawerMenuItem(
                    icon = Icons.Default.Storage,
                    label = stringResource(R.string.nav_storage),
                    selected = selectedSection == DrawerSection.ALMACENAMIENTO,
                    onClick = { onSectionSelected(DrawerSection.ALMACENAMIENTO) }
                )
            }
        }
        
        // Categoría: BIBLIOTECAS
        DrawerCategoryHeader(
            title = stringResource(R.string.category_libraries),
            expanded = bibliotecasExpanded,
            onClick = { bibliotecasExpanded = !bibliotecasExpanded }
        )
        
        AnimatedVisibility(
            visible = bibliotecasExpanded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column {
                DrawerMenuItem(
                    icon = Icons.Default.Image,
                    label = stringResource(R.string.nav_images),
                    selected = selectedSection == DrawerSection.IMAGENES,
                    onClick = { onSectionSelected(DrawerSection.IMAGENES) }
                )
                
                DrawerMenuItem(
                    icon = Icons.Default.VideoLibrary,
                    label = stringResource(R.string.nav_videos),
                    selected = selectedSection == DrawerSection.VIDEOS,
                    onClick = { onSectionSelected(DrawerSection.VIDEOS) }
                )
                
                DrawerMenuItem(
                    icon = Icons.Default.Description,
                    label = stringResource(R.string.nav_documents),
                    selected = selectedSection == DrawerSection.DOCUMENTOS,
                    onClick = { onSectionSelected(DrawerSection.DOCUMENTOS) }
                )
            }
        }
        
        // Categoría: TOOLS
        DrawerCategoryHeader(
            title = stringResource(R.string.category_tools),
            expanded = toolsExpanded,
            onClick = { toolsExpanded = !toolsExpanded }
        )
        
        AnimatedVisibility(
            visible = toolsExpanded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column {
                DrawerMenuItem(
                    icon = Icons.Default.Cloud,
                    label = stringResource(R.string.nav_server),
                    selected = selectedSection == DrawerSection.SERVIDOR,
                    onClick = { onSectionSelected(DrawerSection.SERVIDOR) }
                )
                DrawerMenuItem(
                    icon = Icons.Default.Settings,
                    label = stringResource(R.string.nav_settings),
                    selected = selectedSection == DrawerSection.AJUSTES,
                    onClick = { onSectionSelected(DrawerSection.AJUSTES) }
                )
            }
        }
    }
}

/**
 * Header de categoría expandible en el drawer.
 */
@Composable
private fun DrawerCategoryHeader(
    title: String,
    expanded: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 28.dp, vertical = 12.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = if (expanded) Icons.Default.ExpandMore else Icons.Default.KeyboardArrowRight,
            contentDescription = stringResource(if (expanded) R.string.action_collapse else R.string.action_expand),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Item individual del drawer.
 */
@Composable
private fun DrawerMenuItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = label
            )
        },
        label = {
            Text(text = label)
        },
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

/**
 * Pantalla placeholder para secciones no implementadas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaceholderScreen(title: String, onOpenDrawer: () -> Unit) {
    Scaffold(
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0.dp),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Medium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = stringResource(R.string.action_open_menu)
                        )
                    }
                },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                windowInsets = androidx.compose.material3.TopAppBarDefaults.windowInsets
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            Column(
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                modifier = Modifier.padding(32.dp)
            ) {
                Text(
                    text = "🚧",
                    style = MaterialTheme.typography.displayLarge
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
                Text(
                    text = stringResource(R.string.placeholder_in_development, title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(4.dp))
                Text(
                    text = stringResource(R.string.placeholder_coming_soon),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
    }
}

/**
 * Secciones del Navigation Drawer.
 */
private enum class DrawerSection {
    HOME,
    ALMACENAMIENTO,
    IMAGENES,
    VIDEOS,
    DOCUMENTOS,
    SERVIDOR,
    AJUSTES
}
