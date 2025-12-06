package dall.app.omniflow.core.server

import android.content.Context
import dall.app.omniflow.core.filesystem.FileSystemManager
import dall.app.omniflow.core.model.DeviceType
import dall.app.omniflow.core.model.LogLevel
import dall.app.omniflow.core.model.ServerLog
import dall.app.omniflow.core.model.ServerState
import dall.app.omniflow.core.utils.NetworkUtils
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.html.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.html.*
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Servidor HTTP embebido usando Ktor/Netty.
 * Proporciona una interfaz web para gestionar archivos del dispositivo.
 */
class EmbeddedServer(
    private val context: Context,
    private val deviceType: DeviceType = DeviceType.MOBILE
) {
    companion object {
        const val DEFAULT_PORT = 8080
    }

    private var server: ApplicationEngine? = null
    private val fileSystemManager = FileSystemManager.getInstance(context)

    // Estado del servidor como StateFlow (patrón MVVM)
    private val _serverState = MutableStateFlow<ServerState>(ServerState.Stopped)
    val serverState: StateFlow<ServerState> = _serverState.asStateFlow()

    // Logs del servidor
    private val _logs = MutableStateFlow<List<ServerLog>>(emptyList())
    val logs: StateFlow<List<ServerLog>> = _logs.asStateFlow()

    /**
     * Inicia el servidor HTTP en el puerto especificado.
     */
    suspend fun start(port: Int = DEFAULT_PORT) {
        if (server != null) {
            addLog(LogLevel.WARNING, "El servidor ya está en ejecución")
            return
        }

        _serverState.value = ServerState.Starting
        addLog(LogLevel.INFO, "Iniciando servidor en puerto $port...")

        try {
            val ipAddress = NetworkUtils.getLocalIpAddress(context)
                ?: throw Exception("No se pudo obtener la dirección IP local")

            server = embeddedServer(Netty, port = port) {
                configureServer()
            }.start(wait = false)

            _serverState.value = ServerState.Running(ipAddress, port)
            addLog(LogLevel.INFO, "✓ Servidor iniciado en http://$ipAddress:$port")

        } catch (e: Exception) {
            _serverState.value = ServerState.Error(e.message ?: "Error desconocido")
            addLog(LogLevel.ERROR, "Error al iniciar servidor: ${e.message}")
        }
    }

    /**
     * Detiene el servidor HTTP.
     */
    suspend fun stop() {
        _serverState.value = ServerState.Stopping
        addLog(LogLevel.INFO, "Deteniendo servidor...")

        try {
            server?.stop(1000, 2000)
            server = null
            _serverState.value = ServerState.Stopped
            addLog(LogLevel.INFO, "✓ Servidor detenido correctamente")
        } catch (e: Exception) {
            _serverState.value = ServerState.Error(e.message ?: "Error al detener")
            addLog(LogLevel.ERROR, "Error al detener servidor: ${e.message}")
        }
    }

    /**
     * Verifica si el servidor está ejecutándose.
     */
    fun isRunning(): Boolean = server != null && _serverState.value is ServerState.Running

    /**
     * Configura el servidor Ktor con plugins y rutas.
     */
    private fun Application.configureServer() {
        // Plugins
        install(ContentNegotiation) {
            json(Json {
                prettyPrint = true
                isLenient = true
                ignoreUnknownKeys = true
            })
        }

        install(CORS) {
            anyHost()
            allowHeader(HttpHeaders.ContentType)
            allowMethod(HttpMethod.Get)
            allowMethod(HttpMethod.Post)
        }

        install(StatusPages) {
            exception<Throwable> { call, cause ->
                addLog(LogLevel.ERROR, "Error en request: ${cause.message}")
                call.respondText(
                    text = "Error: ${cause.message}",
                    status = HttpStatusCode.InternalServerError
                )
            }
        }

        // Rutas
        routing {
            configureRoutes()
        }
    }

    /**
     * Define las rutas del servidor.
     */
    private fun Routing.configureRoutes() {
        // Página principal
        get("/") {
            addLog(LogLevel.INFO, "GET / desde ${call.request.local.remoteHost}")
            call.respondHtml(HttpStatusCode.OK) {
                renderHomePage()
            }
        }

        // API: Listar directorio
        get("/api/files") {
            val path = call.request.queryParameters["path"] ?: ""
            addLog(LogLevel.INFO, "GET /api/files?path=$path")
            val response = fileSystemManager.listDirectory(path)
            call.respond(response)
        }

        get("/api/files/{path...}") {
            val pathParts = call.parameters.getAll("path") ?: emptyList()
            val path = pathParts.joinToString(File.separator)
            addLog(LogLevel.INFO, "GET /api/files/$path")
            val response = fileSystemManager.listDirectory(path)
            call.respond(response)
        }

        // API: Descargar archivo
        get("/download/{path...}") {
            val pathParts = call.parameters.getAll("path") ?: emptyList()
            val path = pathParts.joinToString(File.separator)
            addLog(LogLevel.INFO, "GET /download/$path")

            val file = fileSystemManager.getFile(path)
            if (file != null) {
                call.response.header(
                    HttpHeaders.ContentDisposition,
                    ContentDisposition.Attachment.withParameter(
                        ContentDisposition.Parameters.FileName, file.name
                    ).toString()
                )
                call.respondFile(file)
            } else {
                call.respond(HttpStatusCode.NotFound, "Archivo no encontrado")
            }
        }

        // API: Estado del servidor
        get("/api/status") {
            call.respond(
                mapOf(
                    "status" to "running",
                    "device" to deviceType.displayName,
                    "version" to "1.0.0"
                )
            )
        }

        // Navegador de archivos HTML
        get("/browse") {
            val path = call.request.queryParameters["path"] ?: ""
            addLog(LogLevel.INFO, "GET /browse?path=$path")
            call.respondHtml(HttpStatusCode.OK) {
                renderFileBrowser(path)
            }
        }
    }

    /**
     * Renderiza la página de inicio HTML.
     */
    private fun HTML.renderHomePage() {
        head {
            title { +"OmniFlow Files - ${deviceType.displayName}" }
            style {
                unsafe {
                    raw(
                        """
                        * { box-sizing: border-box; margin: 0; padding: 0; }
                        body { 
                            font-family: 'Segoe UI', system-ui, sans-serif;
                            background: linear-gradient(135deg, #1a1a2e 0%, #16213e 100%);
                            min-height: 100vh;
                            display: flex;
                            justify-content: center;
                            align-items: center;
                            color: #fff;
                        }
                        .container {
                            text-align: center;
                            padding: 40px;
                            background: rgba(255,255,255,0.1);
                            border-radius: 20px;
                            backdrop-filter: blur(10px);
                            border: 1px solid rgba(255,255,255,0.2);
                        }
                        h1 { 
                            font-size: 2.5rem;
                            margin-bottom: 10px;
                            background: linear-gradient(45deg, #00d9ff, #00ff88);
                            -webkit-background-clip: text;
                            -webkit-text-fill-color: transparent;
                        }
                        .device-badge {
                            display: inline-block;
                            padding: 8px 20px;
                            background: #00d9ff;
                            color: #1a1a2e;
                            border-radius: 20px;
                            font-weight: bold;
                            margin: 20px 0;
                        }
                        .btn {
                            display: inline-block;
                            padding: 15px 40px;
                            background: linear-gradient(45deg, #00d9ff, #00ff88);
                            color: #1a1a2e;
                            text-decoration: none;
                            border-radius: 30px;
                            font-weight: bold;
                            font-size: 1.1rem;
                            margin-top: 20px;
                            transition: transform 0.2s, box-shadow 0.2s;
                        }
                        .btn:hover {
                            transform: translateY(-3px);
                            box-shadow: 0 10px 30px rgba(0, 217, 255, 0.3);
                        }
                        .subtitle { opacity: 0.8; margin-top: 10px; }
                    """.trimIndent()
                    )
                }
            }
        }
        body {
            div("container") {
                h1 { +"🗂️ OmniFlow Files" }
                p("subtitle") { +"Gestor de Archivos Multi-Dispositivo" }
                div("device-badge") { +"Conectado desde: ${deviceType.displayName}" }
                br {}
                a(href = "/browse", classes = "btn") { +"📁 Explorar Archivos" }
            }
        }
    }

    /**
     * Renderiza el navegador de archivos HTML.
     */
    private fun HTML.renderFileBrowser(currentPath: String) {
        val directory = fileSystemManager.listDirectory(currentPath)

        head {
            title { +"Archivos - $currentPath" }
            style {
                unsafe {
                    raw(
                        """
                        * { box-sizing: border-box; margin: 0; padding: 0; }
                        body { 
                            font-family: 'Segoe UI', system-ui, sans-serif;
                            background: #1a1a2e;
                            color: #fff;
                            padding: 20px;
                        }
                        .header {
                            background: rgba(255,255,255,0.1);
                            padding: 20px;
                            border-radius: 10px;
                            margin-bottom: 20px;
                        }
                        .path {
                            font-family: monospace;
                            background: rgba(0,0,0,0.3);
                            padding: 10px 15px;
                            border-radius: 5px;
                            margin-top: 10px;
                            word-break: break-all;
                        }
                        .file-list {
                            list-style: none;
                        }
                        .file-item {
                            display: flex;
                            align-items: center;
                            padding: 15px 20px;
                            background: rgba(255,255,255,0.05);
                            margin-bottom: 5px;
                            border-radius: 8px;
                            transition: background 0.2s;
                        }
                        .file-item:hover {
                            background: rgba(255,255,255,0.1);
                        }
                        .file-item a {
                            color: #00d9ff;
                            text-decoration: none;
                            flex: 1;
                        }
                        .file-icon { margin-right: 15px; font-size: 1.5rem; }
                        .file-size { opacity: 0.6; font-size: 0.9rem; }
                        .back-btn {
                            display: inline-block;
                            padding: 10px 20px;
                            background: #00d9ff;
                            color: #1a1a2e;
                            text-decoration: none;
                            border-radius: 5px;
                            margin-bottom: 20px;
                        }
                        .download-btn {
                            padding: 5px 15px;
                            background: #00ff88;
                            color: #1a1a2e;
                            text-decoration: none;
                            border-radius: 5px;
                            font-size: 0.8rem;
                        }
                    """.trimIndent()
                    )
                }
            }
        }
        body {
            div("header") {
                h1 { +"📁 Explorador de Archivos" }
                div("path") { +"/${currentPath.ifEmpty { "raíz" }}" }
            }

            if (directory.parentPath != null) {
                a(href = "/browse?path=${directory.parentPath}", classes = "back-btn") {
                    +"⬅️ Volver"
                }
            } else if (currentPath.isNotEmpty()) {
                a(href = "/browse", classes = "back-btn") { +"⬅️ Volver al inicio" }
            }

            ul("file-list") {
                for (item in directory.items) {
                    li("file-item") {
                        span("file-icon") {
                            +if (item.isDirectory) "📁" else "📄"
                        }
                        if (item.isDirectory) {
                            a(href = "/browse?path=${item.path}") { +item.name }
                        } else {
                            a(href = "/download/${item.path}") { +item.name }
                        }
                        if (!item.isDirectory) {
                            span("file-size") { +item.formattedSize }
                            a(href = "/download/${item.path}", classes = "download-btn") {
                                +"⬇️ Descargar"
                            }
                        }
                    }
                }
            }

            if (directory.items.isEmpty()) {
                p {
                    style = "text-align: center; opacity: 0.6; padding: 40px;"
                    +"📭 Esta carpeta está vacía"
                }
            }
        }
    }

    /**
     * Añade un log al historial.
     */
    private fun addLog(level: LogLevel, message: String) {
        val log = ServerLog(level = level, message = message)
        _logs.value = _logs.value.takeLast(99) + log
    }

    /**
     * Limpia los logs.
     */
    fun clearLogs() {
        _logs.value = emptyList()
    }
}
