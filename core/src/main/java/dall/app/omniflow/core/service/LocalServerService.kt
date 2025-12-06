package dall.app.omniflow.core.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import dall.app.omniflow.core.model.DeviceType
import dall.app.omniflow.core.model.ServerLog
import dall.app.omniflow.core.model.ServerState
import dall.app.omniflow.core.server.EmbeddedServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Servicio en primer plano que mantiene el servidor HTTP activo.
 * Este servicio puede ser iniciado desde cualquier plataforma (Mobile, TV, Wear, Auto).
 */
class LocalServerService : Service() {

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "omniflow_server_channel"

        // Acciones para controlar el servicio
        const val ACTION_START = "dall.app.omniflow.ACTION_START"
        const val ACTION_STOP = "dall.app.omniflow.ACTION_STOP"

        // Extras
        const val EXTRA_PORT = "extra_port"
        const val EXTRA_DEVICE_TYPE = "extra_device_type"
        const val EXTRA_NOTIFICATION_INTENT_CLASS = "extra_notification_intent_class"

        /**
         * Crea el Intent para iniciar el servicio.
         */
        fun startIntent(
            context: Context,
            port: Int = EmbeddedServer.DEFAULT_PORT,
            deviceType: DeviceType = DeviceType.MOBILE,
            notificationIntentClass: Class<*>? = null
        ): Intent {
            return Intent(context, LocalServerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_PORT, port)
                putExtra(EXTRA_DEVICE_TYPE, deviceType.name)
                notificationIntentClass?.let {
                    putExtra(EXTRA_NOTIFICATION_INTENT_CLASS, it.name)
                }
            }
        }

        /**
         * Crea el Intent para detener el servicio.
         */
        fun stopIntent(context: Context): Intent {
            return Intent(context, LocalServerService::class.java).apply {
                action = ACTION_STOP
            }
        }
    }

    // Binder para comunicación local
    inner class LocalBinder : Binder() {
        fun getService(): LocalServerService = this@LocalServerService
    }

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private var embeddedServer: EmbeddedServer? = null
    private var notificationIntentClassName: String? = null

    // Estados propios del servicio (siempre disponibles para el ViewModel)
    private val _serverState = MutableStateFlow<ServerState>(ServerState.Stopped)
    val serverState: StateFlow<ServerState> = _serverState.asStateFlow()

    private val _logs = MutableStateFlow<List<ServerLog>>(emptyList())
    val logs: StateFlow<List<ServerLog>> = _logs.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val port = intent.getIntExtra(EXTRA_PORT, EmbeddedServer.DEFAULT_PORT)
                val deviceTypeName = intent.getStringExtra(EXTRA_DEVICE_TYPE)
                val deviceType = deviceTypeName?.let {
                    runCatching { DeviceType.valueOf(it) }.getOrNull()
                } ?: DeviceType.MOBILE

                notificationIntentClassName = intent.getStringExtra(EXTRA_NOTIFICATION_INTENT_CLASS)

                startServer(port, deviceType)
            }

            ACTION_STOP -> {
                stopServer()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.launch {
            embeddedServer?.stop()
        }
        serviceScope.cancel()
    }

    /**
     * Inicia el servidor HTTP.
     */
    private fun startServer(port: Int, deviceType: DeviceType) {
        if (embeddedServer?.isRunning() == true) return

        _serverState.value = ServerState.Starting
        embeddedServer = EmbeddedServer(applicationContext, deviceType)

        // Iniciar como foreground service
        startForeground(NOTIFICATION_ID, createNotification("Iniciando servidor..."))

        serviceScope.launch {
            embeddedServer?.start(port)
        }

        // Observar el estado del servidor embebido y propagarlo
        serviceScope.launch {
            embeddedServer?.serverState?.collect { state ->
                _serverState.value = state

                when (state) {
                    is ServerState.Running -> {
                        updateNotification("✓ Servidor activo: ${state.url}")
                    }

                    is ServerState.Error -> {
                        updateNotification("✗ Error: ${state.message}")
                    }

                    is ServerState.Stopped -> {
                        stopSelf()
                    }

                    else -> {}
                }
            }
        }

        // Observar logs
        serviceScope.launch {
            embeddedServer?.logs?.collect { logList ->
                _logs.value = logList
            }
        }
    }

    /**
     * Detiene el servidor HTTP.
     */
    private fun stopServer() {
        _serverState.value = ServerState.Stopping
        serviceScope.launch {
            embeddedServer?.stop()
            embeddedServer = null
            _serverState.value = ServerState.Stopped
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    /**
     * Crea el canal de notificaciones (requerido en Android 8+).
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Servidor OmniFlow",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notificación del servidor HTTP local"
                setShowBadge(false)
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * Crea la notificación del servicio.
     */
    private fun createNotification(contentText: String): Notification {
        val pendingIntent = createPendingIntent()

        val stopIntent = PendingIntent.getService(
            this,
            0,
            stopIntent(this),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("🗂️ OmniFlow Files")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .addAction(
                android.R.drawable.ic_media_pause,
                "Detener",
                stopIntent
            )
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    /**
     * Actualiza el contenido de la notificación.
     */
    private fun updateNotification(contentText: String) {
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(NOTIFICATION_ID, createNotification(contentText))
    }

    /**
     * Crea el PendingIntent para abrir la actividad principal.
     */
    private fun createPendingIntent(): PendingIntent? {
        return notificationIntentClassName?.let { className ->
            try {
                val activityClass = Class.forName(className)
                val intent = Intent(this, activityClass).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                PendingIntent.getActivity(
                    this,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            } catch (e: Exception) {
                null
            }
        }
    }

    /**
     * Limpia los logs del servidor.
     */
    fun clearLogs() {
        embeddedServer?.clearLogs()
        _logs.value = emptyList()
    }
}
