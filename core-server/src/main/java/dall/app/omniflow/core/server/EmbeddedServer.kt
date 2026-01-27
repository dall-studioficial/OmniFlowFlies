package dall.app.omniflow.core.server

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import dall.app.omniflow.core.R
import dall.app.omniflow.core.filesystem.FileSystemManager
import dall.app.omniflow.core.model.DeviceType
import dall.app.omniflow.core.model.FileItem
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
            addLog(LogLevel.INFO, "GET /"); call.respondHtml(HttpStatusCode.OK) { renderHomePage() }
        }
        get("/api/files") {
            val path = call.request.queryParameters["path"] ?: ""; call.respond(
            fileSystemManager.listDirectory(path).items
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
        get("/thumbnail/{path...}") {
            val path = call.parameters.getAll("path")?.joinToString(File.separator) ?: ""
            val file = fileSystemManager.getFile(path)
            if (file == null || !file.isFile) {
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
            title { +context.getString(R.string.app_name) }
            meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
            style(type = "text/css") { unsafe { raw(this@EmbeddedServer.getHomePageStyles()) } }
        }
        body {
            div("container") {
                div("logo-section") { div("logo") { +"🗂️" }; h1 { +context.getString(R.string.app_name) }; p("tagline") { +context.getString(R.string.home_tagline) } }
                div("device-card") {
                    div("device-icon") { +getDeviceEmoji() }; div("device-info") {
                    span(
                        "device-label"
                    ) { +context.getString(R.string.connected_from) }; span("device-name") { +deviceType.displayName }
                }
                }
                div("features") {
                    div("feature") { span("feature-icon") { +"📁" }; span("feature-text") { +context.getString(R.string.explore_files) } }
                    div("feature") { span("feature-icon") { +"⬇️" }; span("feature-text") { +context.getString(R.string.action_download) } }
                    div("feature") { span("feature-icon") { +"🔒" }; span("feature-text") { +"Secure" } }
                }
                a(
                    href = "/browse",
                    classes = "btn-primary"
                ) { span { +"📁" }; span { +context.getString(R.string.explore_files) } }
                div("footer") { +"OmniFlow Files v1.0.0" }
            }
        }
    }

    private fun HTML.renderFileViewer(fileInfo: FileItem) {
        val isImage = fileInfo.mimeType?.startsWith("image/") == true
        val isVideo = fileInfo.mimeType?.startsWith("video/") == true
        val isAudio = fileInfo.mimeType?.startsWith("audio/") == true
        val isPdf = fileInfo.extension?.lowercase() == "pdf"
        val isText =
            fileInfo.mimeType?.startsWith("text/") == true || fileInfo.extension?.lowercase() in listOf(
                "txt", "json", "xml", "html", "css", "js", "kt", "java", "py", "md", "log", "ini", "conf", "yaml", "yml"
            )
        val parentPath = fileInfo.path.substringBeforeLast("/", "")
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val lastModified = dateFormat.format(Date(fileInfo.lastModified))

        head {
            title { +"${fileInfo.name} - OmniFlow" }
            meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
            style(type = "text/css") { unsafe { raw(this@EmbeddedServer.getViewerStyles()) } }
        }
        body {
            nav("navbar") {
                a(
                    href = "/browse?path=$parentPath",
                    classes = "back-btn"
                ) { span { +"←" }; span { +context.getString(R.string.action_back) } }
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
                            a(
                                href = "/download/${fileInfo.path}",
                                classes = "menu-item"
                            ) {
                                attributes["onclick"] = "closeMenu()"
                                span("menu-icon") { +"⬇️" }; span { +context.getString(R.string.action_download) }
                            }
                            button(classes = "menu-item") {
                                attributes["type"] = "button"
                                attributes["onclick"] =
                                    "closeMenu(); renameFile('${fileInfo.path}')"
                                span("menu-icon") { +"✏️" }; span { +context.getString(R.string.action_rename) }
                            }
                            button(classes = "menu-item menu-item-danger") {
                                attributes["type"] = "button"
                                attributes["onclick"] =
                                    "closeMenu(); deleteFile('${fileInfo.path}')"
                                span("menu-icon") { +"🗑️" }; span { +context.getString(R.string.action_delete) }
                            }
                        }
                    }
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
                    h3 { +context.getString(R.string.info_title) }
                    div("info-grid") {
                        div("info-item") { span("info-label") { +context.getString(R.string.info_name) }; span("info-value") { +fileInfo.name } }
                        div("info-item") { span("info-label") { +context.getString(R.string.info_size) }; span("info-value") { +fileInfo.formattedSize } }
                        div("info-item") {
                            span("info-label") { +context.getString(R.string.info_type) }; span("info-value") {
                            +(fileInfo.mimeType ?: context.getString(R.string.info_unknown))
                        }
                        }
                        div("info-item") { span("info-label") { +context.getString(R.string.info_modified) }; span("info-value") { +lastModified } }
                    }
                    div("action-buttons") {
                        a(
                            href = "/download/${fileInfo.path}",
                            classes = "btn-primary"
                        ) { span { +"⬇️" }; span { +context.getString(R.string.action_download) } }
                    }
                }
            }
            if (isText) {
                script {
                    unsafe {
                        raw(
                            """
                    fetch('/preview/${fileInfo.path}')
                        .then(response => response.text())
                        .then(text => {
                            document.getElementById('textContent').innerText = text;
                        })
                        .catch(err => {
                            document.getElementById('textContent').innerText = 'Error al cargar contenido';
                        });
                    """.trimIndent()
                        )
                    }
                }
            }
            script { unsafe { raw(this@EmbeddedServer.getCommonScripts()) } }
        }
    }

    private fun addLog(level: LogLevel, message: String) {
        val newLog = ServerLog(
            timestamp = System.currentTimeMillis(),
            level = level,
            message = message
        )
        _logs.value = (listOf(newLog) + _logs.value).take(100)
    }

    private fun isImageExtension(ext: String): Boolean {
        return listOf("jpg", "jpeg", "png", "gif", "bmp", "webp").contains(ext.lowercase())
    }

    private fun generateThumbnail(file: File): ByteArray? {
        return try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(file.absolutePath, options)
            val reqWidth = 200
            val reqHeight = 200
            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
            options.inJustDecodeBounds = false
            val bitmap = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 70, out)
            bitmap.recycle()
            out.toByteArray()
        } catch (e: Exception) {
            null
        }
    }

    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val (height: Int, width: Int) = options.outHeight to options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight: Int = height / 2
            val halfWidth: Int = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun getDeviceEmoji(): String = when (deviceType) {
        DeviceType.MOBILE -> "📱"
        DeviceType.TV -> "📺"
        DeviceType.WEAR -> "⌚"
        DeviceType.AUTO -> "🚗"
    }

    private fun getFileIcon(file: FileItem): String {
        if (file.isDirectory) return "📁"
        return when {
            file.mimeType?.startsWith("image/") == true -> "🖼️"
            file.mimeType?.startsWith("video/") == true -> "🎬"
            file.mimeType?.startsWith("audio/") == true -> "🎵"
            file.extension?.lowercase() == "pdf" -> "📕"
            file.extension?.lowercase() in listOf("txt", "md") -> "📄"
            file.extension?.lowercase() in listOf("zip", "rar", "7z") -> "📦"
            else -> "📄"
        }
    }

    private fun getHomePageStyles(): String = """
        :root {
            --primary: #6200ee;
            --primary-light: #f3e5f5;
            --bg: #f5f5f7;
            --card: #ffffff;
            --text: #1c1c1e;
            --text-secondary: #8e8e93;
        }
        * { box-sizing: border-box; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif; }
        body { background-color: var(--bg); margin: 0; display: flex; align-items: center; justify-content: center; min-height: 100vh; color: var(--text); }
        .container { background: var(--card); padding: 40px; border-radius: 28px; box-shadow: 0 10px 30px rgba(0,0,0,0.05); width: 90%; max-width: 400px; text-align: center; }
        .logo-section { margin-bottom: 30px; }
        .logo { font-size: 64px; margin-bottom: 16px; }
        h1 { margin: 0; font-size: 28px; font-weight: 700; }
        .tagline { color: var(--text-secondary); margin-top: 8px; font-size: 14px; }
        .device-card { background: var(--bg); padding: 20px; border-radius: 20px; display: flex; align-items: center; margin-bottom: 30px; text-align: left; }
        .device-icon { font-size: 32px; margin-right: 16px; }
        .device-info { display: flex; flex-direction: column; }
        .device-label { font-size: 12px; color: var(--text-secondary); text-transform: uppercase; letter-spacing: 0.5px; }
        .device-name { font-size: 18px; font-weight: 600; }
        .features { display: flex; justify-content: space-around; margin-bottom: 35px; }
        .feature { display: flex; flex-direction: column; gap: 8px; }
        .feature-icon { font-size: 24px; }
        .feature-text { font-size: 12px; color: var(--text-secondary); font-weight: 500; }
        .btn-primary { background: var(--primary); color: white; border: none; padding: 16px 32px; border-radius: 16px; font-size: 16px; font-weight: 600; text-decoration: none; display: flex; align-items: center; justify-content: center; gap: 10px; transition: transform 0.2s, background 0.2s; }
        .btn-primary:hover { background: #5200c9; transform: translateY(-2px); }
        .btn-primary:active { transform: translateY(0); }
        .footer { margin-top: 30px; font-size: 12px; color: var(--text-secondary); }
    """.trimIndent()

    private fun getViewerStyles(): String = """
        :root {
            --primary: #6200ee;
            --bg: #f5f5f7;
            --navbar: #ffffff;
            --text: #1c1c1e;
        }
        * { box-sizing: border-box; font-family: -apple-system, sans-serif; }
        body { background-color: var(--bg); margin: 0; color: var(--text); }
        .navbar { height: 64px; background: var(--navbar); display: flex; align-items: center; padding: 0 16px; position: sticky; top: 0; z-index: 100; box-shadow: 0 1px 10px rgba(0,0,0,0.05); }
        .back-btn { text-decoration: none; color: var(--text); display: flex; align-items: center; gap: 8px; font-weight: 500; }
        .navbar-title { flex: 1; text-align: center; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; margin: 0 16px; }
        .action-btn { background: none; border: none; font-size: 24px; cursor: pointer; padding: 8px; }
        .viewer-container { max-width: 1000px; margin: 20px auto; padding: 0 16px; display: grid; grid-template-columns: 1fr 300px; gap: 20px; }
        @media (max-width: 800px) { .viewer-container { grid-template-columns: 1fr; } }
        .preview-section { background: #000; border-radius: 20px; overflow: hidden; display: flex; align-items: center; justify-content: center; min-height: 400px; }
        .preview-image { max-width: 100%; max-height: 80vh; object-fit: contain; }
        .preview-video { width: 100%; max-height: 80vh; }
        .text-preview { width: 100%; background: #fff; color: #333; padding: 20px; font-family: monospace; white-space: pre-wrap; height: 600px; overflow-y: auto; text-align: left; }
        .file-info-panel { background: #fff; padding: 24px; border-radius: 20px; height: fit-content; }
        .info-grid { display: flex; flex-direction: column; gap: 16px; margin-bottom: 24px; }
        .info-item { display: flex; flex-direction: column; gap: 4px; }
        .info-label { font-size: 12px; color: #8e8e93; text-transform: uppercase; }
        .info-value { font-size: 15px; font-weight: 500; word-break: break-all; }
        .btn-primary { background: var(--primary); color: white; text-decoration: none; padding: 14px; border-radius: 12px; display: flex; align-items: center; justify-content: center; gap: 8px; font-weight: 600; width: 100%; }
        .dropdown-wrapper { position: relative; display: inline-block; }
        .dropdown-menu { display: none; position: absolute; right: 0; top: 100%; background: white; min-width: 180px; box-shadow: 0 8px 24px rgba(0,0,0,0.12); border-radius: 12px; padding: 8px; z-index: 1000; }
        .dropdown-menu.show { display: block; }
        .menu-item { display: flex; align-items: center; gap: 12px; padding: 10px 12px; text-decoration: none; color: var(--text); border-radius: 8px; transition: background 0.2s; border: none; width: 100%; text-align: left; background: none; cursor: pointer; font-size: 15px; }
        .menu-item:hover { background: #f2f2f7; }
        .menu-item-danger { color: #ff3b30; }
        .menu-item-danger:hover { background: #fff1f0; }
    """.trimIndent()

    private fun getCommonScripts(): String = """
        function toggleMenu(event) {
            event.stopPropagation();
            const menu = document.getElementById('dropdownMenu');
            menu.classList.toggle('show');
        }
        function closeMenu() {
            const menu = document.getElementById('dropdownMenu');
            if (menu) menu.classList.remove('show');
        }
        document.addEventListener('click', closeMenu);
        
        async function deleteFile(path) {
            if (!confirm('¿Estás seguro de eliminar este archivo?')) return;
            const formData = new URLSearchParams();
            formData.append('path', path);
            const res = await fetch('/api/delete', { method: 'POST', body: formData });
            if (res.ok) {
                const parent = path.substring(0, path.lastIndexOf('/'));
                window.location.href = '/browse?path=' + parent;
            } else alert('Error al eliminar');
        }
        
        async function renameFile(path) {
            const oldName = path.split('/').pop();
            const newName = prompt('Nuevo nombre:', oldName);
            if (!newName || newName === oldName) return;
            const formData = new URLSearchParams();
            formData.append('path', path);
            formData.append('newName', newName);
            const res = await fetch('/api/rename', { method: 'POST', body: formData });
            if (res.ok) {
                const json = await res.json();
                window.location.href = '/view/' + json.newPath;
            } else alert('Error al renombrar');
        }
    """.trimIndent()

    private fun HTML.renderFileBrowser(path: String, view: String) {
        val files: List<FileItem> = fileSystemManager.listDirectory(path).items
        val currentDirName = if (path.isEmpty()) "Almacenamiento" else path.split("/").last()
        val parentPath = if (path.contains("/")) path.substringBeforeLast("/") else if (path.isNotEmpty()) "" else null

        head {
            title { +"$currentDirName - OmniFlow" }
            meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
            style(type = "text/css") { unsafe { raw(this@EmbeddedServer.getBrowserStyles()) } }
        }
        body {
            nav("navbar") {
                if (parentPath != null) {
                    a(href = "/browse?path=$parentPath", classes = "back-btn") { +"←" }
                } else {
                    a(href = "/", classes = "back-btn") { +"🏠" }
                }
                div("navbar-title") { +currentDirName }
                div("navbar-actions") {
                    button(classes = "action-icon") { 
                        attributes["onclick"] = "showCreateFolderDialog('$path')"
                        +"➕" 
                    }
                    a(href = "/browse?path=$path&view=${if(view == "grid") "list" else "grid"}", classes = "action-icon") {
                        if(view == "grid") +"≡" else +"▦"
                    }
                }
            }
            
            div("browser-container ${if(view == "grid") "grid-view" else "list-view"}") {
                if (files.isEmpty()) {
                    div("empty-state") {
                        div("empty-icon") { +"📂" }
                        p { +"Carpeta vacía" }
                    }
                } else {
                    files.forEach { file: FileItem ->
                        val itemUrl = if (file.isDirectory) "/browse?path=${file.path}&view=$view" else "/view/${file.path}"
                        div("file-item") {
                            attributes["onclick"] = "window.location.href='$itemUrl'"
                            div("file-icon-wrapper") {
                                if (file.isDirectory) {
                                    span("file-icon") { +"📁" }
                                } else if (isImageExtension(file.extension ?: "")) {
                                    img(classes = "file-thumb") { src = "/thumbnail/${file.path}"; alt = file.name }
                                } else {
                                    span("file-icon") { +getFileIcon(file) }
                                }
                            }
                            div("file-details") {
                                span("file-name") { +file.name }
                                if (!file.isDirectory) {
                                    span("file-info") { +file.formattedSize }
                                } else {
                                    span("file-info") { +"Carpeta" }
                                }
                            }
                        }
                    }
                }
            }
            script { unsafe { raw(this@EmbeddedServer.getBrowserScripts()) } }
        }
    }

    private fun getBrowserStyles(): String = """
        :root { --primary: #6200ee; --bg: #f5f5f7; --navbar: #ffffff; --text: #1c1c1e; }
        * { box-sizing: border-box; font-family: -apple-system, sans-serif; }
        body { background-color: var(--bg); margin: 0; color: var(--text); }
        .navbar { height: 64px; background: var(--navbar); display: flex; align-items: center; padding: 0 16px; position: sticky; top: 0; z-index: 100; box-shadow: 0 1px 10px rgba(0,0,0,0.05); }
        .back-btn { text-decoration: none; color: var(--text); font-size: 20px; padding: 8px; }
        .navbar-title { flex: 1; font-weight: 600; margin-left: 10px; font-size: 18px; }
        .navbar-actions { display: flex; gap: 8px; }
        .action-icon { background: none; border: none; font-size: 20px; cursor: pointer; padding: 8px; text-decoration: none; color: var(--text); }
        .browser-container { padding: 16px; max-width: 1200px; margin: 0 auto; }
        
        /* Grid View */
        .grid-view { display: grid; grid-template-columns: repeat(auto-fill, minmax(100px, 1fr)); gap: 12px; }
        .grid-view .file-item { display: flex; flex-direction: column; align-items: center; text-align: center; padding: 12px; background: white; border-radius: 16px; transition: transform 0.1s; cursor: pointer; }
        .grid-view .file-item:active { transform: scale(0.95); background: #f2f2f7; }
        .grid-view .file-icon-wrapper { width: 50px; height: 50px; display: flex; align-items: center; justify-content: center; margin-bottom: 8px; }
        .grid-view .file-icon { font-size: 40px; }
        .grid-view .file-thumb { width: 48px; height: 48px; object-fit: cover; border-radius: 8px; }
        .grid-view .file-name { font-size: 12px; font-weight: 500; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; word-break: break-all; width: 100%; }
        .grid-view .file-info { display: none; }
        
        /* List View */
        .list-view { display: flex; flex-direction: column; gap: 1px; background: #e5e5ea; border-radius: 16px; overflow: hidden; }
        .list-view .file-item { display: flex; align-items: center; padding: 12px 16px; background: white; cursor: pointer; }
        .list-view .file-item:active { background: #f2f2f7; }
        .list-view .file-icon-wrapper { width: 40px; height: 40px; display: flex; align-items: center; justify-content: center; margin-right: 16px; }
        .list-view .file-icon { font-size: 28px; }
        .list-view .file-thumb { width: 36px; height: 36px; object-fit: cover; border-radius: 6px; }
        .list-view .file-details { display: flex; flex-direction: column; }
        .list-view .file-name { font-size: 16px; font-weight: 500; }
        .list-view .file-info { font-size: 13px; color: #8e8e93; }
        
        .empty-state { text-align: center; padding: 60px 20px; color: #8e8e93; }
        .empty-icon { font-size: 64px; margin-bottom: 16px; opacity: 0.5; }
    """.trimIndent()

    private fun getBrowserScripts(): String = """
        async function showCreateFolderDialog(parentPath) {
            const name = prompt('Nombre de la nueva carpeta:');
            if (!name) return;
            const formData = new URLSearchParams();
            formData.append('parentPath', parentPath);
            formData.append('folderName', name);
            const res = await fetch('/api/createFolder', { method: 'POST', body: formData });
            if (res.ok) {
                window.location.reload();
            } else alert('Error al crear carpeta');
        }
    """.trimIndent()
}
