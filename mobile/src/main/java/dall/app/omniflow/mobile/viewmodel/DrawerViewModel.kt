package dall.app.omniflow.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dall.app.omniflow.core.utils.StorageUtils
import dall.app.omniflow.mobile.ui.model.DrawerItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel para gestionar el estado del Navigation Drawer.
 * 
 * PATRÓN MVVM:
 * - Mantiene el estado del ítem seleccionado
 * - Provee métodos para actualizar la selección
 * - Calcula tamaños de almacenamiento en tiempo real
 * - La UI observa el estado mediante StateFlow
 */
class DrawerViewModel : ViewModel() {

    // Estado del ítem seleccionado en el drawer
    private val _selectedItemId = MutableStateFlow("home")
    val selectedItemId: StateFlow<String> = _selectedItemId.asStateFlow()

    // Tamaños de almacenamiento (en formato legible)
    private val _storageInfo = MutableStateFlow<StorageInfo>(StorageInfo())
    val storageInfo: StateFlow<StorageInfo> = _storageInfo.asStateFlow()

    init {
        // Calcular tamaños de almacenamiento al iniciar
        calculateStorageSizes()
    }

    /**
     * Actualiza el ítem seleccionado en el drawer.
     */
    fun selectItem(itemId: String) {
        _selectedItemId.value = itemId
    }

    /**
     * Maneja la acción cuando se selecciona un ítem del drawer.
     * Aquí se puede implementar la lógica de navegación.
     */
    fun handleItemSelection(item: DrawerItem): DrawerAction {
        selectItem(item.id)
        
        // Retorna la acción que debe ejecutarse según el ítem
        return when (item.id) {
            "home" -> DrawerAction.NavigateToHome
            "internal_storage" -> DrawerAction.NavigateToInternalStorage
            "system_storage" -> DrawerAction.NavigateToSystemStorage
            "recent" -> DrawerAction.ShowRecentFiles
            "favorites" -> DrawerAction.ShowFavorites
            "images" -> DrawerAction.FilterByImages
            "video" -> DrawerAction.FilterByVideo
            "audio" -> DrawerAction.FilterByAudio
            "documents" -> DrawerAction.FilterByDocuments
            "archives" -> DrawerAction.FilterByArchives
            "apk" -> DrawerAction.FilterByApk
            "trash" -> DrawerAction.ShowTrash
            "downloads" -> DrawerAction.NavigateToDownloads
            else -> DrawerAction.ShowMessage("Ítem seleccionado: ${item.title}")
        }
    }

    /**
     * Calcula los tamaños de almacenamiento en segundo plano.
     */
    private fun calculateStorageSizes() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val total = StorageUtils.getTotalInternalStorage()
                val used = StorageUtils.getUsedInternalStorage()
                
                _storageInfo.value = StorageInfo(
                    internalTotal = StorageUtils.formatSize(total),
                    internalUsed = StorageUtils.formatSize(used)
                )
            }
        }
    }

    /**
     * Refresca los tamaños de almacenamiento.
     */
    fun refreshStorageInfo() {
        calculateStorageSizes()
    }
}

/**
 * Información de almacenamiento del dispositivo.
 */
data class StorageInfo(
    val internalTotal: String = "...",
    val internalUsed: String = "...",
    val systemSize: String = "...",
    val imagesSize: String = "...",
    val videoSize: String = "...",
    val audioSize: String = "...",
    val documentsSize: String = "...",
    val archivesSize: String = "...",
    val apkSize: String = "...",
    val trashSize: String = "...",
    val downloadsSize: String = "..."
)

/**
 * Acciones posibles al seleccionar un ítem del drawer.
 * Facilita la separación de lógica entre ViewModel y UI.
 */
sealed class DrawerAction {
    data object NavigateToHome : DrawerAction()
    data object NavigateToInternalStorage : DrawerAction()
    data object NavigateToSystemStorage : DrawerAction()
    data object ShowRecentFiles : DrawerAction()
    data object ShowFavorites : DrawerAction()
    data object FilterByImages : DrawerAction()
    data object FilterByVideo : DrawerAction()
    data object FilterByAudio : DrawerAction()
    data object FilterByDocuments : DrawerAction()
    data object FilterByArchives : DrawerAction()
    data object FilterByApk : DrawerAction()
    data object ShowTrash : DrawerAction()
    data object NavigateToDownloads : DrawerAction()
    data class ShowMessage(val message: String) : DrawerAction()
}
