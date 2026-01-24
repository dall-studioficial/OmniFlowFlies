package dall.app.omniflow.core.server

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.StringRes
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
import java.io.ByteArrayOutputStream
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
        private const val SERVER_VERSION = "1.0.0"
    }

    private var server: ApplicationEngine? = null
    private val fileSystemManager = FileSystemManager.getInstance(context)
    private val _serverState = MutableStateFlow<ServerState>(ServerState.Stopped)
    val serverState: StateFlow<ServerState> = _serverState.asStateFlow()
    private val _logs = MutableStateFlow<List<ServerLog>>(emptyList())
    val logs: StateFlow<List<ServerLog>> = _logs.asStateFlow()
    private fun str(@StringRes resId: Int, vararg formatArgs: Any): String =
        context.getString(resId, *formatArgs)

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
                    "version" to SERVER_VERSION
                )
            )
        }
        get("/browse") {
            val path = call.request.queryParameters["path"] ?: ""
            val view = call.request.queryParameters["view"] ?: "grid"
            addLog(LogLevel.INFO, "GET /browse?path=$path")
            call.respondHtml(HttpStatusCode.OK) { renderFileBrowser(path, view) }
        }
        get("/thumbnail/{path...}") {
            val path = call.parameters.getAll("path")?.joinToString(File.separator) ?: ""
            val file = fileSystemManager.getFile(path)
            if (file == null || !file.isFile || !isImageExtension(file.extension ?: "")) {
                call.respond(HttpStatusCode.NotFound, "No thumbnail")
                return@get
            }
            val thumb = generateThumbnail(file)
            if (thumb != null) {
                call.respondBytes(thumb, ContentType.Image.JPEG)
            } else {
                call.respond(HttpStatusCode.InternalServerError, "No thumbnail")
            }
        }
    }

    private fun HTML.renderHomePage() {
        head {
            title { +str(R.string.server_app_name) }
            meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
            style { unsafe { raw(getHomePageStyles()) } }
        }
        body {
            div("container") {
                div("logo-section") {
                    div("logo") { +"🗂️" }
                    h1 { +str(R.string.server_app_name) }
                    p("tagline") { +str(R.string.server_tagline) }
                }
                div("device-card") {
                    div("device-icon") { +getDeviceEmoji() }
                    div("device-info") {
                        span("device-label") { +str(R.string.server_device_connected_from) }
                        span("device-name") { +deviceType.displayName }
                    }
                }
                div("features") {
                    div("feature") { span("feature-icon") { +"📁" }; span("feature-text") { +str(R.string.server_feature_explore) } }
                    div("feature") { span("feature-icon") { +"⬇️" }; span("feature-text") { +str(R.string.server_feature_download) } }
                    div("feature") { span("feature-icon") { +"🔒" }; span("feature-text") { +str(R.string.server_feature_secure) } }
                }
                a(href = "/browse", classes = "btn-primary") {
                    span { +"📁" }
                    span { +str(R.string.server_button_explore_files) }
                }
                div("footer") {
                    +str(R.string.server_footer_format, str(R.string.server_app_name), SERVER_VERSION)
                }
            }
        }
    }

    private fun HTML.renderFileViewer(fileInfo: dall.app.omniflow.core.model.FileItem) {
        val isImage = fileInfo.mimeType?.startsWith("image/") == true
        val isVideo = fileInfo.mimeType?.startsWith("video/") == true
        val isAudio = fileInfo.mimeType?.startsWith("audio/") == true
        val isPdf = fileInfo.extension?.lowercase() == "pdf"
        val isText = fileInfo.mimeType?.startsWith("text/") == true || fileInfo.extension?.lowercase() in listOf(
            "txt", "json", "xml", "html", "css", "js", "kt", "java", "py", "md", "log", "ini", "conf", "yaml", "yml"
        )
        val parentPath = fileInfo.path.substringBeforeLast("/", "")
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val lastModified = dateFormat.format(Date(fileInfo.lastModified))

        head {
            title { +str(R.string.server_viewer_title_format, fileInfo.name, str(R.string.server_app_name)) }
            meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
            style { unsafe { raw(getViewerStyles()) } }
        }
        body {
            nav("navbar") {
                a(href = "/browse?path=$parentPath", classes = "back-btn") {
                    span { +"←" }
                    span { +str(R.string.server_button_back) }
                }
                div("navbar-title") { +fileInfo.name }
                div("navbar-actions") {
                    div("dropdown-wrapper") {
                        button(classes = "action-btn") {
                            id = "menuBtn"
                            attributes["type"] = "button"
                            attributes["aria-haspopup"] = "true"
                            attributes["aria-expanded"] = "false"
                            attributes["onclick"] = "toggleMenu(event)"
                            +"⋮"
                        }
                        div("dropdown-menu") {
                            id = "dropdownMenu"
                            a(href = "/download/${fileInfo.path}", classes = "menu-item") {
                                attributes["onclick"] = "closeMenu()"
                                span("menu-icon") { +"⬇️" }
                                span { +str(R.string.server_menu_download) }
                            }
                            button(classes = "menu-item") {
                                attributes["type"] = "button"
                                attributes["onclick"] = "closeMenu(); renameFile('${fileInfo.path}')"
                                span("menu-icon") { +"✏️" }
                                span { +str(R.string.server_menu_rename) }
                            }
                            button(classes = "menu-item menu-item-danger") {
                                attributes["type"] = "button"
                                attributes["onclick"] = "closeMenu(); deleteFile('${fileInfo.path}')"
                                span("menu-icon") { +"🗑️" }
                                span { +str(R.string.server_menu_delete) }
                            }
                        }
                    }
                }
            }
            div("viewer-container") {
                div("preview-section") {
                    when {
                        isImage -> img(classes = "preview-image") { src = "/preview/${fileInfo.path}"; alt = fileInfo.name }
                        isVideo -> video(classes = "preview-video") {
                            attributes["controls"] = "true"
                            source { src = "/preview/${fileInfo.path}"; type = fileInfo.mimeType ?: "video/mp4" }
                        }
                        isAudio -> div("audio-preview") {
                            div("audio-icon") { +"🎵" }
                            audio(classes = "preview-audio") {
                                attributes["controls"] = "true"
                                source { src = "/preview/${fileInfo.path}"; type = fileInfo.mimeType ?: "audio/mpeg" }
                            }
                        }
                        isPdf -> div("pdf-preview") { iframe(classes = "preview-pdf") { src = "/preview/${fileInfo.path}" } }
                        isText -> div("text-preview") { id = "textContent"; +str(R.string.server_text_loading) }
                        else -> div("generic-preview") {
                            div("file-icon-large") { +getFileIcon(fileInfo) }
                            p { +str(R.string.server_text_no_preview) }
                        }
                    }
                }
                div("file-info-panel") {
                    h3 { +str(R.string.server_section_info) }
                    div("info-grid") {
                        div("info-item") { span("info-label") { +str(R.string.server_label_name) }; span("info-value") { +fileInfo.name } }
                        div("info-item") { span("info-label") { +str(R.string.server_label_size) }; span("info-value") { +fileInfo.formattedSize } }
                        div("info-item") {
                            span("info-label") { +str(R.string.server_label_type) }
                            span("info-value") { +(fileInfo.mimeType ?: str(R.string.server_unknown_type)) }
                        }
                        div("info-item") { span("info-label") { +str(R.string.server_label_modified) }; span("info-value") { +lastModified } }
                    }
                    div("action-buttons") {
                        a(href = "/download/${fileInfo.path}", classes = "btn-primary") {
                            span { +"⬇️" }
                            span { +str(R.string.server_button_download) }
                        }
                    }
                    div("chip-row") {
                        a(classes = "chip primary", href = "#") {
                            attributes["onclick"] = "renameFile('${fileInfo.path}')"
                            span { +"✏️" }
                            span { +str(R.string.server_menu_rename) }
                        }
                        a(classes = "chip danger", href = "#") {
                            attributes["onclick"] = "deleteFile('${fileInfo.path}')"
                            span { +"🗑️" }
                            span { +str(R.string.server_menu_delete) }
                        }
                    }
                }
            }
            renderModals()
            script { unsafe { raw(getViewerScripts(fileInfo.path)) } }
        }
    }

    private fun HTML.renderFileBrowser(currentPath: String, viewMode: String) {
        val directory = fileSystemManager.listDirectory(currentPath)
        val items = directory.items
        val isGridView = viewMode == "grid"
        val pageTitle = if (currentPath.isEmpty()) str(R.string.server_header_root) else currentPath.split("/").last()

        head {
            title { +str(R.string.server_browser_title_format, pageTitle, str(R.string.server_app_name)) }
            meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
            style { unsafe { raw(getBrowserStyles()) } }
        }
        body {
            nav("navbar") {
                div("navbar-left") {
                    a(href = "/", classes = "navbar-brand") {
                        span("brand-icon") { +"🗂️" }
                        span("brand-text") { +str(R.string.server_app_name) }
                    }
                }
                div("navbar-center") {
                    div("search-box") {
                        span("search-icon") { +"🔍" }
                        input(type = InputType.text, classes = "search-input") {
                            id = "searchInput"
                            placeholder = str(R.string.server_search_placeholder)
                            attributes["onkeyup"] = "filterFiles()"
                        }
                    }
                }
                div("navbar-right") {
                    a(
                        href = "/browse?path=$currentPath&view=${if (isGridView) "list" else "grid"}",
                        classes = "view-toggle"
                    ) { +if (isGridView) "☰" else "▦" }
                    div("status-pill") {
                        attributes["role"] = "status"
                        span("status-dot") { }
                        span { +deviceType.displayName }
                    }
                }
            }

            div("container") {
                div("header") {
                    h2 { +pageTitle }
                    div("breadcrumbs") {
                        a(href = "/browse") { +str(R.string.server_breadcrumb_home) }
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
                        a(href = "/browse?path=$currentPath&view=grid", classes = if (isGridView) "active" else "") { +"▦" }
                        a(href = "/browse?path=$currentPath&view=list", classes = if (!isGridView) "active" else "") { +"☰" }
                    }
                }

                if (items.isEmpty()) {
                    div("empty-state") {
                        div("empty-icon") { +"📭" }
                        h3 { +str(R.string.server_empty_title) }
                        p { +str(R.string.server_empty_description) }
                    }
                } else {
                    if (isGridView) {
                        div("file-grid") {
                            items.forEach { fileItem ->
                                div("file-card") {
                                    a(href = if (fileItem.isDirectory) "/browse?path=${fileItem.path}" else "/view/${fileItem.path}") {
                                        if (!fileItem.isDirectory && isImageExtension(fileItem.extension ?: "")) {
                                            img(src = "/thumbnail/${fileItem.path}", classes = "thumb") { alt = fileItem.name }
                                        } else {
                                            div("file-icon") { +getFileIcon(fileItem) }
                                        }
                                        div("file-name") { +fileItem.name }
                                        div("file-meta") {
                                            span { +if (fileItem.isDirectory) str(R.string.server_label_folder) else fileItem.formattedSize }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        table("file-table") {
                            thead {
                                tr {
                                    th { +str(R.string.server_table_header_name) }
                                    th { +str(R.string.server_table_header_type) }
                                    th { +str(R.string.server_table_header_size) }
                                }
                            }
                            tbody {
                                items.forEach { fileItem ->
                                    tr {
                                        td {
                                            a(href = if (fileItem.isDirectory) "/browse?path=${fileItem.path}" else "/view/${fileItem.path}") {
                                                if (!fileItem.isDirectory && isImageExtension(fileItem.extension ?: "")) {
                                                    img(src = "/thumbnail/${fileItem.path}", classes = "thumb thumb-inline") { alt = fileItem.name }
                                                } else {
                                                    +getFileIcon(fileItem)
                                                    +" "
                                                }
                                                +fileItem.name
                                            }
                                        }
                                        td { +if (fileItem.isDirectory) str(R.string.server_label_folder) else (fileItem.mimeType ?: str(R.string.server_unknown_type)) }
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

    private fun getHomePageStyles(): String = """
        :root {
          --bg: #f5f7fb;
          --surface: #ffffff;
          --primary: #6750a4;
          --on-primary: #ffffff;
          --text: #1f1f1f;
          --muted: #5f6368;
          --shadow: 0 18px 36px rgba(31, 41, 55, 0.12);
          --radius: 20px;
          --gap: 16px;
          font-family: 'Inter','Segoe UI',system-ui,-apple-system,sans-serif;
        }
        * { box-sizing: border-box; }
        body {
          margin: 0;
          min-height: 100vh;
          display: flex;
          align-items: center;
          justify-content: center;
          background: radial-gradient(circle at 20% 20%, rgba(103,80,164,0.12), transparent 30%),
                      radial-gradient(circle at 80% 0%, rgba(0,184,212,0.12), transparent 25%),
                      var(--bg);
          color: var(--text);
          padding: 24px;
        }
        .container {
          width: min(960px, 100%);
          background: var(--surface);
          border-radius: var(--radius);
          box-shadow: var(--shadow);
          padding: 32px;
          display: grid;
          gap: var(--gap);
        }
        .logo-section {
          display: flex;
          align-items: center;
          gap: 14px;
        }
        .logo {
          font-size: 42px;
          display: grid;
          place-items: center;
          width: 64px;
          height: 64px;
          border-radius: 18px;
          background: linear-gradient(135deg, #7c4dff, #00b8d4);
          color: #fff;
          box-shadow: 0 10px 24px rgba(124, 77, 255, 0.28);
        }
        h1 { margin: 0; font-size: 32px; letter-spacing: -0.5px; }
        .tagline { margin: 0; color: var(--muted); font-size: 16px; }
        .device-card {
          display: flex;
          align-items: center;
          gap: 14px;
          padding: 18px;
          border: 1px solid #eceef2;
          border-radius: 16px;
          background: #fafbff;
        }
        .device-icon { font-size: 26px; }
        .device-label { color: var(--muted); font-size: 14px; }
        .device-name { font-weight: 700; font-size: 16px; }
        .features { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 12px; }
        .feature {
          display: flex;
          align-items: center;
          gap: 10px;
          padding: 12px 14px;
          background: #f7f8fe;
          border-radius: 14px;
          border: 1px solid #eceef2;
          color: var(--text);
        }
        .feature-icon { font-size: 18px; }
        .feature-text { font-weight: 600; }
        .btn-primary {
          display: inline-flex;
          align-items: center;
          gap: 8px;
          justify-content: center;
          padding: 14px 18px;
          border-radius: 16px;
          background: var(--primary);
          color: var(--on-primary);
          text-decoration: none;
          font-weight: 700;
          box-shadow: 0 12px 24px rgba(103, 80, 164, 0.35);
          transition: transform 120ms ease, box-shadow 120ms ease, background 120ms ease;
        }
        .btn-primary:hover { transform: translateY(-1px); box-shadow: 0 16px 32px rgba(103,80,164,0.35); }
        .btn-primary:active { transform: translateY(0); box-shadow: 0 10px 20px rgba(103,80,164,0.3); }
        .footer { margin-top: 8px; color: var(--muted); font-size: 14px; }
        @media (max-width: 720px) {
          body { padding: 12px; }
          .container { padding: 20px; }
          .logo-section { flex-direction: column; align-items: flex-start; }
          .features { grid-template-columns: 1fr; }
        }
    """

    private fun getViewerStyles(): String = """
        :root {
          --bg: #f5f7fb;
          --surface: #ffffff;
          --surface-2: #f7f8fe;
          --primary: #6750a4;
          --text: #1f1f1f;
          --muted: #5f6368;
          --shadow: 0 16px 32px rgba(31,41,55,0.12);
          --radius: 18px;
          font-family: 'Inter','Segoe UI',system-ui,-apple-system,sans-serif;
        }
        * { box-sizing: border-box; }
        body { margin: 0; background: var(--bg); color: var(--text); }
        a { color: inherit; text-decoration: none; }
        nav.navbar {
          position: sticky;
          top: 0;
          display: flex;
          align-items: center;
          justify-content: space-between;
          padding: 14px 20px;
          background: rgba(255,255,255,0.92);
          backdrop-filter: blur(12px);
          border-bottom: 1px solid #e7e9f0;
          z-index: 10;
        }
        .back-btn { display: inline-flex; align-items: center; gap: 6px; padding: 10px 12px; border-radius: 12px; background: #eef0f7; font-weight: 600; }
        .navbar-title { font-weight: 700; font-size: 16px; max-width: 60vw; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
        .navbar-actions .action-btn { border: none; background: transparent; font-size: 20px; cursor: pointer; padding: 8px; }
        .dropdown-wrapper { position: relative; }
        .dropdown-menu {
          position: absolute;
          top: calc(100% + 6px);
          right: 0;
          min-width: 180px;
          background: var(--surface);
          border: 1px solid #e3e5ee;
          border-radius: 14px;
          box-shadow: 0 12px 28px rgba(15,23,42,0.18);
          padding: 8px 0;
          display: grid;
          gap: 4px;
          opacity: 0;
          visibility: hidden;
          transform: translateY(-6px);
          transition: opacity 120ms ease, transform 120ms ease, visibility 120ms ease;
          z-index: 20;
        }
        .dropdown-menu.open {
          opacity: 1;
          visibility: visible;
          transform: translateY(0);
        }
        .menu-item {
          background: transparent;
          border: none;
          display: flex;
          align-items: center;
          gap: 8px;
          padding: 8px 14px;
          font: inherit;
          color: var(--text);
          cursor: pointer;
          text-align: left;
          text-decoration: none;
          transition: background 120ms ease;
        }
        .menu-item:hover { background: #f3f4fb; }
        .menu-item.menu-item-danger { color: #b71c1c; }
        .menu-icon { width: 20px; display: inline-flex; justify-content: center; }
        .viewer-container { display: grid; grid-template-columns: 2fr 1fr; gap: 18px; padding: 18px; }
        .preview-section {
          background: var(--surface);
          border-radius: var(--radius);
          box-shadow: var(--shadow);
          padding: 16px;
          min-height: 420px;
          display: grid;
          place-items: center;
        }
        .preview-image, .preview-video, .preview-audio, .pdf-preview, .text-preview, .generic-preview {
          width: 100%;
          height: 100%;
          border: none;
          border-radius: 12px;
          object-fit: contain;
          background: #0f172a;
          color: #e2e8f0;
        }
        .preview-video, .preview-audio { background: #0f172a; }
        .audio-preview { display: grid; gap: 10px; place-items: center; color: #fff; }
        .audio-icon { font-size: 42px; }
        .pdf-preview { min-height: 520px; }
        .text-preview { padding: 14px; font-family: 'SFMono-Regular','Consolas',monospace; white-space: pre-wrap; overflow: auto; }
        .generic-preview { display: grid; place-items: center; color: #94a3b8; font-size: 18px; }
        .file-info-panel {
          background: var(--surface);
          border-radius: var(--radius);
          box-shadow: var(--shadow);
          padding: 18px;
          display: grid;
          gap: 14px;
          height: fit-content;
        }
        .info-grid { display: grid; grid-template-columns: repeat(auto-fit,minmax(160px,1fr)); gap: 10px; }
        .info-item { background: var(--surface-2); border-radius: 12px; padding: 10px 12px; }
        .info-label { display: block; color: var(--muted); font-size: 12px; }
        .info-value { font-weight: 700; word-break: break-word; overflow-wrap: anywhere; }
        .action-buttons { display: flex; gap: 10px; }
        .btn-primary { display: inline-flex; align-items: center; gap: 8px; padding: 12px 14px; border-radius: 12px; background: var(--primary); color: #fff; font-weight: 700; text-decoration: none; box-shadow: 0 10px 20px rgba(103,80,164,0.28); }
        .chip-row { display: flex; gap: 10px; flex-wrap: wrap; }
        .chip {
          display: inline-flex; align-items: center; gap: 6px;
          padding: 10px 12px; border-radius: 999px;
          background: #eef0f7; color: #1f1f1f; font-weight: 700;
          border: 1px solid #e0e3eb; cursor: pointer; text-decoration: none;
          transition: transform 100ms ease, box-shadow 120ms ease;
        }
        .chip:hover { transform: translateY(-1px); box-shadow: 0 10px 20px rgba(31,41,55,0.12); }
        .chip.danger { background: #ffe9e9; color: #b71c1c; border-color: #f5c2c0; }
        .chip.primary { background: rgba(103,80,164,0.12); color: #4b3b8f; border-color: rgba(103,80,164,0.24); }
        @media (max-width: 960px) {
          .viewer-container { grid-template-columns: 1fr; }
          .preview-section { min-height: 320px; }
          .navbar-title { max-width: 70vw; }
        }
    """

    private fun getBrowserStyles(): String = """
        :root {
          --bg: #f5f7fb;
          --surface: #ffffff;
          --surface-2: #f7f8fe;
          --primary: #6750a4;
          --text: #1f1f1f;
          --muted: #5f6368;
          --border: #e7e9f0;
          --shadow: 0 14px 28px rgba(31,41,55,0.1);
          --radius: 16px;
          font-family: 'Inter','Segoe UI',system-ui,-apple-system,sans-serif;
        }
        * { box-sizing: border-box; }
        body { margin: 0; background: var(--bg); color: var(--text); }
        a { color: inherit; text-decoration: none; }
        nav.navbar {
          position: sticky;
          top: 0;
          display: flex;
          align-items: center;
          gap: 14px;
          justify-content: space-between;
          padding: 14px 18px;
          background: rgba(255,255,255,0.94);
          backdrop-filter: blur(12px);
          border-bottom: 1px solid var(--border);
          z-index: 12;
        }
        .navbar-left { display: flex; align-items: center; gap: 10px; }
        .navbar-brand { display: inline-flex; align-items: center; gap: 8px; font-weight: 800; font-size: 16px; padding: 8px 10px; border-radius: 12px; background: #eef0f7; }
        .brand-icon { font-size: 18px; }
        .search-box { display: inline-flex; align-items: center; gap: 8px; background: #eef0f7; border-radius: 14px; padding: 8px 12px; min-width: 220px; }
        .search-input { border: none; background: transparent; outline: none; font-size: 14px; width: 100%; }
        .view-toggle { font-size: 18px; padding: 8px; border-radius: 12px; background: #eef0f7; }
        .status-pill { display: inline-flex; align-items: center; gap: 8px; padding: 8px 10px; border-radius: 999px; background: #e8f5e9; color: #1b5e20; font-weight: 600; }
        .status-dot { width: 10px; height: 10px; border-radius: 50%; background: #4caf50; display: inline-block; }
        .container { max-width: 1080px; margin: 0 auto; padding: 18px; display: grid; gap: 14px; }
        .header { display: flex; flex-direction: column; gap: 6px; }
        .breadcrumbs { display: flex; align-items: center; gap: 6px; color: var(--muted); flex-wrap: wrap; font-size: 13px; }
        .breadcrumbs a { color: var(--primary); font-weight: 600; }
        .toolbar { display: flex; justify-content: flex-end; }
        .view-switch { display: inline-flex; background: #eef0f7; border-radius: 12px; overflow: hidden; }
        .view-switch a { padding: 8px 12px; font-weight: 700; color: var(--muted); }
        .view-switch a.active { background: var(--primary); color: #fff; }
        .file-grid { display: grid; grid-template-columns: repeat(auto-fit,minmax(180px,1fr)); gap: 14px; }
        .file-card { background: var(--surface); border: 1px solid var(--border); border-radius: var(--radius); padding: 14px; box-shadow: var(--shadow); transition: transform 120ms ease, box-shadow 120ms ease; }
        .file-card:hover { transform: translateY(-2px); box-shadow: 0 16px 32px rgba(31,41,55,0.14); }
        .file-icon { font-size: 28px; }
        .thumb { width: 100%; height: 120px; object-fit: cover; border-radius: 12px; background: #eef0f7; display: block; }
        .thumb-inline { width: 42px; height: 42px; margin-right: 8px; vertical-align: middle; border-radius: 8px; object-fit: cover; }
        .file-name { margin-top: 8px; font-weight: 700; font-size: 15px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
        .file-meta { color: var(--muted); font-size: 13px; }
        table.file-table { width: 100%; border-collapse: collapse; background: var(--surface); border: 1px solid var(--border); border-radius: var(--radius); overflow: hidden; box-shadow: var(--shadow); }
        table.file-table th, table.file-table td { padding: 12px 14px; text-align: left; }
        table.file-table th { background: #eef0f7; color: var(--muted); font-weight: 700; font-size: 13px; }
        table.file-table tbody tr { border-bottom: 1px solid var(--border); }
        table.file-table tbody tr:hover { background: #f5f7fb; }
        .empty-state { display: grid; place-items: center; padding: 48px; gap: 10px; background: var(--surface); border-radius: var(--radius); box-shadow: var(--shadow); color: var(--muted); }
        .empty-icon { font-size: 36px; }
        #noResults { display: none; align-items: center; justify-content: center; gap: 10px; padding: 18px; border-radius: 12px; background: #fff3cd; color: #8a6d3b; border: 1px solid #f1e0a3; font-weight: 600; }
        @media (max-width: 900px) {
          nav.navbar { flex-wrap: wrap; gap: 8px; }
          .search-box { width: 100%; }
          .container { padding: 12px; }
          table.file-table th:nth-child(3), table.file-table td:nth-child(3) { display: none; }
        }
        @media (max-width: 600px) {
          .file-grid { grid-template-columns: repeat(auto-fit, minmax(140px, 1fr)); }
          .navbar-right { width: 100%; display: flex; gap: 8px; justify-content: flex-end; }
        }
    """

    private fun getBrowserScripts(): String = """
        function filterFiles() {
          const input = document.getElementById('searchInput');
          const query = (input ? input.value : '').toLowerCase();
          const cards = document.querySelectorAll('.file-card');
          const rows = document.querySelectorAll('.file-table tbody tr');
          let visible = 0;
          cards.forEach(card => {
            const text = card.innerText.toLowerCase();
            const show = text.includes(query);
            card.style.display = show ? '' : 'none';
            if (show) visible++;
          });
          rows.forEach(row => {
            const nameCell = row.querySelector('td');
            const text = nameCell ? nameCell.innerText.toLowerCase() : '';
            const show = text.includes(query);
            row.style.display = show ? '' : 'none';
            if (show) visible++;
          });
          const msg = document.getElementById('noResults');
          if (msg) msg.style.display = visible === 0 ? 'flex' : 'none';
        }
        document.addEventListener('DOMContentLoaded', () => {
          const input = document.getElementById('searchInput');
          if (input) input.addEventListener('keyup', () => filterFiles());
          filterFiles();
        });
    """

    @Suppress("UnusedReceiverParameter")
    private fun BODY.renderModals() {
        // No-op
    }

    private fun isImageExtension(ext: String): Boolean {
        return ext.lowercase() in setOf("jpg", "jpeg", "png", "gif", "webp", "bmp")
    }

    private fun generateThumbnail(file: File, maxSize: Int = 320): ByteArray? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            var sample = 1
            while (opts.outWidth / sample > maxSize || opts.outHeight / sample > maxSize) sample *= 2
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
            val ratio =
                minOf(maxSize.toFloat() / bitmap.width, maxSize.toFloat() / bitmap.height, 1f)
            val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos)
            baos.toByteArray().also {
                if (scaled != bitmap) scaled.recycle()
                bitmap.recycle()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun getViewerScripts(path: String): String {
        val renamePrompt = jsString(str(R.string.server_prompt_rename))
        val renameError = jsString(str(R.string.server_error_rename))
        val deleteConfirm = jsString(str(R.string.server_confirm_delete))
        val deleteError = jsString(str(R.string.server_error_delete))
        return """
        let dropdownMenu;
        let menuBtn;
        function setMenuState(open) {
          if (!dropdownMenu || !menuBtn) return;
          dropdownMenu.classList.toggle('open', open);
          menuBtn.setAttribute('aria-expanded', open ? 'true' : 'false');
        }
        function toggleMenu(event) {
          if (event) event.stopPropagation();
          if (!dropdownMenu) return;
          const isOpen = dropdownMenu.classList.contains('open');
          setMenuState(!isOpen);
        }
        function closeMenu() {
          setMenuState(false);
        }
        document.addEventListener('DOMContentLoaded', () => {
          dropdownMenu = document.getElementById('dropdownMenu');
          menuBtn = document.getElementById('menuBtn');
          document.addEventListener('click', (evt) => {
            if (!dropdownMenu || !menuBtn) return;
            if (!dropdownMenu.contains(evt.target) && !menuBtn.contains(evt.target)) closeMenu();
          });
          document.addEventListener('keydown', (evt) => {
            if (evt.key === 'Escape') closeMenu();
          });
        });
        async function renameFile(currentPath) {
          const newName = prompt('${renamePrompt}\n' + currentPath.split('/').pop());
          if (!newName) return;
          const form = new FormData();
          form.append('path', currentPath);
          form.append('newName', newName);
          const resp = await fetch('/api/rename', { method: 'POST', body: form });
          if (resp.ok) { location.reload(); } else { alert('${renameError}'); }
        }
        async function deleteFile(currentPath) {
          if (!confirm('${deleteConfirm}')) return;
          const form = new FormData();
          form.append('path', currentPath);
          const resp = await fetch('/api/delete', { method: 'POST', body: form });
          if (resp.ok) { window.location.href = '/browse?path=' + encodeURIComponent(currentPath.substring(0, currentPath.lastIndexOf('/'))); }
          else { alert('${deleteError}'); }
        }
    """
    }

    private fun jsString(value: String): String = value
        .replace("\\", "\\\\")
        .replace("'", "\\'")
        .replace("\n", "\\n")
}
