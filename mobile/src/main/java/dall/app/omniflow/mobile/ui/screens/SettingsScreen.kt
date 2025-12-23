package dall.app.omniflow.mobile.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dall.app.omniflow.mobile.R
import dall.app.omniflow.core.preferences.AppPreferences
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.SortBy
import dall.app.omniflow.core.viewmodel.ViewType
import kotlinx.coroutines.launch

/**
 * Pantalla de Ajustes de la aplicación.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    fileViewModel: LocalFileViewModel,
    snackbarHostState: SnackbarHostState,
    onThemeChanged: (String) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onLanguageChanged: (String) -> Unit = {},
    onNavigateBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    
    val viewType by fileViewModel.viewType.collectAsState()
    val sortBy by fileViewModel.sortBy.collectAsState()
    val showHiddenFiles by fileViewModel.showHiddenFiles.collectAsState()
    
    // Obtener tema actual guardado
    val appPreferences = remember { AppPreferences(context) }
    var selectedTheme by remember { 
        mutableStateOf(
            when(appPreferences.getTheme()) {
                AppPreferences.THEME_LIGHT -> context.getString(R.string.settings_theme_light)
                AppPreferences.THEME_DARK -> context.getString(R.string.settings_theme_dark)
                else -> context.getString(R.string.settings_theme_system)
            }
        )
    }
    
    // Estado de colores dinámicos
    var useDynamicColor by remember { mutableStateOf(appPreferences.getDynamicColor()) }
    
    // Estado de idioma
    var selectedLanguage by remember {
        mutableStateOf(
            when(appPreferences.getLanguage()) {
                AppPreferences.LANGUAGE_ENGLISH -> context.getString(R.string.settings_language_english)
                AppPreferences.LANGUAGE_SPANISH -> context.getString(R.string.settings_language_spanish)
                AppPreferences.LANGUAGE_KOREAN -> context.getString(R.string.settings_language_korean)
                else -> context.getString(R.string.settings_language_system)
            }
        )
    }
    
    var showThemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0.dp),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        fontWeight = FontWeight.Medium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Sección: VISUALIZACIÓN
            SectionCard(title = stringResource(R.string.settings_visualization)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingItemWithSwitch(
                        icon = if (showHiddenFiles) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        title = stringResource(R.string.settings_hidden_files),
                        description = stringResource(R.string.settings_hidden_files_desc),
                        checked = showHiddenFiles,
                        onCheckedChange = { fileViewModel.toggleShowHiddenFiles() }
                    )
                    
                    SettingItemClickable(
                        icon = Icons.Default.GridView,
                        title = stringResource(R.string.settings_default_view),
                        description = if (viewType == ViewType.LIST) stringResource(R.string.view_list) else stringResource(R.string.view_grid),
                        onClick = { fileViewModel.toggleViewType() }
                    )
                    
                    SettingItemClickable(
                        icon = Icons.AutoMirrored.Filled.Sort,
                        title = stringResource(R.string.settings_sorting),
                        description = when(sortBy) {
                            SortBy.NAME -> stringResource(R.string.sort_name)
                            SortBy.SIZE -> stringResource(R.string.sort_size)
                            SortBy.DATE -> stringResource(R.string.sort_date)
                            SortBy.TYPE -> stringResource(R.string.sort_type)
                        },
                        onClick = { showSortDialog = true }
                    )
                }
            }
            
            // Sección: APARIENCIA
            SectionCard(title = stringResource(R.string.settings_appearance)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingItemClickable(
                        icon = Icons.Default.DarkMode,
                        title = stringResource(R.string.settings_theme),
                        description = selectedTheme,
                        onClick = { showThemeDialog = true }
                    )
                    
                    SettingItemClickable(
                        icon = Icons.Default.Language,
                        title = stringResource(R.string.settings_language),
                        description = selectedLanguage,
                        onClick = { showLanguageDialog = true }
                    )
                    
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        SettingItemWithSwitch(
                            icon = Icons.Default.Palette,
                            title = stringResource(R.string.settings_dynamic_colors),
                            description = stringResource(R.string.settings_dynamic_colors_desc),
                            checked = useDynamicColor,
                            onCheckedChange = { enabled ->
                                useDynamicColor = enabled
                                onDynamicColorChanged(enabled)
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(
                                            if (enabled) R.string.message_dynamic_colors_enabled 
                                            else R.string.message_dynamic_colors_disabled
                                        )
                                    )
                                }
                            }
                        )
                    }
                }
            }
            
            // Sección: ALMACENAMIENTO
            SectionCard(title = stringResource(R.string.settings_storage)) {
                Column {
                    SettingItemClickable(
                        icon = Icons.Default.CleaningServices,
                        title = stringResource(R.string.settings_clear_cache),
                        description = stringResource(R.string.settings_clear_cache_desc),
                        onClick = {
                            try {
                                context.cacheDir.deleteRecursively()
                                scope.launch {
                                    snackbarHostState.showSnackbar(context.getString(R.string.message_cache_cleared))
                                }
                            } catch (e: Exception) {
                                scope.launch {
                                    snackbarHostState.showSnackbar(context.getString(R.string.message_cache_error))
                                }
                            }
                        }
                    )
                }
            }
            
            // Sección: ACERCA DE
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAboutDialog = true }
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.about_version),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
    
    // Diálogo de Tema
    if (showThemeDialog) {
        ThemeDialog(
            selectedTheme = selectedTheme,
            onThemeSelected = { theme ->
                selectedTheme = theme
                
                // Convertir nombre legible a constante
                val themeValue = when(theme) {
                    context.getString(R.string.settings_theme_light) -> AppPreferences.THEME_LIGHT
                    context.getString(R.string.settings_theme_dark) -> AppPreferences.THEME_DARK
                    else -> AppPreferences.THEME_SYSTEM
                }
                
                // Aplicar tema inmediatamente
                onThemeChanged(themeValue)
                showThemeDialog = false
                
                scope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.message_theme_changed, theme))
                }
            },
            onDismiss = { showThemeDialog = false }
        )
    }
    
    // Diálogo de Idioma
    if (showLanguageDialog) {
        LanguageDialog(
            selectedLanguage = selectedLanguage,
            onLanguageSelected = { language ->
                selectedLanguage = language
                showLanguageDialog = false // Cierra el dialogo

                // Convertir nombre legible a código de idioma
                val languageCode = when(language) {
                    context.getString(R.string.settings_language_english) -> AppPreferences.LANGUAGE_ENGLISH
                    context.getString(R.string.settings_language_spanish) -> AppPreferences.LANGUAGE_SPANISH
                    context.getString(R.string.settings_language_korean) -> AppPreferences.LANGUAGE_KOREAN
                    else -> AppPreferences.LANGUAGE_SYSTEM
                }

                // Aplicar idioma inmediatamente
                onLanguageChanged(languageCode)

                scope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.message_language_changed, language))
                }
            },
            onDismiss = { showLanguageDialog = false }
        )
    }
    
    // Diálogo de Ordenamiento
    if (showSortDialog) {
        SortDialog(
            currentSort = sortBy,
            onSortSelected = { sort ->
                fileViewModel.setSortBy(sort)
                showSortDialog = false
            },
            onDismiss = { showSortDialog = false }
        )
    }
    
    // Diálogo Acerca de
    if (showAboutDialog) {
        AboutDialog(
            onDismiss = { showAboutDialog = false }
        )
    }
}

/**
 * Card contenedor de sección con título.
 */
