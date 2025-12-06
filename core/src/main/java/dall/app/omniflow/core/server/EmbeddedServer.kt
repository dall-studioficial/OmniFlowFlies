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

    suspend fun start(port: Int = DEFAULT_PORT) {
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

    suspend fun stop() {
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
            val path = params["path"] ?: "";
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
            val parentPath = params["parentPath"] ?: "";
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
            renderModals(fileInfo.name, fileInfo.path, parentPath, getFileIcon(fileInfo), isText)
        }
    }

    private fun HTML.renderFileBrowser(currentPath: String, viewMode: String) {
        val directory = fileSystemManager.listDirectory(currentPath)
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
                }
            }
            div("breadcrumb-container") {
                div("breadcrumb") {
                    a(
                        href = "/browse",
                        classes = "breadcrumb-item"
                    ) { span { +"🏠" }; span { +"Inicio" } }
                    if (currentPath.isNotEmpty()) {
                        val pathParts = currentPath.split("/").filter { it.isNotEmpty() }
                        var acc = ""
                        for (part in pathParts) {
                            acc =
                                if (acc.isEmpty()) part else "$acc/$part"; span("breadcrumb-separator") { +"›" }; a(
                                href = "/browse?path=$acc&view=$viewMode",
                                classes = "breadcrumb-item"
                            ) { +part }
                        }
                    }
                }
                div("path-info") { span("item-count") { +"${directory.items.size} elementos" } }
            }
            div("main-container") {
                div("stats-bar") {
                    val folders = directory.items.count { it.isDirectory };
                    val files = directory.items.count { !it.isDirectory }
                    div("stat") {
                        span("stat-icon") { +"📁" }; span("stat-value") { +"$folders" }; span(
                        "stat-label"
                    ) { +"Carpetas" }
                    }
                    div("stat") {
                        span("stat-icon") { +"📄" }; span("stat-value") { +"$files" }; span(
                        "stat-label"
                    ) { +"Archivos" }
                    }
                }
                if (directory.items.isEmpty()) {
                    div("empty-state") {
                        div("empty-icon") { +"📭" }; h3 { +"Carpeta vacía" }; p { +"No hay archivos aquí" }
                        if (currentPath.isNotEmpty()) a(
                            href = "/browse?path=${directory.parentPath ?: ""}&view=$viewMode",
                            classes = "btn-secondary"
                        ) { +"← Volver" }
                    }
                } else {
                    div(if (isGridView) "file-grid" else "file-list") {
                        id = "fileContainer"
                        for (item in directory.items.filter { it.isDirectory }
                            .sortedBy { it.name.lowercase() }) {
                            if (isGridView) renderGridItemWithMenu(
                                item,
                                viewMode,
                                currentPath
                            ) else renderListItemWithMenu(item, viewMode, currentPath)
                        }
                        for (item in directory.items.filter { !it.isDirectory }
                            .sortedBy { it.name.lowercase() }) {
                            if (isGridView) renderGridItemWithMenu(
                                item,
                                viewMode,
                                currentPath
                            ) else renderListItemWithMenu(item, viewMode, currentPath)
                        }
                    }
                }
            }
            footer("app-footer") { div("footer-content") { +"OmniFlow Files • ${deviceType.displayName}" } }

            // Modales globales para acciones
            renderBrowserModals(currentPath, viewMode)
        }
    }

    private fun DIV.renderGridItemWithMenu(
        item: dall.app.omniflow.core.model.FileItem,
        viewMode: String,
        currentPath: String
    ) {
        val isImage = item.mimeType?.startsWith("image/") == true
        val href =
            if (item.isDirectory) "/browse?path=${item.path}&view=$viewMode" else "/view/${item.path}"
        val escapedPath = item.path.replace("'", "\\'")
        val escapedName = item.name.replace("'", "\\'")

        div("file-card-wrapper") {
            attributes["data-name"] = item.name
            a(classes = "file-card", href = href) {
                div("card-preview") {
                    if (item.isDirectory) {
                        div("folder-icon") { +"📁" }
                    } else if (isImage) {
                        img(classes = "image-preview") {
                            src = "/preview/${item.path}"; alt = item.name; attributes["loading"] =
                            "lazy"; attributes["onerror"] =
                            "this.style.display='none';this.nextElementSibling.style.display='flex';"
                        }
                        div("fallback-icon") { style = "display:none;"; +getFileIcon(item) }
                    } else {
                        div("file-icon ${getFileColorClass(item)}") { +getFileIcon(item) }
                        if (item.extension != null) span("extension-badge") { +item.extension!!.uppercase() }
                    }
                }
                div("card-info") {
                    span("card-name") { +item.name }; if (!item.isDirectory) span("card-size") { +item.formattedSize } else span(
                    "card-type"
                ) { +"Carpeta" }
                }
            }
            // Botón de menú
            button(classes = "card-menu-btn") {
                attributes["onclick"] =
                    "showItemMenu(event, '${escapedPath}', '${escapedName}', ${item.isDirectory})"
                +"⋮"
            }
        }
    }

    private fun DIV.renderListItemWithMenu(
        item: dall.app.omniflow.core.model.FileItem,
        viewMode: String,
        currentPath: String
    ) {
        val href =
            if (item.isDirectory) "/browse?path=${item.path}&view=$viewMode" else "/view/${item.path}"
        val escapedPath = item.path.replace("'", "\\'")
        val escapedName = item.name.replace("'", "\\'")

        div("file-row") {
            attributes["data-name"] = item.name
            div("row-icon ${getFileColorClass(item)}") { +getFileIcon(item) }
            div("row-info") {
                a(classes = "row-name", href = href) { +item.name }
                span("row-meta") { if (item.isDirectory) +"Carpeta" else +"${item.formattedSize} • ${item.extension?.uppercase() ?: "Archivo"}" }
            }
            div("row-actions") {
                if (!item.isDirectory) {
                    a(href = "/download/${item.path}", classes = "btn-download") { +"⬇️" }
                }
                button(classes = "row-menu-btn") {
                    attributes["onclick"] =
                        "showItemMenu(event, '${escapedPath}', '${escapedName}', ${item.isDirectory})"
                    +"⋮"
                }
            }
        }
    }

    private fun BODY.renderBrowserModals(currentPath: String, viewMode: String) {
        // Menú contextual flotante
        div("context-menu") {
            id = "contextMenu"
            a(classes = "menu-item") {
                id = "ctxOpen"; span("menu-icon") { +"📂" }; span { +"Abrir" }
            }
            a(classes = "menu-item") {
                id = "ctxDownload"; span("menu-icon") { +"⬇️" }; span { +"Descargar" }
            }
            div("menu-divider") {}
            div("menu-item") {
                id = "ctxRename"; span("menu-icon") { +"✏️" }; span { +"Renombrar" }
            }
            div("menu-item menu-item-danger") {
                id = "ctxDelete"; span("menu-icon") { +"🗑️" }; span { +"Eliminar" }
            }
        }
        // Modal Renombrar
        div("modal") {
            id = "renameModal"
            div("modal-backdrop") { attributes["onclick"] = "closeModals()" }
            div("modal-content") {
                div("modal-header") {
                    h3 { +"✏️ Renombrar" }; button(classes = "modal-close") {
                    attributes["onclick"] = "closeModals()"; +"×"
                }
                }
                div("modal-body") {
                    label { +"Nuevo nombre:" }; input(
                    type = InputType.text,
                    classes = "input-field"
                ) { id = "newFileName" }
                }
                div("modal-footer") {
                    button(classes = "btn-secondary") {
                        attributes["onclick"] = "closeModals()"; +"Cancelar"
                    }; button(classes = "btn-primary") {
                    attributes["onclick"] = "doRename()"; +"Renombrar"
                }
                }
            }
        }
        // Modal Eliminar
        div("modal") {
            id = "deleteModal"
            div("modal-backdrop") { attributes["onclick"] = "closeModals()" }
            div("modal-content modal-danger") {
                div("modal-header") {
                    h3 { +"🗑️ Eliminar" }; button(classes = "modal-close") {
                    attributes["onclick"] = "closeModals()"; +"×"
                }
                }
                div("modal-body") {
                    p { +"¿Eliminar este elemento?" }; div("file-to-delete") {
                    id = "deleteItemInfo"
                }; p("warning-text") { +"⚠️ Esta acción no se puede deshacer." }
                }
                div("modal-footer") {
                    button(classes = "btn-secondary") {
                        attributes["onclick"] = "closeModals()"; +"Cancelar"
                    }; button(classes = "btn-danger") {
                    attributes["onclick"] = "doDelete()"; +"Eliminar"
                }
                }
            }
        }
        div("toast") { id = "toast" }

        script { unsafe { raw(getBrowserScript(currentPath, viewMode)) } }
    }

    private fun BODY.renderModals(
        fileName: String,
        filePath: String,
        parentPath: String,
        fileIcon: String,
        isText: Boolean
    ) {
        div("modal") {
            id = "renameModal"
            div("modal-backdrop") { attributes["onclick"] = "closeModals()" }
            div("modal-content") {
                div("modal-header") {
                    h3 { +"✏️ Renombrar" }; button(classes = "modal-close") {
                    attributes["onclick"] = "closeModals()"; +"×"
                }
                }
                div("modal-body") {
                    label { +"Nuevo nombre:" }; input(
                    type = InputType.text,
                    classes = "input-field"
                ) { id = "newFileName"; value = fileName }
                }
                div("modal-footer") {
                    button(classes = "btn-secondary") {
                        attributes["onclick"] = "closeModals()"; +"Cancelar"
                    }; button(classes = "btn-primary") {
                    attributes["onclick"] = "renameFile()"; +"Renombrar"
                }
                }
            }
        }
        div("modal") {
            id = "deleteModal"
            div("modal-backdrop") { attributes["onclick"] = "closeModals()" }
            div("modal-content modal-danger") {
                div("modal-header") {
                    h3 { +"🗑️ Eliminar" }; button(classes = "modal-close") {
                    attributes["onclick"] = "closeModals()"; +"×"
                }
                }
                div("modal-body") {
                    p { +"¿Eliminar este archivo?" }; div("file-to-delete") {
                    span("delete-icon") { +fileIcon }; span(
                    "delete-name"
                ) { +fileName }
                }; p("warning-text") { +"⚠️ Esta acción no se puede deshacer." }
                }
                div("modal-footer") {
                    button(classes = "btn-secondary") {
                        attributes["onclick"] = "closeModals()"; +"Cancelar"
                    }; button(classes = "btn-danger") {
                    attributes["onclick"] = "deleteFile()"; +"Eliminar"
                }
                }
            }
        }
        div("toast") { id = "toast" }
        script { unsafe { raw(getViewerScript(filePath, parentPath, isText)) } }
    }

    private fun getBrowserScript(currentPath: String, viewMode: String): String = """
        let selectedPath = '', selectedName = '', selectedIsDir = false;
        function filterFiles(){const i=document.getElementById('searchInput').value.toLowerCase();document.querySelectorAll('.file-card-wrapper,.file-row').forEach(e=>{e.style.display=e.getAttribute('data-name').toLowerCase().includes(i)?'':'none'});}
        function showItemMenu(e, path, name, isDir) {
            e.preventDefault(); e.stopPropagation();
            selectedPath = path; selectedName = name; selectedIsDir = isDir;
            const menu = document.getElementById('contextMenu');
            const viewMode = '$viewMode';
            document.getElementById('ctxOpen').href = isDir ? '/browse?path=' + path + '&view=' + viewMode : '/view/' + path;
            document.getElementById('ctxDownload').href = '/download/' + path;
            document.getElementById('ctxDownload').style.display = isDir ? 'none' : 'flex';
            document.getElementById('ctxRename').onclick = () => { hideContextMenu(); showRenameModal(); };
            document.getElementById('ctxDelete').onclick = () => { hideContextMenu(); showDeleteModal(); };
            menu.style.display = 'block';
            const rect = e.target.getBoundingClientRect();
            let x = rect.left, y = rect.bottom + 5;
            if (x + 200 > window.innerWidth) x = window.innerWidth - 210;
            if (y + 200 > window.innerHeight) y = rect.top - 160;
            menu.style.left = x + 'px'; menu.style.top = y + 'px';
        }
        function hideContextMenu() { document.getElementById('contextMenu').style.display = 'none'; }
        document.addEventListener('click', (e) => { if (!e.target.closest('.card-menu-btn') && !e.target.closest('.row-menu-btn') && !e.target.closest('#contextMenu')) hideContextMenu(); });
        function showRenameModal() { document.getElementById('newFileName').value = selectedName; document.getElementById('renameModal').classList.add('show'); document.getElementById('newFileName').focus(); document.getElementById('newFileName').select(); }
        function showDeleteModal() { document.getElementById('deleteItemInfo').innerHTML = '<span class="delete-icon">' + (selectedIsDir ? '📁' : '📄') + '</span><span class="delete-name">' + selectedName + '</span>'; document.getElementById('deleteModal').classList.add('show'); }
        function closeModals() { document.querySelectorAll('.modal').forEach(m => m.classList.remove('show')); }
        function showToast(msg, err) { const t = document.getElementById('toast'); t.textContent = msg; t.className = 'toast show' + (err ? ' error' : ''); setTimeout(() => t.classList.remove('show'), 3000); }
        function doRename() {
            const newName = document.getElementById('newFileName').value.trim();
            if (!newName) { showToast('Nombre vacío', true); return; }
            fetch('/api/rename', { method: 'POST', body: new URLSearchParams({ path: selectedPath, newName }) })
                .then(r => r.json()).then(d => { if (d.success) { showToast('✓ Renombrado'); setTimeout(() => location.reload(), 800); } else showToast(d.error || 'Error', true); })
                .catch(() => showToast('Error de conexión', true));
            closeModals();
        }
        function doDelete() {
            fetch('/api/delete', { method: 'POST', body: new URLSearchParams({ path: selectedPath }) })
                .then(r => r.json()).then(d => { if (d.success) { showToast('✓ Eliminado'); setTimeout(() => location.reload(), 800); } else showToast(d.error || 'Error', true); })
                .catch(() => showToast('Error de conexión', true));
            closeModals();
        }
        document.addEventListener('keydown', (e) => { if (e.key === 'Escape') { closeModals(); hideContextMenu(); } if (e.key === 'Enter' && document.getElementById('renameModal').classList.contains('show')) doRename(); });
    """.trimIndent()

    private fun getViewerScript(filePath: String, parentPath: String, isText: Boolean): String = """
        const filePath = '$filePath', parentPath = '$parentPath', isText = $isText;
        if (isText) fetch('/preview/' + filePath).then(r => r.text()).then(t => document.getElementById('textContent').textContent = t).catch(() => document.getElementById('textContent').textContent = 'Error');
        function toggleMenu() { document.getElementById('dropdownMenu').classList.toggle('show'); }
        document.addEventListener('click', (e) => { if (!e.target.closest('#menuBtn') && !e.target.closest('#dropdownMenu')) document.getElementById('dropdownMenu').classList.remove('show'); });
        function showRenameModal() { document.getElementById('dropdownMenu').classList.remove('show'); document.getElementById('renameModal').classList.add('show'); document.getElementById('newFileName').focus(); document.getElementById('newFileName').select(); }
        function showDeleteModal() { document.getElementById('dropdownMenu').classList.remove('show'); document.getElementById('deleteModal').classList.add('show'); }
        function closeModals() { document.querySelectorAll('.modal').forEach(m => m.classList.remove('show')); }
        function showToast(msg, err) { const t = document.getElementById('toast'); t.textContent = msg; t.className = 'toast show' + (err ? ' error' : ''); setTimeout(() => t.classList.remove('show'), 3000); }
        function renameFile() {
            const newName = document.getElementById('newFileName').value.trim();
            if (!newName) { showToast('Nombre vacío', true); return; }
            fetch('/api/rename', { method: 'POST', body: new URLSearchParams({ path: filePath, newName }) })
                .then(r => r.json()).then(d => { if (d.success) { showToast('✓ Renombrado'); setTimeout(() => window.location.href = '/view/' + d.newPath, 1000); } else showToast(d.error || 'Error', true); })
                .catch(() => showToast('Error de conexión', true));
            closeModals();
        }
        function deleteFile() {
            fetch('/api/delete', { method: 'POST', body: new URLSearchParams({ path: filePath }) })
                .then(r => r.json()).then(d => { if (d.success) { showToast('✓ Eliminado'); setTimeout(() => window.location.href = '/browse?path=' + parentPath, 1000); } else showToast(d.error || 'Error', true); })
                .catch(() => showToast('Error de conexión', true));
            closeModals();
        }
        document.addEventListener('keydown', (e) => { if (e.key === 'Escape') closeModals(); if (e.key === 'Enter' && document.getElementById('renameModal').classList.contains('show')) renameFile(); });
    """.trimIndent()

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
            item.extension?.lowercase() in listOf("txt", "log") -> "📄"
            item.extension?.lowercase() in listOf("kt", "java") -> "☕"
            item.extension?.lowercase() == "py" -> "🐍"
            item.extension?.lowercase() in listOf("js", "ts") -> "🟨"
            item.extension?.lowercase() in listOf("html", "htm") -> "🌐"
            item.extension?.lowercase() == "css" -> "🎨"
            item.extension?.lowercase() == "json" -> "📋"
            item.extension?.lowercase() == "xml" -> "📰"
            else -> "📄"
        }
    }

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

    private fun getDeviceEmoji(): String = when (deviceType) {
        DeviceType.MOBILE -> "📱"; DeviceType.TV -> "📺"; DeviceType.WEAR -> "⌚"; DeviceType.AUTO -> "🚗"
    }

    private fun getHomePageStyles(): String =
        """*{box-sizing:border-box;margin:0;padding:0}body{font-family:'Inter',system-ui,sans-serif;background:linear-gradient(135deg,#0f0f1a,#1a1a2e,#16213e);min-height:100vh;display:flex;justify-content:center;align-items:center;color:#fff;padding:20px}.container{text-align:center;max-width:500px;width:100%}.logo-section{margin-bottom:40px}.logo{font-size:80px;margin-bottom:16px;animation:float 3s ease-in-out infinite}@keyframes float{0%,100%{transform:translateY(0)}50%{transform:translateY(-10px)}}h1{font-size:2.8rem;font-weight:700;margin-bottom:8px;background:linear-gradient(135deg,#00d9ff,#00ff88);-webkit-background-clip:text;-webkit-text-fill-color:transparent}.tagline{font-size:1.1rem;opacity:.7}.device-card{display:flex;align-items:center;justify-content:center;gap:16px;padding:20px 30px;background:rgba(255,255,255,.08);border-radius:16px;border:1px solid rgba(255,255,255,.1);margin:30px 0}.device-icon{font-size:40px}.device-info{display:flex;flex-direction:column;text-align:left}.device-label{font-size:.8rem;opacity:.6;text-transform:uppercase;letter-spacing:1px}.device-name{font-size:1.3rem;font-weight:600;color:#00d9ff}.features{display:flex;justify-content:center;gap:24px;margin:30px 0;flex-wrap:wrap}.feature{display:flex;flex-direction:column;align-items:center;gap:8px;padding:16px;background:rgba(255,255,255,.05);border-radius:12px;min-width:80px}.feature-icon{font-size:28px}.feature-text{font-size:.85rem;opacity:.8}.btn-primary{display:inline-flex;align-items:center;gap:12px;padding:18px 40px;background:linear-gradient(135deg,#00d9ff,#00ff88);color:#0f0f1a;text-decoration:none;border-radius:50px;font-weight:600;font-size:1.15rem;transition:all .3s;box-shadow:0 4px 20px rgba(0,217,255,.3)}.btn-primary:hover{transform:translateY(-3px);box-shadow:0 8px 30px rgba(0,217,255,.4)}.footer{margin-top:50px;font-size:.85rem;opacity:.5}""".trimIndent()

    private fun getViewerStyles(): String =
        """*{box-sizing:border-box;margin:0;padding:0}body{font-family:'Inter',system-ui,sans-serif;background:#0f0f1a;color:#fff;min-height:100vh}.navbar{display:flex;align-items:center;justify-content:space-between;padding:16px 24px;background:rgba(26,26,46,.95);border-bottom:1px solid rgba(255,255,255,.1);position:sticky;top:0;z-index:100;backdrop-filter:blur(10px)}.back-btn{display:flex;align-items:center;gap:8px;color:#00d9ff;text-decoration:none;padding:8px 16px;background:rgba(0,217,255,.1);border-radius:8px}.back-btn:hover{background:rgba(0,217,255,.2)}.navbar-title{font-weight:600;max-width:40%;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.action-btn{background:rgba(255,255,255,.1);border:none;color:#fff;font-size:1.5rem;padding:8px 16px;border-radius:8px;cursor:pointer}.action-btn:hover{background:rgba(255,255,255,.2)}.dropdown-menu{position:fixed;top:70px;right:24px;background:#1a1a2e;border-radius:12px;border:1px solid rgba(255,255,255,.1);overflow:hidden;opacity:0;transform:translateY(-10px);pointer-events:none;transition:all .2s;z-index:200;min-width:200px}.dropdown-menu.show{opacity:1;transform:translateY(0);pointer-events:auto}.menu-item{display:flex;align-items:center;gap:12px;padding:14px 20px;cursor:pointer;color:#fff;text-decoration:none}.menu-item:hover{background:rgba(255,255,255,.1)}.menu-item-danger{color:#ff5252}.menu-item-danger:hover{background:rgba(255,82,82,.1)}.menu-icon{font-size:1.2rem}.viewer-container{max-width:1200px;margin:0 auto;padding:24px}.preview-section{background:rgba(255,255,255,.05);border-radius:16px;overflow:hidden;margin-bottom:24px;display:flex;align-items:center;justify-content:center;min-height:300px}.preview-image{max-width:100%;max-height:70vh;object-fit:contain}.preview-video{width:100%;max-height:70vh}.audio-preview{display:flex;flex-direction:column;align-items:center;gap:24px;padding:40px}.audio-icon{font-size:80px}.preview-audio{width:100%;max-width:400px}.pdf-preview{width:100%;height:70vh}.preview-pdf{width:100%;height:100%;border:none}.text-preview{padding:24px;font-family:monospace;font-size:.9rem;white-space:pre-wrap;word-break:break-word;max-height:60vh;overflow:auto;background:#0a0a12;border-radius:8px;margin:16px;width:calc(100% - 32px)}.generic-preview{display:flex;flex-direction:column;align-items:center;gap:16px;padding:60px;opacity:.6}.file-icon-large{font-size:100px}.file-info-panel{background:rgba(255,255,255,.05);border-radius:16px;padding:24px}.file-info-panel h3{margin-bottom:20px}.info-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(200px,1fr));gap:16px;margin-bottom:24px}.info-item{display:flex;flex-direction:column;gap:4px}.info-label{font-size:.8rem;opacity:.6;text-transform:uppercase}.info-value{font-weight:500}.action-buttons{display:flex;gap:12px}.btn-primary{display:inline-flex;align-items:center;gap:8px;padding:14px 28px;background:linear-gradient(135deg,#00d9ff,#00ff88);color:#0f0f1a;text-decoration:none;border-radius:12px;font-weight:600;border:none;cursor:pointer}.btn-primary:hover{transform:translateY(-2px);box-shadow:0 8px 20px rgba(0,217,255,.3)}.modal{position:fixed;inset:0;z-index:1000;display:flex;align-items:center;justify-content:center;opacity:0;pointer-events:none;transition:opacity .2s}.modal.show{opacity:1;pointer-events:auto}.modal-backdrop{position:absolute;inset:0;background:rgba(0,0,0,.7)}.modal-content{position:relative;background:#1a1a2e;border-radius:16px;width:90%;max-width:450px;overflow:hidden;transform:scale(.9);transition:transform .2s}.modal.show .modal-content{transform:scale(1)}.modal-header{display:flex;align-items:center;justify-content:space-between;padding:20px;border-bottom:1px solid rgba(255,255,255,.1)}.modal-close{background:none;border:none;color:#fff;font-size:1.5rem;cursor:pointer;opacity:.6}.modal-close:hover{opacity:1}.modal-body{padding:24px}.modal-body label{display:block;margin-bottom:8px;font-size:.9rem;opacity:.8}.input-field{width:100%;padding:14px;background:rgba(0,0,0,.3);border:1px solid rgba(255,255,255,.1);border-radius:8px;color:#fff;font-size:1rem}.input-field:focus{outline:none;border-color:#00d9ff}.modal-footer{display:flex;justify-content:flex-end;gap:12px;padding:20px;border-top:1px solid rgba(255,255,255,.1)}.btn-secondary{padding:12px 24px;background:rgba(255,255,255,.1);color:#fff;border:none;border-radius:8px;cursor:pointer;font-weight:500}.btn-secondary:hover{background:rgba(255,255,255,.2)}.btn-danger{padding:12px 24px;background:#ff5252;color:#fff;border:none;border-radius:8px;cursor:pointer;font-weight:500}.btn-danger:hover{background:#ff3333}.modal-danger .modal-header{border-color:rgba(255,82,82,.3)}.file-to-delete{display:flex;align-items:center;gap:12px;padding:16px;background:rgba(255,82,82,.1);border-radius:8px;margin:16px 0}.delete-icon{font-size:2rem}.delete-name{font-weight:500}.warning-text{color:#ffaa00;font-size:.9rem}.toast{position:fixed;bottom:24px;left:50%;transform:translateX(-50%) translateY(100px);background:#1a1a2e;padding:16px 24px;border-radius:12px;border:1px solid rgba(0,217,255,.3);transition:transform .3s;z-index:2000}.toast.show{transform:translateX(-50%) translateY(0)}.toast.error{border-color:rgba(255,82,82,.3);color:#ff5252}@media(max-width:768px){.navbar-title{max-width:30%}.info-grid{grid-template-columns:1fr}}""".trimIndent()

    private fun getBrowserStyles(): String =
        """*{box-sizing:border-box;margin:0;padding:0}body{font-family:'Inter',system-ui,sans-serif;background:#0f0f1a;color:#fff;min-height:100vh}.navbar{display:flex;align-items:center;justify-content:space-between;padding:16px 24px;background:rgba(26,26,46,.95);border-bottom:1px solid rgba(255,255,255,.1);position:sticky;top:0;z-index:100;backdrop-filter:blur(10px)}.navbar-brand{display:flex;align-items:center;gap:10px;text-decoration:none;color:#fff}.brand-icon{font-size:28px}.brand-text{font-size:1.3rem;font-weight:700;background:linear-gradient(135deg,#00d9ff,#00ff88);-webkit-background-clip:text;-webkit-text-fill-color:transparent}.search-box{display:flex;align-items:center;background:rgba(255,255,255,.1);border-radius:10px;padding:10px 16px;min-width:300px}.search-icon{margin-right:10px;opacity:.6}.search-input{background:none;border:none;color:#fff;font-size:.95rem;width:100%;outline:none}.search-input::placeholder{color:rgba(255,255,255,.4)}.view-toggle{display:flex;align-items:center;justify-content:center;width:44px;height:44px;background:rgba(255,255,255,.1);border-radius:10px;text-decoration:none;font-size:1.3rem}.view-toggle:hover{background:rgba(255,255,255,.2)}.breadcrumb-container{display:flex;align-items:center;justify-content:space-between;padding:16px 24px;background:rgba(255,255,255,.03);border-bottom:1px solid rgba(255,255,255,.05)}.breadcrumb{display:flex;align-items:center;gap:8px;flex-wrap:wrap}.breadcrumb-item{display:flex;align-items:center;gap:6px;color:#00d9ff;text-decoration:none;padding:6px 12px;background:rgba(0,217,255,.1);border-radius:6px;font-size:.9rem}.breadcrumb-item:hover{background:rgba(0,217,255,.2)}.breadcrumb-separator{color:rgba(255,255,255,.3)}.item-count{font-size:.85rem;opacity:.6;background:rgba(255,255,255,.05);padding:6px 12px;border-radius:6px}.main-container{padding:24px;max-width:1600px;margin:0 auto}.stats-bar{display:flex;gap:16px;margin-bottom:24px}.stat{display:flex;align-items:center;gap:10px;padding:12px 20px;background:rgba(255,255,255,.05);border-radius:12px}.stat-icon{font-size:1.3rem}.stat-value{font-size:1.1rem;font-weight:600;color:#00d9ff}.stat-label{font-size:.85rem;opacity:.6}.file-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(180px,1fr));gap:20px}.file-card-wrapper{position:relative}.file-card{display:flex;flex-direction:column;background:rgba(255,255,255,.05);border-radius:16px;overflow:hidden;text-decoration:none;color:#fff;transition:all .3s;border:1px solid transparent}.file-card:hover{transform:translateY(-4px);background:rgba(255,255,255,.08);border-color:rgba(0,217,255,.3);box-shadow:0 10px 30px rgba(0,0,0,.3)}.card-preview{aspect-ratio:1;display:flex;align-items:center;justify-content:center;background:rgba(0,0,0,.2);position:relative;overflow:hidden}.folder-icon{font-size:64px}.file-icon{font-size:48px}.image-preview{width:100%;height:100%;object-fit:cover}.fallback-icon{display:flex;align-items:center;justify-content:center;width:100%;height:100%;font-size:48px}.extension-badge{position:absolute;bottom:8px;right:8px;padding:4px 8px;background:rgba(0,0,0,.7);border-radius:4px;font-size:.7rem;font-weight:600}.card-info{padding:14px;display:flex;flex-direction:column;gap:4px}.card-name{font-size:.9rem;font-weight:500;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.card-size,.card-type{font-size:.8rem;opacity:.6}.card-menu-btn{position:absolute;top:8px;right:8px;background:rgba(0,0,0,.6);border:none;color:#fff;font-size:1.2rem;padding:6px 10px;border-radius:8px;cursor:pointer;opacity:0;transition:opacity .2s;z-index:10}.file-card-wrapper:hover .card-menu-btn{opacity:1}.card-menu-btn:hover{background:rgba(0,0,0,.8)}.file-list{display:flex;flex-direction:column;gap:8px}.file-row{display:flex;align-items:center;gap:16px;padding:16px 20px;background:rgba(255,255,255,.05);border-radius:12px;transition:all .2s}.file-row:hover{background:rgba(255,255,255,.08)}.row-icon{font-size:32px}.row-info{flex:1;display:flex;flex-direction:column;gap:4px}.row-name{color:#fff;text-decoration:none;font-weight:500}.row-name:hover{color:#00d9ff}.row-meta{font-size:.85rem;opacity:.6}.row-actions{display:flex;gap:8px;align-items:center}.btn-download{padding:8px 12px;background:linear-gradient(135deg,#00d9ff,#00ff88);color:#0f0f1a;text-decoration:none;border-radius:8px;font-size:.85rem;font-weight:500}.btn-download:hover{transform:scale(1.05)}.row-menu-btn{background:rgba(255,255,255,.1);border:none;color:#fff;font-size:1.2rem;padding:8px 12px;border-radius:8px;cursor:pointer}.row-menu-btn:hover{background:rgba(255,255,255,.2)}.context-menu{display:none;position:fixed;background:#1a1a2e;border-radius:12px;border:1px solid rgba(255,255,255,.1);overflow:hidden;z-index:1000;min-width:180px;box-shadow:0 10px 40px rgba(0,0,0,.5)}.menu-item{display:flex;align-items:center;gap:12px;padding:14px 20px;cursor:pointer;color:#fff;text-decoration:none}.menu-item:hover{background:rgba(255,255,255,.1)}.menu-item-danger{color:#ff5252}.menu-item-danger:hover{background:rgba(255,82,82,.1)}.menu-icon{font-size:1.1rem}.menu-divider{height:1px;background:rgba(255,255,255,.1);margin:4px 0}.empty-state{text-align:center;padding:80px 20px}.empty-icon{font-size:80px;margin-bottom:20px;opacity:.5}.empty-state h3{font-size:1.5rem;margin-bottom:10px}.empty-state p{opacity:.6;margin-bottom:30px}.btn-secondary{display:inline-block;padding:12px 24px;background:rgba(255,255,255,.1);color:#fff;text-decoration:none;border-radius:10px}.btn-secondary:hover{background:rgba(255,255,255,.2)}.color-folder{filter:drop-shadow(0 0 10px rgba(255,193,7,.3))}.color-image{filter:drop-shadow(0 0 10px rgba(233,30,99,.3))}.color-video{filter:drop-shadow(0 0 10px rgba(156,39,176,.3))}.color-audio{filter:drop-shadow(0 0 10px rgba(0,150,136,.3))}.color-pdf{filter:drop-shadow(0 0 10px rgba(244,67,54,.3))}.color-archive{filter:drop-shadow(0 0 10px rgba(121,85,72,.3))}.color-apk{filter:drop-shadow(0 0 10px rgba(76,175,80,.3))}.color-doc{filter:drop-shadow(0 0 10px rgba(33,150,243,.3))}.color-excel{filter:drop-shadow(0 0 10px rgba(76,175,80,.3))}.color-code{filter:drop-shadow(0 0 10px rgba(255,152,0,.3))}.app-footer{padding:20px;text-align:center;border-top:1px solid rgba(255,255,255,.05);margin-top:40px}.footer-content{font-size:.85rem;opacity:.5}.modal{position:fixed;inset:0;z-index:1000;display:flex;align-items:center;justify-content:center;opacity:0;pointer-events:none;transition:opacity .2s}.modal.show{opacity:1;pointer-events:auto}.modal-backdrop{position:absolute;inset:0;background:rgba(0,0,0,.7)}.modal-content{position:relative;background:#1a1a2e;border-radius:16px;width:90%;max-width:450px;overflow:hidden;transform:scale(.9);transition:transform .2s}.modal.show .modal-content{transform:scale(1)}.modal-header{display:flex;align-items:center;justify-content:space-between;padding:20px;border-bottom:1px solid rgba(255,255,255,.1)}.modal-close{background:none;border:none;color:#fff;font-size:1.5rem;cursor:pointer;opacity:.6}.modal-close:hover{opacity:1}.modal-body{padding:24px}.modal-body label{display:block;margin-bottom:8px;opacity:.8}.input-field{width:100%;padding:14px;background:rgba(0,0,0,.3);border:1px solid rgba(255,255,255,.1);border-radius:8px;color:#fff;font-size:1rem}.input-field:focus{outline:none;border-color:#00d9ff}.modal-footer{display:flex;justify-content:flex-end;gap:12px;padding:20px;border-top:1px solid rgba(255,255,255,.1)}.btn-secondary{padding:12px 24px;background:rgba(255,255,255,.1);color:#fff;border:none;border-radius:8px;cursor:pointer;font-weight:500}.btn-secondary:hover{background:rgba(255,255,255,.2)}.btn-danger{padding:12px 24px;background:#ff5252;color:#fff;border:none;border-radius:8px;cursor:pointer;font-weight:500}.btn-danger:hover{background:#ff3333}.btn-primary{padding:12px 24px;background:linear-gradient(135deg,#00d9ff,#00ff88);color:#0f0f1a;border:none;border-radius:8px;cursor:pointer;font-weight:500}.modal-danger .modal-header{border-color:rgba(255,82,82,.3)}.file-to-delete{display:flex;align-items:center;gap:12px;padding:16px;background:rgba(255,82,82,.1);border-radius:8px;margin:16px 0}.delete-icon{font-size:2rem}.delete-name{font-weight:500}.warning-text{color:#ffaa00;font-size:.9rem}.toast{position:fixed;bottom:24px;left:50%;transform:translateX(-50%) translateY(100px);background:#1a1a2e;padding:16px 24px;border-radius:12px;border:1px solid rgba(0,217,255,.3);transition:transform .3s;z-index:2000}.toast.show{transform:translateX(-50%) translateY(0)}.toast.error{border-color:rgba(255,82,82,.3);color:#ff5252}@media(max-width:768px){.navbar{flex-wrap:wrap;gap:12px}.navbar-center{order:3;width:100%}.search-box{min-width:100%}.file-grid{grid-template-columns:repeat(auto-fill,minmax(140px,1fr));gap:12px}.breadcrumb-container{flex-direction:column;gap:12px;align-items:flex-start}.stats-bar{flex-wrap:wrap}.card-menu-btn{opacity:1}}""".trimIndent()

    private fun addLog(level: LogLevel, message: String) {
        _logs.value = _logs.value.takeLast(99) + ServerLog(level = level, message = message)
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }
}
