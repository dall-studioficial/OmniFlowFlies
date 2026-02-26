package dall.app.omniflow.core.server

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import dall.app.omniflow.core.R
import dall.app.omniflow.core.filesystem.FileSystemManager
import dall.app.omniflow.core.model.*
import dall.app.omniflow.core.utils.NetworkUtils
import io.ktor.http.*
import io.ktor.http.content.*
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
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
            anyHost(); allowHeader(HttpHeaders.ContentType); 
            allowMethod(HttpMethod.Get); allowMethod(HttpMethod.Post); allowMethod(HttpMethod.Delete)
        }
        install(StatusPages) {
            exception<Throwable> { call, cause ->
                addLog(LogLevel.ERROR, "Error: ${cause.message}")
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to (cause.message ?: "Error interno")))
            }
        }
        routing { configureRoutes() }
    }

    private fun Routing.configureRoutes() {
        get("/") {
            addLog(LogLevel.INFO, "GET /"); call.respondHtml(HttpStatusCode.OK) { renderHomePage() }
        }
        
        get("/api/files") {
            val path = call.request.queryParameters["path"] ?: ""
            call.respond(fileSystemManager.listDirectory(path).items)
        }

        post("/api/upload") {
            val queryPath = call.request.queryParameters["path"] ?: ""
            var currentPath = queryPath
            val results = mutableListOf<FileUploadResult>()
            var filesCount = 0

            try {
                val multipart = call.receiveMultipart()
                multipart.forEachPart { part ->
                    when (part) {
                        is PartData.FormItem -> {
                            if (part.name == "path" && part.value.isNotBlank()) {
                                currentPath = part.value
                            }
                        }
                        is PartData.FileItem -> {
                            val fileName = part.originalFileName ?: "archivo_${System.currentTimeMillis()}"
                            val result = withContext(Dispatchers.IO) {
                                part.streamProvider().use { input ->
                                    fileSystemManager.saveFile(currentPath, fileName, input)
                                }
                            }
                            filesCount++
                            when (result) {
                                is FileSystemManager.SaveResult.Success -> {
                                    addLog(LogLevel.INFO, "✓ Subido: ${result.file.path}")
                                    results.add(FileUploadResult(status = "ok", name = fileName))
                                }
                                is FileSystemManager.SaveResult.Error -> {
                                    addLog(LogLevel.ERROR, "Fallo al subir $fileName: ${result.reason}")
                                    results.add(FileUploadResult(status = "error", name = fileName, reason = result.reason))
                                }
                            }
                        }
                        else -> {}
                    }
                    part.dispose()
                }

                if (filesCount == 0) {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "No se seleccionaron archivos"))
                } else {
                    val allOk = results.all { it.status == "ok" }
                    val status = if (allOk) HttpStatusCode.OK else HttpStatusCode.MultiStatus
                    call.respond(status, UploadApiResponse(success = allOk, results = results))
                }
            } catch (e: Exception) {
                addLog(LogLevel.ERROR, "Error crítico en subida: ${e.message}")
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to (e.message ?: "Error desconocido")))
            }
        }

        get("/download/{path...}") {
            val path = call.parameters.getAll("path")?.joinToString(File.separator) ?: ""
            val file = fileSystemManager.getFile(path)
            if (file != null) {
                call.response.header(
                    HttpHeaders.ContentDisposition,
                    ContentDisposition.Attachment.withParameter(ContentDisposition.Parameters.FileName, file.name).toString()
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
            if (fileInfo != null && !fileInfo.isDirectory) {
                call.respondHtml(HttpStatusCode.OK) { renderFileViewer(fileInfo) }
            } else {
                call.respondRedirect("/browse?path=${path.substringBeforeLast("/", "")}")
            }
        }

        post("/api/rename") {
            val params = call.receiveParameters()
            val path = params["path"] ?: ""
            val newName = params["newName"] ?: ""
            if (path.isBlank() || newName.isBlank()) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Parámetros inválidos"))
                return@post
            }
            val result = fileSystemManager.renameFile(path, newName)
            if (result != null) {
                addLog(LogLevel.INFO, "✓ Renombrado: $path -> $newName")
                call.respond(mapOf("success" to true, "newPath" to result.path))
            } else call.respond(HttpStatusCode.BadRequest, mapOf("error" to "No se pudo renombrar"))
        }

        post("/api/delete") {
            val params = call.receiveParameters()
            val path = params["path"] ?: ""
            if (path.isBlank()) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Ruta inválida"))
                return@post
            }
            val success = fileSystemManager.deleteFile(path)
            if (success) {
                addLog(LogLevel.INFO, "✓ Eliminado: $path")
                call.respond(mapOf("success" to true))
            } else call.respond(HttpStatusCode.BadRequest, mapOf("error" to "No se pudo eliminar"))
        }

        post("/api/createFolder") {
            val params = call.receiveParameters()
            val parentPath = params["parentPath"] ?: ""
            val folderName = params["folderName"] ?: ""
            if (folderName.isBlank()) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Nombre inválido"))
                return@post
            }
            val result = fileSystemManager.createFolder(parentPath, folderName)
            if (result != null) call.respond(mapOf("success" to true, "path" to result.path))
            else call.respond(HttpStatusCode.BadRequest, mapOf("error" to "No se pudo crear la carpeta"))
        }

        get("/api/status") {
            call.respond(mapOf("status" to "running", "device" to deviceType.displayName, "version" to "1.0.0"))
        }

        get("/browse") {
            val path = call.request.queryParameters["path"] ?: ""
            val view = call.request.queryParameters["view"] ?: "grid"
            call.respondHtml(HttpStatusCode.OK) { renderFileBrowser(path, view) }
        }

        get("/thumbnail/{path...}") {
            val path = call.parameters.getAll("path")?.joinToString(File.separator) ?: ""
            val file = fileSystemManager.getFile(path)
            if (file == null || !file.isFile) {
                call.respond(HttpStatusCode.NotFound)
                return@get
            }
            val thumb = generateThumbnail(file)
            if (thumb != null) call.respondBytes(thumb, ContentType.Image.JPEG)
            else call.respond(HttpStatusCode.NotFound)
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
                    span("device-label") { +context.getString(R.string.connected_from) }; span("device-name") { +deviceType.displayName }
                }
                }
                div("features") {
                    div("feature") { span("feature-icon") { +"📁" }; span("feature-text") { +context.getString(R.string.explore_files) } }
                    div("feature") { span("feature-icon") { +"⬇️" }; span("feature-text") { +context.getString(R.string.action_download) } }
                    div("feature") { span("feature-icon") { +"🔒" }; span("feature-text") { +"Seguro" } }
                }
                a(href = "/browse", classes = "btn-primary") { span { +"📁" }; span { +context.getString(R.string.explore_files) } }
                div("footer") { +"OmniFlow Files v1.0.0" }
            }
        }
    }

    private fun HTML.renderFileViewer(fileInfo: FileItem) {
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
            title { +"${fileInfo.name} - OmniFlow" }
            meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
            style(type = "text/css") { unsafe { raw(this@EmbeddedServer.getViewerStyles()) } }
        }
        body {
            nav("navbar") {
                a(href = "/browse?path=$parentPath", classes = "back-btn") { span { +"←" }; span { +context.getString(R.string.action_back) } }
                div("navbar-title") { +fileInfo.name }
                div("navbar-actions") {
                    div("dropdown-wrapper") {
                        button(classes = "action-btn") {
                            id = "menuBtn"; attributes["onclick"] = "toggleMenu(event)"; +"⋮"
                        }
                        div("dropdown-menu") {
                            id = "dropdownMenu"
                            a(href = "/download/${fileInfo.path}", classes = "menu-item") {
                                span("menu-icon") { +"⬇️" }; span { +context.getString(R.string.action_download) }
                            }
                            button(classes = "menu-item") {
                                attributes["onclick"] = "renameFile('${fileInfo.path}')"
                                span("menu-icon") { +"✏️" }; span { +context.getString(R.string.action_rename) }
                            }
                            button(classes = "menu-item menu-item-danger") {
                                attributes["onclick"] = "deleteFile('${fileInfo.path}')"
                                span("menu-icon") { +"🗑️" }; span { +context.getString(R.string.action_delete) }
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
                            attributes["controls"] = "true"; source { src = "/preview/${fileInfo.path}"; type = fileInfo.mimeType ?: "video/mp4" }
                        }
                        isAudio -> div("audio-preview") {
                            div("audio-icon") { +"🎵" }; audio(classes = "preview-audio") {
                            attributes["controls"] = "true"; source { src = "/preview/${fileInfo.path}"; type = fileInfo.mimeType ?: "audio/mpeg" }
                        }
                        }
                        isPdf -> iframe(classes = "preview-pdf") { src = "/preview/${fileInfo.path}" }
                        isText -> div("text-preview") { id = "textContent"; +"Cargando..." }
                        else -> div("generic-preview") { div("file-icon-large") { +getFileIcon(fileInfo) }; p { +"Vista previa no disponible" } }
                    }
                }
                div("file-info-panel") {
                    h3 { +context.getString(R.string.info_title) }
                    div("info-grid") {
                        div("info-item") { span("info-label") { +context.getString(R.string.info_name) }; span("info-value") { +fileInfo.name } }
                        div("info-item") { span("info-label") { +context.getString(R.string.info_size) }; span("info-value") { +fileInfo.formattedSize } }
                        div("info-item") { span("info-label") { +context.getString(R.string.info_type) }; span("info-value") { +(fileInfo.mimeType ?: "Desconocido") } }
                        div("info-item") { span("info-label") { +context.getString(R.string.info_modified) }; span("info-value") { +lastModified } }
                    }
                    a(href = "/download/${fileInfo.path}", classes = "btn-primary") { span { +"⬇️" }; span { +context.getString(R.string.action_download) } }
                }
            }
            if (isText) script { unsafe { raw("fetch('/preview/${fileInfo.path}').then(r => r.text()).then(t => { document.getElementById('textContent').innerText = t; }).catch(e => { document.getElementById('textContent').innerText = 'Error al cargar'; });") } }
            script { unsafe { raw(this@EmbeddedServer.getCommonScripts()) } }
        }
    }

    private fun HTML.renderFileBrowser(path: String, view: String) {
        val files = fileSystemManager.listDirectory(path).items
        val currentDirName = if (path.isEmpty()) "Almacenamiento" else path.split("/").last()
        val parentPath = if (path.contains("/")) path.substringBeforeLast("/") else if (path.isNotEmpty()) "" else null

        head {
            title { +"$currentDirName - OmniFlow" }
            meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
            style(type = "text/css") { unsafe { raw(this@EmbeddedServer.getBrowserStyles()) } }
        }
        body {
            nav("navbar") {
                if (parentPath != null) a(href = "/browse?path=$parentPath", classes = "back-btn") { +"←" }
                else a(href = "/", classes = "back-btn") { +"🏠" }
                div("navbar-title") { +currentDirName }
                div("navbar-actions") {
                    button(classes = "action-icon") { attributes["onclick"] = "triggerUpload('$path')"; +"⬆️" }
                    button(classes = "action-icon") { attributes["onclick"] = "showCreateFolderDialog('$path')"; +"➕" }
                    a(href = "/browse?path=$path&view=${if(view == "grid") "list" else "grid"}", classes = "action-icon") { if(view == "grid") +"≡" else +"▦" }
                }
            }
            input(InputType.file) { id = "uploadInput"; attributes["multiple"] = "true"; attributes["style"] = "display:none"; attributes["onchange"] = "handleUpload()" }
            div("upload-status") { id = "uploadStatus"; +"Listo" }

            div("browser-container ${if(view == "grid") "grid-view" else "list-view"}") {
                if (files.isEmpty()) {
                    div("empty-state") { div("empty-icon") { +"📂" }; p { +"Carpeta vacía" } }
                } else {
                    files.forEach { file ->
                        val itemUrl = if (file.isDirectory) "/browse?path=${file.path}&view=$view" else "/view/${file.path}"
                        div("file-item") {
                            attributes["onclick"] = "window.location.href='$itemUrl'"
                            div("file-icon-wrapper") {
                                if (file.isDirectory) span("file-icon") { +"📁" }
                                else if (isImageExtension(file.extension ?: "")) img(classes = "file-thumb") { src = "/thumbnail/${file.path}"; alt = file.name }
                                else span("file-icon") { +getFileIcon(file) }
                            }
                            div("file-details") {
                                span("file-name") { +file.name }
                                span("file-info") { if (file.isDirectory) +"Carpeta" else +file.formattedSize }
                            }
                        }
                    }
                }
            }
            script { unsafe { raw(this@EmbeddedServer.getBrowserScripts(path)) } }
        }
    }

    private fun addLog(level: LogLevel, message: String) {
        val newLog = ServerLog(timestamp = System.currentTimeMillis(), level = level, message = message)
        _logs.value = (listOf(newLog) + _logs.value).take(100)
    }

    private fun isImageExtension(ext: String): Boolean = listOf("jpg", "jpeg", "png", "gif", "bmp", "webp").contains(ext.lowercase())

    private fun generateThumbnail(file: File): ByteArray? {
        return try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, options)
            options.inSampleSize = calculateInSampleSize(options, 200, 200)
            options.inJustDecodeBounds = false
            val bitmap = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 70, out)
            bitmap.recycle()
            out.toByteArray()
        } catch (e: Exception) { null }
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val (height: Int, width: Int) = options.outHeight to options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2; val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun getDeviceEmoji(): String = when (deviceType) {
        DeviceType.MOBILE -> "📱"; DeviceType.TV -> "📺"; DeviceType.WEAR -> "⌚"; DeviceType.AUTO -> "🚗"
    }

    private fun getFileIcon(file: FileItem): String {
        if (file.isDirectory) return "📁"
        return when {
            file.mimeType?.startsWith("image/") == true -> "🖼️"
            file.mimeType?.startsWith("video/") == true -> "🎬"
            file.mimeType?.startsWith("audio/") == true -> "🎵"
            file.extension?.lowercase() == "pdf" -> "📕"
            file.extension?.lowercase() in listOf("txt", "md") -> "📄"
            else -> "📄"
        }
    }

    private fun getHomePageStyles() = """
        :root { --primary: #6200ee; --bg: #f5f5f7; --card: #ffffff; --text: #1c1c1e; }
        body { background: var(--bg); margin: 0; display: flex; align-items: center; justify-content: center; min-height: 100vh; font-family: sans-serif; }
        .container { background: var(--card); padding: 40px; border-radius: 28px; width: 90%; max-width: 400px; text-align: center; box-shadow: 0 4px 20px rgba(0,0,0,0.08); }
        .logo { font-size: 64px; }
        .device-card { background: #eee; padding: 15px; border-radius: 15px; margin: 20px 0; display: flex; align-items: center; text-align: left; }
        .device-icon { font-size: 30px; margin-right: 15px; }
        .btn-primary { background: var(--primary); color: white; padding: 15px; border-radius: 12px; text-decoration: none; display: block; font-weight: bold; }
        .features { display: flex; justify-content: space-around; margin: 20px 0; font-size: 12px; color: #666; }
    """.trimIndent()

    private fun getViewerStyles() = """
        :root { --primary: #6200ee; --bg: #f5f5f7; --navbar: #fff; }
        body { background: var(--bg); margin: 0; font-family: sans-serif; }
        .navbar { height: 60px; background: var(--navbar); display: flex; align-items: center; padding: 0 15px; box-shadow: 0 1px 5px rgba(0,0,0,0.1); }
        .navbar-title { flex: 1; text-align: center; font-weight: bold; }
        .viewer-container { max-width: 900px; margin: 20px auto; display: grid; grid-template-columns: 1fr 300px; gap: 20px; padding: 0 15px; }
        @media(max-width: 700px){ .viewer-container { grid-template-columns: 1fr; } }
        .preview-section { background: #000; border-radius: 15px; min-height: 300px; display: flex; align-items: center; justify-content: center; overflow: hidden; }
        .preview-image, .preview-video { max-width: 100%; max-height: 70vh; }
        .file-info-panel { background: #fff; padding: 20px; border-radius: 15px; }
        .info-item { margin-bottom: 10px; font-size: 14px; }
        .info-label { color: #888; display: block; font-size: 11px; text-transform: uppercase; }
        .btn-primary { background: var(--primary); color: #fff; text-decoration: none; display: block; text-align: center; padding: 12px; border-radius: 10px; margin-top: 15px; }
        .dropdown-menu { display: none; position: absolute; right: 15px; background: #fff; box-shadow: 0 5px 15px rgba(0,0,0,0.2); border-radius: 8px; padding: 5px; }
        .dropdown-menu.show { display: block; }
        .menu-item { display: block; width: 100%; padding: 10px; border: none; background: none; text-align: left; cursor: pointer; }
    """.trimIndent()

    private fun getBrowserStyles() = """
        :root { --primary: #6200ee; --bg: #f5f5f7; }
        body { background: var(--bg); margin: 0; font-family: sans-serif; }
        .navbar { height: 60px; background: #fff; display: flex; align-items: center; padding: 0 15px; position: sticky; top: 0; z-index: 10; box-shadow: 0 1px 5px rgba(0,0,0,0.05); }
        .navbar-title { flex: 1; font-weight: bold; margin-left: 10px; }
        .action-icon { background: none; border: none; font-size: 20px; padding: 8px; cursor: pointer; text-decoration: none; color: #000; }
        .browser-container { padding: 15px; max-width: 1000px; margin: 0 auto; }
        .grid-view { display: grid; grid-template-columns: repeat(auto-fill, minmax(110px, 1fr)); gap: 15px; }
        .file-item { background: #fff; border-radius: 15px; padding: 15px; text-align: center; cursor: pointer; transition: transform 0.1s; }
        .file-item:active { transform: scale(0.95); }
        .file-icon { font-size: 40px; }
        .file-thumb { width: 50px; height: 50px; object-fit: cover; border-radius: 5px; }
        .file-name { font-size: 12px; margin-top: 8px; display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
        .file-info { font-size: 10px; color: #888; }
        .upload-status { padding: 10px 20px; font-size: 13px; color: #666; }
        .list-view .file-item { display: flex; align-items: center; text-align: left; margin-bottom: 2px; border-radius: 0; }
        .list-view .file-icon-wrapper { margin-right: 15px; width: 40px; }
    """.trimIndent()

    private fun getCommonScripts() = """
        function toggleMenu(e) { e.stopPropagation(); document.getElementById('dropdownMenu').classList.toggle('show'); }
        document.onclick = () => document.getElementById('dropdownMenu')?.classList.remove('show');
        async function deleteFile(p) { if(confirm('Eliminar?')) { let f=new URLSearchParams(); f.append('path',p); let r=await fetch('/api/delete',{method:'POST',body:f}); if(r.ok) location.href='/browse?path='+p.substring(0,p.lastIndexOf('/')); else alert('Error'); } }
    """.trimIndent()

    private fun getBrowserScripts(currentPath: String) = """
        function triggerUpload() { document.getElementById('uploadInput').click(); }
        async function handleUpload() {
            const input = document.getElementById('uploadInput');
            if (!input.files.length) return;
            
            const status = document.getElementById('uploadStatus');
            status.textContent = 'Subiendo ' + input.files.length + ' archivo(s)...';
            status.style.color = 'var(--primary)';
            
            const formData = new FormData();
            formData.append('path', '$currentPath');
            for (let file of input.files) {
                formData.append('files', file);
            }
            
            try {
                const response = await fetch('/api/upload', {
                    method: 'POST',
                    body: formData
                });
                
                const result = await response.json();
                if (response.ok) {
                    status.textContent = '✓ Subida exitosa. Recargando...';
                    status.style.color = 'green';
                    setTimeout(() => location.reload(), 1000);
                } else {
                    const errorMsg = result.error || (result.results && result.results[0] ? result.results[0].reason : 'Error en el servidor');
                    status.textContent = '❌ Error: ' + errorMsg;
                    status.style.color = 'red';
                    alert('Error al subir: ' + errorMsg);
                }
            } catch (e) {
                status.textContent = '❌ Error de red';
                status.style.color = 'red';
                console.error(e);
            }
        }
        async function showCreateFolderDialog(p) {
            const name = prompt('Nombre de carpeta:');
            if(!name) return;
            let f=new URLSearchParams(); f.append('parentPath',p); f.append('folderName',name);
            let r=await fetch('/api/createFolder',{method:'POST',body:f});
            if(r.ok) location.reload(); else alert('Error al crear');
        }
    """.trimIndent()
}