@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(4.dp)
            ) {
                content()
            }
        }
    }
}

/**
 * Item de ajuste con Switch.
 */
@Composable
private fun SettingItemWithSwitch(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                tonalElevation = 3.dp
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(12.dp)
                        .size(24.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

/**
 * Item de ajuste clickeable.
 */
@Composable
private fun SettingItemClickable(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                tonalElevation = 3.dp
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(12.dp)
                        .size(24.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Diálogo de selección de tema.
 */
@Composable
private fun ThemeDialog(
    selectedTheme: String,
    onThemeSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val themes = listOf(
        context.getString(R.string.settings_theme_light),
        context.getString(R.string.settings_theme_dark),
        context.getString(R.string.settings_theme_system)
    )
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_select_theme)) },
        text = {
            Column {
                themes.forEach { theme ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onThemeSelected(theme) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = theme == selectedTheme,
                            onClick = { onThemeSelected(theme) }
                        )
                        Text(
                            text = theme,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

/**
 * Diálogo de selección de idioma.
 */
@Composable
private fun LanguageDialog(
    selectedLanguage: String,
    onLanguageSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val languages = listOf(
        context.getString(R.string.settings_language_system),
        context.getString(R.string.settings_language_english),
        context.getString(R.string.settings_language_spanish),
        context.getString(R.string.settings_language_korean)
    )
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_select_language)) },
        text = {
            Column {
                languages.forEach { language ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLanguageSelected(language) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = language == selectedLanguage,
                            onClick = { onLanguageSelected(language) }
                        )
                        Text(
                            text = language,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

/**
 * Diálogo de selección de ordenamiento.
 */
@Composable
private fun SortDialog(
    currentSort: SortBy,
    onSortSelected: (SortBy) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sorts = listOf(
        SortBy.NAME to context.getString(R.string.sort_name),
        SortBy.SIZE to context.getString(R.string.sort_size),
        SortBy.DATE to context.getString(R.string.sort_date),
        SortBy.TYPE to context.getString(R.string.sort_type)
    )
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sort_by)) },
        text = {
            Column {
                sorts.forEach { (sort, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSortSelected(sort) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = sort == currentSort,
                            onClick = { onSortSelected(sort) }
                        )
                        Text(
                            text = label,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

/**
 * Diálogo Acerca de.
 */
@Composable
private fun AboutDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null
            )
        },
        title = { Text(stringResource(R.string.app_name)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.about_version),
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.about_description),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.about_tech),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(R.string.action_accept))
            }
        }
    )
}
