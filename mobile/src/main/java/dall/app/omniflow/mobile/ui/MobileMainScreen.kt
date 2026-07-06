package dall.app.omniflow.mobile.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import dall.app.omniflow.mobile.R
import dall.app.omniflow.core.utils.StorageUtils.Extensions
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.mobile.ui.components.MainDrawerContent
import dall.app.omniflow.mobile.ui.model.AppDrawerSection
import dall.app.omniflow.mobile.ui.screens.*
import dall.app.omniflow.mobile.ui.utils.isTablet
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileMainScreen(
    serverViewModel: ServerViewModel,
    fileViewModel: LocalFileViewModel,
    initialLanguage: String,
    onThemeChanged: (String) -> Unit = {},
    onDynamicColorChanged: (Boolean) -> Unit = {},
    onLanguageChanged: (String) -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val messageUrlCopied = stringResource(R.string.message_url_copied)

    var selectedSection by rememberSaveable { mutableStateOf(AppDrawerSection.HOME) }
    val isTabletDevice = isTablet()

    BackHandler(enabled = selectedSection != AppDrawerSection.HOME) {
        selectedSection = AppDrawerSection.HOME
    }

    if (isTabletDevice) {
        PermanentNavigationDrawer(
            drawerContent = {
                PermanentDrawerSheet(
                    modifier = Modifier.width(280.dp),
                    drawerContainerColor = MaterialTheme.colorScheme.surface
                ) {
                    MainDrawerContent(selectedSection = selectedSection) { section ->
                        selectedSection = section
                    }
                }
            }
        ) {
            TabletContent(
                selectedSection = selectedSection,
                serverViewModel = serverViewModel,
                fileViewModel = fileViewModel,
                snackbarHostState = snackbarHostState,
                initialLanguage = initialLanguage,
                onThemeChanged = onThemeChanged,
                onDynamicColorChanged = onDynamicColorChanged,
                onLanguageChanged = onLanguageChanged,
                onSectionChanged = { selectedSection = it },
                onCopyUrl = { url ->
                    clipboardManager.setText(AnnotatedString(url))
                    scope.launch { snackbarHostState.showSnackbar(messageUrlCopied) }
                }
            )
        }
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet {
                    MainDrawerContent(selectedSection = selectedSection) { section ->
                        selectedSection = section
                        scope.launch { drawerState.close() }
                    }
                }
            }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                MainContentSwitcher(
                    selectedSection = selectedSection,
                    serverViewModel = serverViewModel,
                    fileViewModel = fileViewModel,
                    snackbarHostState = snackbarHostState,
                    initialLanguage = initialLanguage,
                    onThemeChanged = onThemeChanged,
                    onDynamicColorChanged = onDynamicColorChanged,
                    onLanguageChanged = onLanguageChanged,
                    onSectionChanged = { selectedSection = it },
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onCopyUrl = { url ->
                        clipboardManager.setText(AnnotatedString(url))
                        scope.launch { snackbarHostState.showSnackbar(messageUrlCopied) }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainContentSwitcher(
    selectedSection: AppDrawerSection,
    serverViewModel: ServerViewModel,
    fileViewModel: LocalFileViewModel,
    snackbarHostState: SnackbarHostState,
    initialLanguage: String,
    onThemeChanged: (String) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onLanguageChanged: (String) -> Unit,
    onSectionChanged: (AppDrawerSection) -> Unit,
    onOpenDrawer: () -> Unit,
    onCopyUrl: (String) -> Unit
) {
    when (selectedSection) {
        AppDrawerSection.HOME -> HomeScreen(
            fileViewModel = fileViewModel,
            serverViewModel = serverViewModel,
            snackbarHostState = snackbarHostState,
            onNavigateToImages = { onSectionChanged(AppDrawerSection.IMAGENES) },
            onNavigateToVideos = { onSectionChanged(AppDrawerSection.VIDEOS) },
            onNavigateToDocuments = { onSectionChanged(AppDrawerSection.DOCUMENTOS) },
            onNavigateToServer = { onSectionChanged(AppDrawerSection.SERVIDOR) },
            onNavigateToStorage = { onSectionChanged(AppDrawerSection.ALMACENAMIENTO) },
            onNavigateToSettings = { onSectionChanged(AppDrawerSection.AJUSTES) },
            onOpenDrawer = onOpenDrawer
        )
        AppDrawerSection.ALMACENAMIENTO -> FileExplorerScreen(
            viewModel = fileViewModel,
            snackbarHostState = snackbarHostState,
            onOpenDrawer = onOpenDrawer
        )
        AppDrawerSection.IMAGENES -> MediaLibraryScreen(
            viewModel = fileViewModel,
            title = stringResource(R.string.nav_images),
            extensions = Extensions.IMAGES,
            snackbarHostState = snackbarHostState,
            onOpenDrawer = onOpenDrawer
        )
        AppDrawerSection.VIDEOS -> MediaLibraryScreen(
            viewModel = fileViewModel,
            title = stringResource(R.string.nav_videos),
            extensions = Extensions.VIDEOS,
            snackbarHostState = snackbarHostState,
            onOpenDrawer = onOpenDrawer
        )
        AppDrawerSection.DOCUMENTOS -> DocumentsLibraryScreen(
            viewModel = fileViewModel,
            snackbarHostState = snackbarHostState,
            onOpenDrawer = onOpenDrawer
        )
        AppDrawerSection.SERVIDOR -> ServerScreen(
            viewModel = serverViewModel,
            snackbarHostState = snackbarHostState,
            onOpenDrawer = onOpenDrawer,
            onCopyUrl = onCopyUrl
        )
        AppDrawerSection.AJUSTES -> SettingsScreen(
            fileViewModel = fileViewModel,
            snackbarHostState = snackbarHostState,
            initialLanguage = initialLanguage,
            onThemeChanged = onThemeChanged,
            onDynamicColorChanged = onDynamicColorChanged,
            onLanguageChanged = onLanguageChanged,
            onNavigateBack = { onSectionChanged(AppDrawerSection.HOME) }
        )
        AppDrawerSection.ACERCA -> AboutScreen(
            onNavigateBack = { onSectionChanged(AppDrawerSection.HOME) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TabletContent(
    selectedSection: AppDrawerSection,
    serverViewModel: ServerViewModel,
    fileViewModel: LocalFileViewModel,
    snackbarHostState: SnackbarHostState,
    initialLanguage: String,
    onThemeChanged: (String) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onLanguageChanged: (String) -> Unit,
    onSectionChanged: (AppDrawerSection) -> Unit,
    onCopyUrl: (String) -> Unit
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            MainContentSwitcher(
                selectedSection = selectedSection,
                serverViewModel = serverViewModel,
                fileViewModel = fileViewModel,
                snackbarHostState = snackbarHostState,
                initialLanguage = initialLanguage,
                onThemeChanged = onThemeChanged,
                onDynamicColorChanged = onDynamicColorChanged,
                onLanguageChanged = onLanguageChanged,
                onSectionChanged = onSectionChanged,
                onOpenDrawer = {},
                onCopyUrl = onCopyUrl
            )
        }
    }
}
