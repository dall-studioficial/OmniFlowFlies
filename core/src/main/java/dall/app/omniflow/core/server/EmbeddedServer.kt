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

        // Vista previa de archivo (para imágenes)
        get("/preview/{path...}") {
            val pathParts = call.parameters.getAll("path") ?: emptyList()
            val path = pathParts.joinToString(File.separator)
            addLog(LogLevel.INFO, "GET /preview/$path")

            val file = fileSystemManager.getFile(path)
            if (file != null) {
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
            val view = call.request.queryParameters["view"] ?: "grid"
            addLog(LogLevel.INFO, "GET /browse?path=$path&view=$view")
            call.respondHtml(HttpStatusCode.OK) {
                renderFileBrowser(path, view)
            }
        }
    }

    /**
     * Renderiza la página de inicio HTML.
     */
    private fun HTML.renderHomePage() {
        head {
            title { +"OmniFlow Files - ${deviceType.displayName}" }
            meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
            link { rel = "preconnect"; href = "https://fonts.googleapis.com" }
            link {
                rel = "stylesheet"; href =
                "https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap"
            }
            style {
                unsafe {
                    raw(getHomePageStyles())
                }
            }
        }
        body {
            div("container") {
                div("logo-section") {
                    div("logo") { +"🗂️" }
                    h1 { +"OmniFlow Files" }
                    p("tagline") { +"Gestor de Archivos Multi-Dispositivo" }
                }

                div("device-card") {
                    div("device-icon") { +getDeviceEmoji() }
                    div("device-info") {
                        span("device-label") { +"Conectado desde" }
                        span("device-name") { +deviceType.displayName }
                    }
                }

                div("features") {
                    div("feature") {
                        span("feature-icon") { +"📁" }
                        span("feature-text") { +"Explora archivos" }
                    }
                    div("feature") {
                        span("feature-icon") { +"⬇️" }
                        span("feature-text") { +"Descarga fácil" }
                    }
                    div("feature") {
                        span("feature-icon") { +"🔒" }
                        span("feature-text") { +"Red local segura" }
                    }
                }

                a(href = "/browse", classes = "btn-primary") {
                    span { +"📁" }
                    span { +"Explorar Archivos" }
                }

                div("footer") {
                    +"OmniFlow Files v1.0.0 • Servidor HTTP Local"
                }
            }
        }
    }

    /**
     * Renderiza el navegador de archivos HTML con diseño Grid moderno.
     */
    private fun HTML.renderFileBrowser(currentPath: String, viewMode: String) {
        val directory = fileSystemManager.listDirectory(currentPath)
        val isGridView = viewMode == "grid"

        head {
            title {
                +"${
                    if (currentPath.isEmpty()) "Inicio" else currentPath.split("/").last()
                } - OmniFlow Files"
            }
            meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
            link { rel = "preconnect"; href = "https://fonts.googleapis.com" }
            link {
                rel = "stylesheet"; href =
                "https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap"
            }
            style {
                unsafe {
                    raw(getFileBrowserStyles())
                }
            }
        }
        body {
            // Navbar superior
            nav("navbar") {
                div("navbar-left") {
                    a(href = "/", classes = "navbar-brand") {
                        span("brand-icon") { +"🗂️" }
                        span("brand-text") { +"OmniFlow" }
                    }
                }
                div("navbar-center") {
                    div("search-box") {
                        span("search-icon") { +"🔍" }
                        input(type = InputType.text, classes = "search-input") {
                            id = "searchInput"
                            placeholder = "Buscar archivos..."
                            attributes["onkeyup"] = "filterFiles()"
                        }
                    }
                }
                div("navbar-right") {
                    // Toggle vista
                    a(
                        href = "/browse?path=$currentPath&view=${if (isGridView) "list" else "grid"}",
                        classes = "view-toggle"
                    ) {
                        span { +if (isGridView) "☰" else "▦" }
                    }
                }
            }

            // Breadcrumbs
            div("breadcrumb-container") {
                div("breadcrumb") {
                    a(href = "/browse", classes = "breadcrumb-item") {
                        span { +"🏠" }
                        span { +"Inicio" }
                    }

                    if (currentPath.isNotEmpty()) {
                        val pathParts = currentPath.split("/").filter { it.isNotEmpty() }
                        var accumulatedPath = ""

                        for (part in pathParts) {
                            accumulatedPath =
                                if (accumulatedPath.isEmpty()) part else "$accumulatedPath/$part"
                            span("breadcrumb-separator") { +"›" }
                            a(
                                href = "/browse?path=$accumulatedPath&view=$viewMode",
                                classes = "breadcrumb-item"
                            ) {
                                +part
                            }
                        }
                    }
                }

                div("path-info") {
                    span("item-count") { +"${directory.items.size} elementos" }
                }
            }

            // Contenedor principal
            div("main-container") {
                // Estadísticas rápidas
                div("stats-bar") {
                    val folders = directory.items.count { it.isDirectory }
                    val files = directory.items.count { !it.isDirectory }

                    div("stat") {
                        span("stat-icon") { +"📁" }
                        span("stat-value") { +"$folders" }
                        span("stat-label") { +"Carpetas" }
                    }
                    div("stat") {
                        span("stat-icon") { +"📄" }
                        span("stat-value") { +"$files" }
                        span("stat-label") { +"Archivos" }
                    }
                }

                // Grid/Lista de archivos
                if (directory.items.isEmpty()) {
                    div("empty-state") {
                        div("empty-icon") { +"📭" }
                        h3 { +"Esta carpeta está vacía" }
                        p { +"No hay archivos ni carpetas aquí" }
                        if (currentPath.isNotEmpty()) {
                            a(
                                href = "/browse?path=${directory.parentPath ?: ""}&view=$viewMode",
                                classes = "btn-secondary"
                            ) {
                                +"← Volver atrás"
                            }
                        }
                    }
                } else {
                    div(if (isGridView) "file-grid" else "file-list") {
                        id = "fileContainer"

                        // Primero las carpetas
                        for (item in directory.items.filter { it.isDirectory }
                            .sortedBy { it.name.lowercase() }) {
                            if (isGridView) {
                                renderGridItem(item, viewMode)
                            } else {
                                renderListItem(item, viewMode)
                            }
                        }

                        // Luego los archivos
                        for (item in directory.items.filter { !it.isDirectory }
                            .sortedBy { it.name.lowercase() }) {
                            if (isGridView) {
                                renderGridItem(item, viewMode)
                            } else {
                                renderListItem(item, viewMode)
                            }
                        }
                    }
                }
            }

            // Footer
            footer("app-footer") {
                div("footer-content") {
                    span { +"OmniFlow Files • ${deviceType.displayName}" }
                }
            }

            // Script para búsqueda
            script {
                unsafe {
                    raw(
                        """
                        function filterFiles() {
                            const input = document.getElementById('searchInput').value.toLowerCase();
                            const items = document.querySelectorAll('.file-card, .file-row');
                            items.forEach(item => {
                                const name = item.getAttribute('data-name').toLowerCase();
                                item.style.display = name.includes(input) ? '' : 'none';
                            });
                        }
                    """.trimIndent()
                    )
                }
            }
        }
    }

    /**
     * Renderiza un item en vista Grid.
     */
    private fun DIV.renderGridItem(item: dall.app.omniflow.core.model.FileItem, viewMode: String) {
        val isImage = item.mimeType?.startsWith("image/") == true
        val isVideo = item.mimeType?.startsWith("video/") == true
        val isAudio = item.mimeType?.startsWith("audio/") == true
        val isPdf = item.extension?.lowercase() == "pdf"
        val isZip = item.extension?.lowercase() in listOf("zip", "rar", "7z", "tar", "gz")
        val isApk = item.extension?.lowercase() == "apk"
        val isDoc = item.extension?.lowercase() in listOf("doc", "docx", "txt", "rtf")
        val isExcel = item.extension?.lowercase() in listOf("xls", "xlsx", "csv")
        val isCode = item.extension?.lowercase() in listOf(
            "kt",
            "java",
            "py",
            "js",
            "html",
            "css",
            "json",
            "xml"
        )

        a(classes = "file-card") {
            href =
                if (item.isDirectory) "/browse?path=${item.path}&view=$viewMode" else "/download/${item.path}"
            attributes["data-name"] = item.name

            div("card-preview") {
                if (item.isDirectory) {
                    div("folder-icon") { +"📁" }
                } else if (isImage) {
                    img(classes = "image-preview") {
                        src = "/preview/${item.path}"
                        alt = item.name
                        attributes["loading"] = "lazy"
                        attributes["onerror"] =
                            "this.style.display='none';this.nextElementSibling.style.display='flex';"
                    }
                    div("fallback-icon") {
                        style = "display:none;"
                        +getFileIcon(item)
                    }
                } else {
                    div("file-icon ${getFileColorClass(item)}") {
                        +getFileIcon(item)
                    }
                    if (!item.isDirectory && item.extension != null) {
                        span("extension-badge") { +item.extension!!.uppercase() }
                    }
                }
            }

            div("card-info") {
                span("card-name") { +item.name }
                if (!item.isDirectory) {
                    span("card-size") { +item.formattedSize }
                } else {
                    span("card-type") { +"Carpeta" }
                }
            }

            if (!item.isDirectory) {
                div("card-actions") {
                    span("action-btn download") {
                        title = "Descargar"
                        +"⬇️"
                    }
                }
            }
        }
    }

    /**
     * Renderiza un item en vista Lista.
     */
    private fun DIV.renderListItem(item: dall.app.omniflow.core.model.FileItem, viewMode: String) {
        div("file-row") {
            attributes["data-name"] = item.name

            div("row-icon ${getFileColorClass(item)}") {
                +getFileIcon(item)
            }

            div("row-info") {
                a(classes = "row-name") {
                    href =
                        if (item.isDirectory) "/browse?path=${item.path}&view=$viewMode" else "/download/${item.path}"
                    +item.name
                }
                span("row-meta") {
                    if (item.isDirectory) {
                        +"Carpeta"
                    } else {
                        +"${item.formattedSize} • ${item.extension?.uppercase() ?: "Archivo"}"
                    }
                }
            }

            if (!item.isDirectory) {
                div("row-actions") {
                    a(href = "/download/${item.path}", classes = "btn-download") {
                        +"⬇️ Descargar"
                    }
                }
            }
        }
    }

    /**
     * Obtiene el icono emoji según el tipo de archivo.
     */
    private fun getFileIcon(item: dall.app.omniflow.core.model.FileItem): String {
        if (item.isDirectory) return "📁"

        return when {
            item.mimeType?.startsWith("image/") == true -> "🖼️"
            item.mimeType?.startsWith("video/") == true -> "🎬"
            item.mimeType?.startsWith("audio/") == true -> "🎵"
            item.extension?.lowercase() == "pdf" -> "📕"
            item.extension?.lowercase() in listOf("zip", "rar", "7z", "tar", "gz") -> "📦"
            item.extension?.lowercase() == "apk" -> "📱"
            item.extension?.lowercase() in listOf("doc", "docx") -> "📝"
            item.extension?.lowercase() in listOf("xls", "xlsx", "csv") -> "📊"
            item.extension?.lowercase() in listOf("ppt", "pptx") -> "📽️"
            item.extension?.lowercase() == "txt" -> "📄"
            item.extension?.lowercase() in listOf("kt", "java") -> "☕"
            item.extension?.lowercase() in listOf("py") -> "🐍"
            item.extension?.lowercase() in listOf("js", "ts") -> "🟨"
            item.extension?.lowercase() in listOf("html", "htm") -> "🌐"
            item.extension?.lowercase() == "css" -> "🎨"
            item.extension?.lowercase() == "json" -> "📋"
            item.extension?.lowercase() == "xml" -> "📰"
            item.extension?.lowercase() in listOf("sql", "db") -> "🗃️"
            else -> "📄"
        }
    }

    /**
     * Obtiene la clase de color según el tipo de archivo.
     */
    private fun getFileColorClass(item: dall.app.omniflow.core.model.FileItem): String {
        if (item.isDirectory) return "color-folder"

        return when {
            item.mimeType?.startsWith("image/") == true -> "color-image"
            item.mimeType?.startsWith("video/") == true -> "color-video"
            item.mimeType?.startsWith("audio/") == true -> "color-audio"
            item.extension?.lowercase() == "pdf" -> "color-pdf"
            item.extension?.lowercase() in listOf("zip", "rar", "7z") -> "color-archive"
            item.extension?.lowercase() == "apk" -> "color-apk"
            item.extension?.lowercase() in listOf("doc", "docx", "txt") -> "color-doc"
            item.extension?.lowercase() in listOf("xls", "xlsx", "csv") -> "color-excel"
            item.extension?.lowercase() in listOf("kt", "java", "py", "js") -> "color-code"
            else -> "color-default"
        }
    }

    /**
     * Obtiene el emoji del dispositivo.
     */
    private fun getDeviceEmoji(): String {
        return when (deviceType) {
            DeviceType.MOBILE -> "📱"
            DeviceType.TV -> "📺"
            DeviceType.WEAR -> "⌚"
            DeviceType.AUTO -> "🚗"
        }
    }

    /**
     * Estilos CSS para la página de inicio.
     */
    private fun getHomePageStyles(): String = """
        * { box-sizing: border-box; margin: 0; padding: 0; }
        body { 
            font-family: 'Inter', system-ui, sans-serif;
            background: linear-gradient(135deg, #0f0f1a 0%, #1a1a2e 50%, #16213e 100%);
            min-height: 100vh;
            display: flex;
            justify-content: center;
            align-items: center;
            color: #fff;
            padding: 20px;
        }
        .container {
            text-align: center;
            max-width: 500px;
            width: 100%;
        }
        .logo-section {
            margin-bottom: 40px;
        }
        .logo {
            font-size: 80px;
            margin-bottom: 16px;
            animation: float 3s ease-in-out infinite;
        }
        @keyframes float {
            0%, 100% { transform: translateY(0); }
            50% { transform: translateY(-10px); }
        }
        h1 { 
            font-size: 2.8rem;
            font-weight: 700;
            margin-bottom: 8px;
            background: linear-gradient(135deg, #00d9ff, #00ff88);
            -webkit-background-clip: text;
            -webkit-text-fill-color: transparent;
            background-clip: text;
        }
        .tagline {
            font-size: 1.1rem;
            opacity: 0.7;
        }
        .device-card {
            display: flex;
            align-items: center;
            justify-content: center;
            gap: 16px;
            padding: 20px 30px;
            background: rgba(255,255,255,0.08);
            border-radius: 16px;
            border: 1px solid rgba(255,255,255,0.1);
            margin: 30px 0;
        }
        .device-icon {
            font-size: 40px;
        }
        .device-info {
            display: flex;
            flex-direction: column;
            text-align: left;
        }
        .device-label {
            font-size: 0.8rem;
            opacity: 0.6;
            text-transform: uppercase;
            letter-spacing: 1px;
        }
        .device-name {
            font-size: 1.3rem;
            font-weight: 600;
            color: #00d9ff;
        }
        .features {
            display: flex;
            justify-content: center;
            gap: 24px;
            margin: 30px 0;
            flex-wrap: wrap;
        }
        .feature {
            display: flex;
            flex-direction: column;
            align-items: center;
            gap: 8px;
            padding: 16px;
            background: rgba(255,255,255,0.05);
            border-radius: 12px;
            min-width: 100px;
        }
        .feature-icon {
            font-size: 28px;
        }
        .feature-text {
            font-size: 0.85rem;
            opacity: 0.8;
        }
        .btn-primary {
            display: inline-flex;
            align-items: center;
            gap: 12px;
            padding: 18px 40px;
            background: linear-gradient(135deg, #00d9ff, #00ff88);
            color: #0f0f1a;
            text-decoration: none;
            border-radius: 50px;
            font-weight: 600;
            font-size: 1.15rem;
            transition: all 0.3s ease;
            box-shadow: 0 4px 20px rgba(0, 217, 255, 0.3);
        }
        .btn-primary:hover {
            transform: translateY(-3px);
            box-shadow: 0 8px 30px rgba(0, 217, 255, 0.4);
        }
        .footer {
            margin-top: 50px;
            font-size: 0.85rem;
            opacity: 0.5;
        }
    """.trimIndent()

    /**
     * Estilos CSS para el explorador de archivos.
     */
    private fun getFileBrowserStyles(): String = """
        * { box-sizing: border-box; margin: 0; padding: 0; }
        body { 
            font-family: 'Inter', system-ui, sans-serif;
            background: #0f0f1a;
            color: #fff;
            min-height: 100vh;
        }
        
        /* Navbar */
        .navbar {
            display: flex;
            align-items: center;
            justify-content: space-between;
            padding: 16px 24px;
            background: rgba(26, 26, 46, 0.95);
            border-bottom: 1px solid rgba(255,255,255,0.1);
            position: sticky;
            top: 0;
            z-index: 100;
            backdrop-filter: blur(10px);
        }
        .navbar-brand {
            display: flex;
            align-items: center;
            gap: 10px;
            text-decoration: none;
            color: #fff;
        }
        .brand-icon { font-size: 28px; }
        .brand-text { 
            font-size: 1.3rem; 
            font-weight: 700;
            background: linear-gradient(135deg, #00d9ff, #00ff88);
            -webkit-background-clip: text;
            -webkit-text-fill-color: transparent;
        }
        .search-box {
            display: flex;
            align-items: center;
            background: rgba(255,255,255,0.1);
            border-radius: 10px;
            padding: 10px 16px;
            min-width: 300px;
        }
        .search-icon { margin-right: 10px; opacity: 0.6; }
        .search-input {
            background: none;
            border: none;
            color: #fff;
            font-size: 0.95rem;
            width: 100%;
            outline: none;
        }
        .search-input::placeholder { color: rgba(255,255,255,0.4); }
        .view-toggle {
            display: flex;
            align-items: center;
            justify-content: center;
            width: 44px;
            height: 44px;
            background: rgba(255,255,255,0.1);
            border-radius: 10px;
            text-decoration: none;
            font-size: 1.3rem;
            transition: background 0.2s;
        }
        .view-toggle:hover { background: rgba(255,255,255,0.2); }
        
        /* Breadcrumbs */
        .breadcrumb-container {
            display: flex;
            align-items: center;
            justify-content: space-between;
            padding: 16px 24px;
            background: rgba(255,255,255,0.03);
            border-bottom: 1px solid rgba(255,255,255,0.05);
        }
        .breadcrumb {
            display: flex;
            align-items: center;
            gap: 8px;
            flex-wrap: wrap;
        }
        .breadcrumb-item {
            display: flex;
            align-items: center;
            gap: 6px;
            color: #00d9ff;
            text-decoration: none;
            padding: 6px 12px;
            background: rgba(0, 217, 255, 0.1);
            border-radius: 6px;
            font-size: 0.9rem;
            transition: background 0.2s;
        }
        .breadcrumb-item:hover { background: rgba(0, 217, 255, 0.2); }
        .breadcrumb-separator { color: rgba(255,255,255,0.3); }
        .item-count { 
            font-size: 0.85rem; 
            opacity: 0.6;
            background: rgba(255,255,255,0.05);
            padding: 6px 12px;
            border-radius: 6px;
        }
        
        /* Main Container */
        .main-container {
            padding: 24px;
            max-width: 1600px;
            margin: 0 auto;
        }
        
        /* Stats Bar */
        .stats-bar {
            display: flex;
            gap: 16px;
            margin-bottom: 24px;
        }
        .stat {
            display: flex;
            align-items: center;
            gap: 10px;
            padding: 12px 20px;
            background: rgba(255,255,255,0.05);
            border-radius: 12px;
        }
        .stat-icon { font-size: 1.3rem; }
        .stat-value { font-size: 1.1rem; font-weight: 600; color: #00d9ff; }
        .stat-label { font-size: 0.85rem; opacity: 0.6; }
        
        /* File Grid */
        .file-grid {
            display: grid;
            grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
            gap: 20px;
        }
        .file-card {
            display: flex;
            flex-direction: column;
            background: rgba(255,255,255,0.05);
            border-radius: 16px;
            overflow: hidden;
            text-decoration: none;
            color: #fff;
            transition: all 0.3s ease;
            border: 1px solid transparent;
        }
        .file-card:hover {
            transform: translateY(-4px);
            background: rgba(255,255,255,0.08);
            border-color: rgba(0, 217, 255, 0.3);
            box-shadow: 0 10px 30px rgba(0,0,0,0.3);
        }
        .card-preview {
            aspect-ratio: 1;
            display: flex;
            align-items: center;
            justify-content: center;
            background: rgba(0,0,0,0.2);
            position: relative;
            overflow: hidden;
        }
        .folder-icon { font-size: 64px; }
        .file-icon { font-size: 48px; }
        .image-preview {
            width: 100%;
            height: 100%;
            object-fit: cover;
        }
        .fallback-icon {
            display: flex;
            align-items: center;
            justify-content: center;
            width: 100%;
            height: 100%;
            font-size: 48px;
        }
        .extension-badge {
            position: absolute;
            bottom: 8px;
            right: 8px;
            padding: 4px 8px;
            background: rgba(0,0,0,0.7);
            border-radius: 4px;
            font-size: 0.7rem;
            font-weight: 600;
            letter-spacing: 0.5px;
        }
        .card-info {
            padding: 14px;
            display: flex;
            flex-direction: column;
            gap: 4px;
        }
        .card-name {
            font-size: 0.9rem;
            font-weight: 500;
            white-space: nowrap;
            overflow: hidden;
            text-overflow: ellipsis;
        }
        .card-size, .card-type {
            font-size: 0.8rem;
            opacity: 0.6;
        }
        .card-actions {
            padding: 0 14px 14px;
        }
        .action-btn {
            padding: 6px 12px;
            background: rgba(0, 255, 136, 0.2);
            border-radius: 6px;
            font-size: 0.8rem;
            cursor: pointer;
        }
        
        /* File List */
        .file-list {
            display: flex;
            flex-direction: column;
            gap: 8px;
        }
        .file-row {
            display: flex;
            align-items: center;
            gap: 16px;
            padding: 16px 20px;
            background: rgba(255,255,255,0.05);
            border-radius: 12px;
            transition: all 0.2s ease;
        }
        .file-row:hover {
            background: rgba(255,255,255,0.08);
        }
        .row-icon { font-size: 32px; }
        .row-info { flex: 1; display: flex; flex-direction: column; gap: 4px; }
        .row-name {
            color: #fff;
            text-decoration: none;
            font-weight: 500;
        }
        .row-name:hover { color: #00d9ff; }
        .row-meta { font-size: 0.85rem; opacity: 0.6; }
        .btn-download {
            padding: 8px 16px;
            background: linear-gradient(135deg, #00d9ff, #00ff88);
            color: #0f0f1a;
            text-decoration: none;
            border-radius: 8px;
            font-size: 0.85rem;
            font-weight: 500;
            transition: all 0.2s;
        }
        .btn-download:hover {
            transform: scale(1.05);
        }
        
        /* Empty State */
        .empty-state {
            text-align: center;
            padding: 80px 20px;
        }
        .empty-icon { font-size: 80px; margin-bottom: 20px; opacity: 0.5; }
        .empty-state h3 { font-size: 1.5rem; margin-bottom: 10px; }
        .empty-state p { opacity: 0.6; margin-bottom: 30px; }
        .btn-secondary {
            display: inline-block;
            padding: 12px 24px;
            background: rgba(255,255,255,0.1);
            color: #fff;
            text-decoration: none;
            border-radius: 10px;
            transition: background 0.2s;
        }
        .btn-secondary:hover { background: rgba(255,255,255,0.2); }
        
        /* Color Classes */
        .color-folder { filter: drop-shadow(0 0 10px rgba(255, 193, 7, 0.3)); }
        .color-image { filter: drop-shadow(0 0 10px rgba(233, 30, 99, 0.3)); }
        .color-video { filter: drop-shadow(0 0 10px rgba(156, 39, 176, 0.3)); }
        .color-audio { filter: drop-shadow(0 0 10px rgba(0, 150, 136, 0.3)); }
        .color-pdf { filter: drop-shadow(0 0 10px rgba(244, 67, 54, 0.3)); }
        .color-archive { filter: drop-shadow(0 0 10px rgba(121, 85, 72, 0.3)); }
        .color-apk { filter: drop-shadow(0 0 10px rgba(76, 175, 80, 0.3)); }
        .color-doc { filter: drop-shadow(0 0 10px rgba(33, 150, 243, 0.3)); }
        .color-excel { filter: drop-shadow(0 0 10px rgba(76, 175, 80, 0.3)); }
        .color-code { filter: drop-shadow(0 0 10px rgba(255, 152, 0, 0.3)); }
        
        /* Footer */
        .app-footer {
            padding: 20px;
            text-align: center;
            border-top: 1px solid rgba(255,255,255,0.05);
            margin-top: 40px;
        }
        .footer-content { font-size: 0.85rem; opacity: 0.5; }
        
        /* Responsive */
        @media (max-width: 768px) {
            .navbar { flex-wrap: wrap; gap: 12px; }
            .navbar-center { order: 3; width: 100%; }
            .search-box { min-width: 100%; }
            .file-grid {
                grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
                gap: 12px;
            }
            .breadcrumb-container { flex-direction: column; gap: 12px; align-items: flex-start; }
            .stats-bar { flex-wrap: wrap; }
        }
    """.trimIndent()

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
