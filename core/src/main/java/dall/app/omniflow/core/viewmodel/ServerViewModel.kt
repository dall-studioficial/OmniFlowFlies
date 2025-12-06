package dall.app.omniflow.core.viewmodel

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Build
import android.os.IBinder
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dall.app.omniflow.core.model.DeviceType
import dall.app.omniflow.core.model.ServerLog
import dall.app.omniflow.core.model.ServerState
import dall.app.omniflow.core.service.LocalServerService
import dall.app.omniflow.core.utils.NetworkUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel compartido para gestionar el servidor HTTP local.
 * Implementa el patrón MVVM y puede ser usado desde cualquier plataforma.
 *
 * Responsabilidades:
 * - Iniciar/detener el servidor a través del ForegroundService
 * - Exponer el estado del servidor a la UI
 * - Gestionar los logs del servidor
 */
class ServerViewModel(application: Application) : AndroidViewModel(application) {

    // Estado del servidor local
    private val _serverState = MutableStateFlow<ServerState>(ServerState.Stopped)
    val serverState: StateFlow<ServerState> = _serverState.asStateFlow()

    // Logs del servidor
    private val _logs = MutableStateFlow<List<ServerLog>>(emptyList())
    val logs: StateFlow<List<ServerLog>> = _logs.asStateFlow()

    // Estado de conexión WiFi
    private val _isWifiConnected = MutableStateFlow(false)
    val isWifiConnected: StateFlow<Boolean> = _isWifiConnected.asStateFlow()

    // Tipo de dispositivo (debe ser configurado por cada plataforma)
    var deviceType: DeviceType = DeviceType.MOBILE

    // Clase de Activity para la notificación (configurar desde cada plataforma)
    var notificationActivityClass: Class<*>? = null

    // Puerto del servidor
    var serverPort: Int = 8080

    // Referencia al servicio vinculado
    private var serverService: LocalServerService? = null
    private var isBound = false

    // Jobs para las colecciones de estado
    private var stateCollectionJob: Job? = null
    private var logsCollectionJob: Job? = null

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? LocalServerService.LocalBinder
            serverService = binder?.getService()
            isBound = true

            // Cancelar jobs anteriores si existen
            stateCollectionJob?.cancel()
            logsCollectionJob?.cancel()

            // Observar estado del servicio
            stateCollectionJob = viewModelScope.launch {
                serverService?.serverState?.collect { state ->
                    _serverState.value = state
                }
            }

            logsCollectionJob = viewModelScope.launch {
                serverService?.logs?.collect { logList ->
                    _logs.value = logList
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            serverService = null
            isBound = false
            stateCollectionJob?.cancel()
            logsCollectionJob?.cancel()
        }
    }

    init {
        checkNetworkStatus()
    }

    /**
     * Inicia el servidor HTTP local.
     */
    fun startServer() {
        val context = getApplication<Application>()

        if (!NetworkUtils.isNetworkAvailable(context)) {
            _serverState.value = ServerState.Error("Sin conexión de red")
            return
        }

        _serverState.value = ServerState.Starting

        val serviceIntent = LocalServerService.startIntent(
            context = context,
            port = serverPort,
            deviceType = deviceType,
            notificationIntentClass = notificationActivityClass
        )

        // Iniciar servicio en foreground
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }

        // Vincular al servicio para recibir actualizaciones
        if (!isBound) {
            context.bindService(
                Intent(context, LocalServerService::class.java),
                serviceConnection,
                Context.BIND_AUTO_CREATE
            )
        }
    }

    /**
     * Detiene el servidor HTTP local.
     */
    fun stopServer() {
        val context = getApplication<Application>()

        _serverState.value = ServerState.Stopping

        // Detener servicio (el servicio se encargará de actualizar el estado)
        context.startService(LocalServerService.stopIntent(context))

        // Desvincular del servicio
        if (isBound) {
            try {
                context.unbindService(serviceConnection)
            } catch (e: Exception) {
                // Ignorar si ya está desvinculado
            }
            isBound = false
        }

        serverService = null
        _serverState.value = ServerState.Stopped
    }

    /**
     * Alterna el estado del servidor (on/off).
     */
    fun toggleServer() {
        when (_serverState.value) {
            is ServerState.Running -> stopServer()
            is ServerState.Stopped, is ServerState.Error -> startServer()
            else -> { /* Ignorar si está iniciando/deteniendo */
            }
        }
    }

    /**
     * Verifica el estado de la conexión de red.
     */
    fun checkNetworkStatus() {
        val context = getApplication<Application>()
        _isWifiConnected.value = NetworkUtils.isWifiConnected(context) ||
                NetworkUtils.isNetworkAvailable(context)
    }

    /**
     * Obtiene la dirección IP actual.
     */
    fun getCurrentIpAddress(): String? {
        return NetworkUtils.getLocalIpAddress(getApplication())
    }

    /**
     * Limpia los logs del servidor.
     */
    fun clearLogs() {
        serverService?.clearLogs()
        _logs.value = emptyList()
    }

    /**
     * Obtiene la URL completa del servidor si está ejecutándose.
     */
    fun getServerUrl(): String? {
        return (serverState.value as? ServerState.Running)?.url
    }

    override fun onCleared() {
        super.onCleared()
        stateCollectionJob?.cancel()
        logsCollectionJob?.cancel()

        val context = getApplication<Application>()
        if (isBound) {
            try {
                context.unbindService(serviceConnection)
            } catch (e: Exception) {
                // Ignorar
            }
            isBound = false
        }
    }
}
