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
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.html.*
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Servidor HTTP embebido usando Ktor/Netty.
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
    private val _serverState = MutableStateFlow<ServerState>(ServerState.Stopped)
    val serverState: StateFlow<ServerState> = _serverState.asStateFlow()
    private val _logs = MutableStateFlow<List<ServerLog>>(emptyList())
    val logs: StateFlow<List<ServerLog>> = _logs.asStateFlow()

    fun start(port: Int = DEFAULT_PORT) {
        if (server != null) {
            addLog(LogLevel.WARNING, "El servidor ya está en ejecución"); return
        }
        _serverState.value = ServerState.Starting
        addLog(LogLevel.INFO, "Iniciando servidor en puerto $port...")
        try {
            val ipAddress = NetworkUtils.getLocalIpAddress(context)
                ?: throw Exception("No se pudo obtener la dirección IP")
            server = embeddedServer(Netty, port = port) { configureServer() }.start(wait = false)
            _serverState.value = ServerState.Running(ipAddress, port)
            addLog(LogLevel.INFO, "✓ Servidor iniciado en http://$ipAddress:$port")
        } catch (e: Exception) {
            _serverState.value = ServerState.Error(e.message ?: "Error desconocido")
            addLog(LogLevel.ERROR, "Error al iniciar servidor: ${e.message}")
        }
    }

    fun stop() {
        _serverState.value = ServerState.Stopping
        addLog(LogLevel.INFO, "Deteniendo servidor...")
        try {
            server?.stop(1000, 2000); server = null
            _serverState.value = ServerState.Stopped
            addLog(LogLevel.INFO, "✓ Servidor detenido")
        } catch (e: Exception) {
            _serverState.value = ServerState.Error(e.message ?: "Error")
            addLog(LogLevel.ERROR, "Error: ${e.message}")
        }
    }

    fun isRunning(): Boolean = server != null && _serverState.value is ServerState.Running

    private fun Application.configureServer() {
        install(ContentNegotiation) {
            json(Json {
                prettyPrint = true; isLenient = true; ignoreUnknownKeys = true
            })
        }
        install(CORS) {
            anyHost(); allowHeader(HttpHeaders.ContentType); allowMethod(HttpMethod.Get); allowMethod(
            HttpMethod.Post
        ); allowMethod(HttpMethod.Delete)
        }
        install(StatusPages) {
            exception<Throwable> { call, cause ->
                addLog(
                    LogLevel.ERROR,
                    "Error: ${cause.message}"
                ); call.respondText(
                "Error: ${cause.message}",
                status = HttpStatusCode.InternalServerError
            )
            }
        }
        routing { configureRoutes() }
    }

    private fun Routing.configureRoutes() {
        get("/") {
            addLog(
                LogLevel.INFO,
                "GET /"
            ); call.respondHtml(HttpStatusCode.OK) { renderHomePage() }
        }
        get("/api/files") {
            val path = call.request.queryParameters["path"] ?: ""; call.respond(
            fileSystemManager.listDirectory(path)
        )
        }
        get("/download/{path...}") {
            val path = call.parameters.getAll("path")?.joinToString(File.separator) ?: ""
            val file = fileSystemManager.getFile(path)
            if (file != null) {
                call.response.header(
                    HttpHeaders.ContentDisposition,
                    ContentDisposition.Attachment.withParameter(
                        ContentDisposition.Parameters.FileName,
                        file.name
                    ).toString()
                )
                call.respondFile(file)
            } else call.respond(HttpStatusCode.NotFound, "Archivo no encontrado")
        }
        get("/preview/{path...}") {
            val path = call.parameters.getAll("path")?.joinToString(File.separator) ?: ""
            val file = fileSystemManager.getFile(path)
            if (file != null) call.respondFile(file) else call.respond(HttpStatusCode.NotFound)
        }
        get("/view/{path...}") {
            val path = call.parameters.getAll("path")?.joinToString(File.separator) ?: ""
            val fileInfo = fileSystemManager.getFileInfo(path)
            if (fileInfo != null && !fileInfo.isDirectory) call.respondHtml(HttpStatusCode.OK) {
                renderFileViewer(
                    fileInfo
                )
            }
            else call.respondRedirect("/browse?path=${path.substringBeforeLast("/", "")}")
        }
        post("/api/rename") {
            val params = call.receiveParameters()
            val path = params["path"] ?: ""
            val newName = params["newName"] ?: ""
            if (path.isBlank() || newName.isBlank()) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    mapOf("error" to "Parámetros inválidos")
                ); return@post
            }
            val result = fileSystemManager.renameFile(path, newName)
            if (result != null) {
                addLog(
                    LogLevel.INFO,
                    "✓ Renombrado: $path -> $newName"
                ); call.respond(mapOf("success" to true, "newPath" to result.path))
            } else call.respond(HttpStatusCode.BadRequest, mapOf("error" to "No se pudo renombrar"))
        }
        post("/api/delete") {
            val params = call.receiveParameters()
            val path = params["path"] ?: ""
            if (path.isBlank()) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    mapOf("error" to "Ruta inválida")
                ); return@post
            }
            val success = fileSystemManager.deleteFile(path)
            if (success) {
                addLog(LogLevel.INFO, "✓ Eliminado: $path"); call.respond(mapOf("success" to true))
            } else call.respond(HttpStatusCode.BadRequest, mapOf("error" to "No se pudo eliminar"))
        }
        post("/api/createFolder") {
            val params = call.receiveParameters()
            val parentPath = params["parentPath"] ?: ""
            val folderName = params["folderName"] ?: ""
            if (folderName.isBlank()) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    mapOf("error" to "Nombre inválido")
                ); return@post
            }
            val result = fileSystemManager.createFolder(parentPath, folderName)
            if (result != null) call.respond(mapOf("success" to true, "path" to result.path))
            else call.respond(HttpStatusCode.BadRequest, mapOf("error" to "No se pudo crear"))
        }
        get("/api/status") {
            call.respond(
                mapOf(
                    "status" to "running",
                    "device" to deviceType.displayName,
                    "version" to "1.0.0"
                )
            )
        }
        get("/browse") {
            val path = call.request.queryParameters["path"] ?: ""
            val view = call.request.queryParameters["view"] ?: "grid"
            addLog(LogLevel.INFO, "GET /browse?path=$path")
            call.respondHtml(HttpStatusCode.OK) { renderFileBrowser(path, view) }
        }
    }

    private fun HTML.renderHomePage() {
        head {
            title { +"OmniFlow Files" }
            meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
            style { unsafe { raw(getHomePageStyles()) } }
        }
        body {
            div("container") {
                div("logo-section") { div("logo") { +"🗂️" }; h1 { +"OmniFlow Files" }; p("tagline") { +"Gestor de Archivos Multi-Dispositivo" } }
                div("device-card") {
                    div("device-icon") { +getDeviceEmoji() }; div("device-info") {
                    span(
                        "device-label"
                    ) { +"Conectado desde" }; span("device-name") { +deviceType.displayName }
                }
                }
                div("features") {
                    div("feature") { span("feature-icon") { +"📁" }; span("feature-text") { +"Explora" } }
                    div("feature") { span("feature-icon") { +"⬇️" }; span("feature-text") { +"Descarga" } }
                    div("feature") { span("feature-icon") { +"🔒" }; span("feature-text") { +"Seguro" } }
                }
                a(
                    href = "/browse",
                    classes = "btn-primary"
                ) { span { +"📁" }; span { +"Explorar Archivos" } }
                div("footer") { +"OmniFlow Files v1.0.0" }
            }
        }
    }

    private fun HTML.renderFileViewer(fileInfo: dall.app.omniflow.core.model.FileItem) {
        val isImage = fileInfo.mimeType?.startsWith("image/") == true
        val isVideo = fileInfo.mimeType?.startsWith("video/") == true
        val isAudio = fileInfo.mimeType?.startsWith("audio/") == true
        val isPdf = fileInfo.extension?.lowercase() == "pdf"
        val isText =
            fileInfo.mimeType?.startsWith("text/") == true || fileInfo.extension?.lowercase() in listOf(
                "txt",
                "json",
                "xml",
                "html",
                "css",
                "js",
                "kt",
                "java",
                "py",
                "md",
                "log",
                "ini",
                "conf",
                "yaml",
                "yml"
            )
        val parentPath = fileInfo.path.substringBeforeLast("/", "")
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val lastModified = dateFormat.format(Date(fileInfo.lastModified))

        head {
            title { +"${fileInfo.name} - OmniFlow" }
            meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
            style { unsafe { raw(getViewerStyles()) } }
        }
        body {
            nav("navbar") {
                a(
                    href = "/browse?path=$parentPath",
                    classes = "back-btn"
                ) { span { +"←" }; span { +"Volver" } }
                div("navbar-title") { +fileInfo.name }
                div("navbar-actions") {
                    button(classes = "action-btn") {
                        id = "menuBtn"; attributes["onclick"] = "toggleMenu()"; +"⋮"
                    }
                }
            }
            div("dropdown-menu") {
                id = "dropdownMenu"
                a(
                    href = "/download/${fileInfo.path}",
                    classes = "menu-item"
                ) { span("menu-icon") { +"⬇️" }; span { +"Descargar" } }
                div("menu-item") {
                    attributes["onclick"] =
                        "showRenameModal()"; span("menu-icon") { +"✏️" }; span { +"Renombrar" }
                }
                div("menu-item menu-item-danger") {
                    attributes["onclick"] =
                        "showDeleteModal()"; span("menu-icon") { +"🗑️" }; span { +"Eliminar" }
                }
            }
            div("viewer-container") {
                div("preview-section") {
                    when {
                        isImage -> img(classes = "preview-image") {
                            src = "/preview/${fileInfo.path}"; alt = fileInfo.name
                        }

                        isVideo -> video(classes = "preview-video") {
                            attributes["controls"] = "true"; source {
                            src = "/preview/${fileInfo.path}"; type =
                            fileInfo.mimeType ?: "video/mp4"
                        }
                        }

                        isAudio -> div("audio-preview") {
                            div("audio-icon") { +"🎵" }; audio(classes = "preview-audio") {
                            attributes["controls"] = "true"; source {
                            src = "/preview/${fileInfo.path}"; type =
                            fileInfo.mimeType ?: "audio/mpeg"
                        }
                        }
                        }

                        isPdf -> div("pdf-preview") {
                            iframe(classes = "preview-pdf") {
                                src = "/preview/${fileInfo.path}"
                            }
                        }

                        isText -> div("text-preview") { id = "textContent"; +"Cargando..." }
                        else -> div("generic-preview") {
                            div("file-icon-large") {
                                +getFileIcon(
                                    fileInfo
                                )
                            }; p { +"Vista previa no disponible" }
                        }
                    }
                }
                div("file-info-panel") {
                    h3 { +"Información" }
                    div("info-grid") {
                        div("info-item") { span("info-label") { +"Nombre" }; span("info-value") { +fileInfo.name } }
                        div("info-item") { span("info-label") { +"Tamaño" }; span("info-value") { +fileInfo.formattedSize } }
                        div("info-item") {
                            span("info-label") { +"Tipo" }; span("info-value") {
                            +(fileInfo.mimeType ?: "Desconocido")
                        }
                        }
                        div("info-item") { span("info-label") { +"Modificado" }; span("info-value") { +lastModified } }
                    }
                    div("action-buttons") {
                        a(
                            href = "/download/${fileInfo.path}",
                            classes = "btn-primary"
                        ) { span { +"⬇️" }; span { +"Descargar" } }
                    }
                }
            }
            renderModals()
        }
    }

    private fun HTML.renderFileBrowser(currentPath: String, viewMode: String) {
        val directory = fileSystemManager.listDirectory(currentPath)
        val items = directory.items
        val isGridView = viewMode == "grid"

        head {
            title {
                +"${
                    if (currentPath.isEmpty()) "Inicio" else currentPath.split("/").last()
                } - OmniFlow"
            }
            meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
            style { unsafe { raw(getBrowserStyles()) } }
        }
        body {
            nav("navbar") {
                div("navbar-left") {
                    a(
                        href = "/",
                        classes = "navbar-brand"
                    ) { span("brand-icon") { +"🗂️" }; span("brand-text") { +"OmniFlow" } }
                }
                div("navbar-center") {
                    div("search-box") {
                        span("search-icon") { +"🔍" }; input(
                        type = InputType.text,
                        classes = "search-input"
                    ) {
                        id = "searchInput"; placeholder = "Buscar..."; attributes["onkeyup"] =
                        "filterFiles()"
                    }
                    }
                }
                div("navbar-right") {
                    a(
                        href = "/browse?path=$currentPath&view=${if (isGridView) "list" else "grid"}",
                        classes = "view-toggle"
                    ) { +if (isGridView) "☰" else "▦" }
                    a(
                        href = "/api/status",
                        classes = "status-pill"
                    ) { span("status-dot") { }; span { +deviceType.displayName } }
                }
            }

            div("container") {
                div("header") {
                    h2 {
                        +if (currentPath.isEmpty()) "Archivos" else currentPath.split("/").last()
                    }
                    div("breadcrumbs") {
                        a(href = "/browse") { +"Inicio" }
                        val parts = currentPath.split("/").filter { it.isNotBlank() }
                        var cumulativePath = ""
                        parts.forEach { part ->
                            cumulativePath += "/$part"
                            span { +"/" }
                            a(href = "/browse?path=${cumulativePath.trim('/')}") { +part }
                        }
                    }
                }

                div("toolbar") {
                    div("view-switch") {
                        a(
                            href = "/browse?path=$currentPath&view=grid",
                            classes = if (isGridView) "active" else ""
                        ) { +"▦" }
                        a(
                            href = "/browse?path=$currentPath&view=list",
                            classes = if (!isGridView) "active" else ""
                        ) { +"☰" }
                    }
                }

                if (items.isEmpty()) {
                    div("empty-state") {
                        div("empty-icon") { +"📭" }
                        h3 { +"Vacío" }
                        p { +"No hay archivos en esta carpeta." }
                    }
                } else {
                    if (isGridView) {
                        div("file-grid") {
                            items.forEach { fileItem ->
                                div("file-card") {
                                    a(href = if (fileItem.isDirectory) "/browse?path=${fileItem.path}" else "/view/${fileItem.path}") {
                                        div("file-icon") { +getFileIcon(fileItem) }
                                        div("file-name") { +fileItem.name }
                                        div("file-meta") {
                                            span { +if (fileItem.isDirectory) "Carpeta" else fileItem.formattedSize }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        table("file-table") {
                            thead {
                                tr {
                                    th { +"Nombre" }
                                    th { +"Tipo" }
                                    th { +"Tamaño" }
                                }
                            }
                            tbody {
                                items.forEach { fileItem ->
                                    tr {
                                        td {
                                            a(href = if (fileItem.isDirectory) "/browse?path=${fileItem.path}" else "/view/${fileItem.path}") {
                                                +getFileIcon(fileItem); +" "; +fileItem.name
                                            }
                                        }
                                        td { +if (fileItem.isDirectory) "Carpeta" else (fileItem.mimeType ?: "Archivo") }
                                        td { +if (fileItem.isDirectory) "-" else fileItem.formattedSize }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            script { unsafe { raw(getBrowserScripts()) } }
        }
    }

    private fun getDeviceEmoji(): String = when (deviceType) {
        DeviceType.MOBILE -> "📱"
        DeviceType.TV -> "📺"
        DeviceType.WEAR -> "⌚"
        DeviceType.AUTO -> "🚗"
    }

    private fun addLog(level: LogLevel, message: String) {
        val log = ServerLog(level = level, message = message)
        _logs.value = (listOf(log) + _logs.value).take(50)
    }

    // Icono según archivo
    private fun getFileIcon(item: dall.app.omniflow.core.model.FileItem): String {
        if (item.isDirectory) return "📁"
        return when (item.extension?.lowercase()) {
            "jpg", "jpeg", "png", "gif", "webp" -> "🖼️"
            "mp4", "mkv", "avi", "mov" -> "🎬"
            "mp3", "wav", "flac", "aac" -> "🎵"
            "pdf" -> "📕"
            "doc", "docx", "txt" -> "📝"
            "zip", "rar", "7z" -> "📦"
            "apk" -> "📱"
            else -> "📄"
        }
    }

    private fun getHomePageStyles(): String = ""
    private fun getViewerStyles(): String = ""
    private fun getBrowserStyles(): String = ""
    private fun getBrowserScripts(): String = ""

    @Suppress("UnusedReceiverParameter")
    private fun BODY.renderModals() {
        // No-op
    }
}
