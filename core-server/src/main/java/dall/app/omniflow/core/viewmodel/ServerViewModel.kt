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
 */
class ServerViewModel(application: Application) : AndroidViewModel(application) {

    private val _serverState = MutableStateFlow<ServerState>(ServerState.Stopped)
    val serverState: StateFlow<ServerState> = _serverState.asStateFlow()

    private val _logs = MutableStateFlow<List<ServerLog>>(emptyList())
    val logs: StateFlow<List<ServerLog>> = _logs.asStateFlow()

    private val _isWifiConnected = MutableStateFlow(false)
    val isWifiConnected: StateFlow<Boolean> = _isWifiConnected.asStateFlow()

    var deviceType: DeviceType = DeviceType.MOBILE
    var notificationActivityClass: Class<*>? = null
    var serverPort: Int = 8080

    private var serverService: LocalServerService? = null
    private var isBound = false

    private var stateCollectionJob: Job? = null
    private var logsCollectionJob: Job? = null

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? LocalServerService.LocalBinder
            serverService = binder?.getService()
            isBound = true

            stateCollectionJob?.cancel()
            logsCollectionJob?.cancel()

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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }

        if (!isBound) {
            context.bindService(
                Intent(context, LocalServerService::class.java),
                serviceConnection,
                Context.BIND_AUTO_CREATE
            )
        }
    }

    fun stopServer() {
        val context = getApplication<Application>()

        _serverState.value = ServerState.Stopping

        context.startService(LocalServerService.stopIntent(context))

        if (isBound) {
            try {
                context.unbindService(serviceConnection)
            } catch (_: Exception) {
            }
            isBound = false
        }

        serverService = null
        _serverState.value = ServerState.Stopped
    }

    fun toggleServer() {
        when (_serverState.value) {
            is ServerState.Running -> stopServer()
            is ServerState.Stopped, is ServerState.Error -> startServer()
            else -> {}
        }
    }

    fun checkNetworkStatus() {
        val context = getApplication<Application>()
        _isWifiConnected.value = NetworkUtils.isWifiConnected(context) ||
                NetworkUtils.isNetworkAvailable(context)
    }

    fun getCurrentIpAddress(): String? {
        return NetworkUtils.getLocalIpAddress(getApplication())
    }

    fun clearLogs() {
       // serverService?.clearLogs() //ERROR
        _logs.value = emptyList()
    }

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
            } catch (_: Exception) {
            }
            isBound = false
        }
    }
}

