package dall.app.omniflow.core.server

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import dall.app.omniflow.core.R
import dall.app.omniflow.core.filesystem.FileSystemManager
import dall.app.omniflow.core.model.*
import dall.app.omniflow.core.server.utils.ServerHtmlGenerator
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
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Servidor HTTP embebido usando Ktor.
 * Refactorizado para separar la lógica de UI y mejorar la robustez.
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
    private var sessionToken: String = ""

    private val _serverState = MutableStateFlow<ServerState>(ServerState.Stopped)
    val serverState: StateFlow<ServerState> = _serverState.asStateFlow()

    private val _logs = MutableStateFlow<List<ServerLog>>(emptyList())
    val logs: StateFlow<List<ServerLog>> = _logs.asStateFlow()

    /**
     * Inicia el servidor en el puerto especificado.
     */
    fun start(port: Int = DEFAULT_PORT) {
        if (server != null) {
            addLog(LogLevel.WARNING, "El servidor ya está en ejecución")
            return
        }

        _serverState.value = ServerState.Starting
        addLog(LogLevel.INFO, "Iniciando servidor en puerto $port...")

        try {
            val ipAddress = NetworkUtils.getLocalIpAddress(context)
                ?: throw Exception("No se detectó una conexión de red válida")

            sessionToken = generateSessionToken()

            server = embeddedServer(Netty, port = port) {
                configureServer()
            }.start(wait = false).engine

            _serverState.value = ServerState.Running(ipAddress, port, sessionToken)
            addLog(LogLevel.INFO, "✓ Servidor listo en http://$ipAddress:$port (Token: $sessionToken)")
        } catch (e: Exception) {
            _serverState.value = ServerState.Error(e.message ?: "Error desconocido")
            addLog(LogLevel.ERROR, "Error: ${e.message}")
        }
    }

    /**
     * Detiene el servidor.
     */
    fun stop() {
        if (server == null) return

        _serverState.value = ServerState.Stopping
        try {
            server?.stop(500, 1000)
            server = null
            _serverState.value = ServerState.Stopped
            addLog(LogLevel.INFO, "✓ Servidor detenido")
        } catch (e: Exception) {
            _serverState.value = ServerState.Error("Error al detener: ${e.message}")
        }
    }

    fun isRunning(): Boolean = server != null && _serverState.value is ServerState.Running

    private fun Application.configureServer() {
        install(ContentNegotiation) {
            json(Json { prettyPrint = true; isLenient = true; ignoreUnknownKeys = true })
        }
        install(CORS) {
            allowHeader(HttpHeaders.ContentType)
            allowHeader(HttpHeaders.Authorization)
            allowHeader("X-OmniFlow-Token")
            allowMethod(HttpMethod.Get)
            allowMethod(HttpMethod.Post)
            allowMethod(HttpMethod.Delete)
        }
        install(createSessionAuthPlugin())
        install(StatusPages) {
            exception<Throwable> { call, cause ->
                addLog(LogLevel.ERROR, "API Error: ${cause.message}")
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to (cause.message ?: "Error")))
            }
        }
        routing { configureRoutes() }
    }

    private fun Routing.configureRoutes() {
        get("/") {
            call.respondHtml { renderHomePage() }
        }

        get("/browse") {
            val path = call.request.queryParameters["path"] ?: ""
            val view = call.request.queryParameters["view"] ?: "grid"
            call.respondHtml { renderFileBrowser(path, view) }
        }

        get("/view/{path...}") {
            val path = call.parameters.getAll("path")?.joinToString("/") ?: ""
            val fileInfo = fileSystemManager.getFileInfo(path)
            if (fileInfo != null && !fileInfo.isDirectory) {
                call.respondHtml { renderFileViewer(fileInfo) }
            } else {
                call.respondRedirect("/browse?path=${path.substringBeforeLast("/", "")}")
            }
        }

        // --- API ENDPOINTS ---

        get("/api/files") {
            val path = call.request.queryParameters["path"] ?: ""
            call.respond(fileSystemManager.listDirectory(path).items)
        }

        post("/api/upload") {
            handleUpload(call)
        }

        get("/download/{path...}") {
            val path = call.parameters.getAll("path")?.joinToString("/") ?: ""
            val file = fileSystemManager.getFile(path)
            if (file != null) {
                call.response.header(
                    HttpHeaders.ContentDisposition,
                    ContentDisposition.Attachment.withParameter(ContentDisposition.Parameters.FileName, file.name).toString()
                )
                call.respondFile(file)
            } else call.respond(HttpStatusCode.NotFound)
        }

        get("/preview/{path...}") {
            val path = call.parameters.getAll("path")?.joinToString("/") ?: ""
            fileSystemManager.getFile(path)?.let { call.respondFile(it) } ?: call.respond(HttpStatusCode.NotFound)
        }

        get("/thumbnail/{path...}") {
            val path = call.parameters.getAll("path")?.joinToString("/") ?: ""
            val file = fileSystemManager.getFile(path)
            if (file != null && file.isFile) {
                val thumb = generateThumbnail(file)
                if (thumb != null) call.respondBytes(thumb, ContentType.Image.JPEG)
                else call.respond(HttpStatusCode.NotFound)
            } else call.respond(HttpStatusCode.NotFound)
        }

        post("/api/rename") {
            val params = call.receiveParameters()
            val path = params["path"] ?: ""
            val newName = params["newName"] ?: ""
            val result = fileSystemManager.renameFile(path, newName)
            if (result != null) call.respond(mapOf("success" to true))
            else call.respond(HttpStatusCode.BadRequest, "Error")
        }

        post("/api/delete") {
            val path = call.receiveParameters()["path"] ?: ""
            if (fileSystemManager.deleteFile(path)) call.respond(mapOf("success" to true))
            else call.respond(HttpStatusCode.BadRequest, "Error")
        }
    }

    private suspend fun handleUpload(call: ApplicationCall) {
        val queryPath = call.request.queryParameters["path"] ?: ""
        var targetPath = queryPath
        val results = mutableListOf<FileUploadResult>()

        try {
            val multipart = call.receiveMultipart()
            multipart.forEachPart { part ->
                if (part is PartData.FormItem && part.name == "path") {
                    targetPath = part.value
                } else if (part is PartData.FileItem) {
                    val fileName = part.originalFileName ?: "file_${System.currentTimeMillis()}"
                    val saveResult = withContext(Dispatchers.IO) {
                        part.streamProvider().use { fileSystemManager.saveFile(targetPath, fileName, it) }
                    }
                    when (saveResult) {
                        is FileSystemManager.SaveResult.Success -> {
                            results.add(FileUploadResult("ok", fileName))
                            addLog(LogLevel.INFO, "✓ Subido: $fileName")
                        }
                        is FileSystemManager.SaveResult.Error -> {
                            results.add(FileUploadResult("error", fileName, saveResult.reason))
                            addLog(LogLevel.ERROR, "Fallo: $fileName - ${saveResult.reason}")
                        }
                    }
                }
                part.dispose()
            }
            call.respond(UploadApiResponse(success = results.all { it.status == "ok" }, results = results))
        } catch (e: Exception) {
            call.respond(HttpStatusCode.InternalServerError, mapOf("error" to (e.message ?: "Error")))
        }
    }

    // --- HTML RENDERING ---

    private fun HTML.renderHomePage() {
        head {
            title { +context.getString(R.string.app_name) }
            meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
            style { unsafe { raw(ServerHtmlGenerator.getHomePageStyles()) } }
        }
        body {
            div("container") {
                div("logo") { +"🗂️" }
                h1 { +context.getString(R.string.app_name) }
                p("tagline") { +context.getString(R.string.home_tagline) }
                div("device-card") {
                    div("device-icon") { +ServerHtmlGenerator.getDeviceEmoji(deviceType) }
                    div("device-info") {
                        span("device-label") { +context.getString(R.string.connected_from) }
                        span("device-name") { +deviceType.displayName }
                    }
                }
                div("features") {
                    div("feature") { span { +"📁" }; span { +context.getString(R.string.explore_files) } }
                    div("feature") { span { +"⬇️" }; span { +context.getString(R.string.action_download) } }
                }
                a(href = "/browse", classes = "btn-primary") { +"Explorar Archivos" }
                div("footer") { +"OmniFlow Files v1.1.0" }
            }
        }
    }

    private fun HTML.renderFileBrowser(path: String, view: String) {
        val files = fileSystemManager.listDirectory(path).items
        val currentDirName = if (path.isEmpty()) "Almacenamiento" else path.split("/").last()
        val parentPath = if (path.contains("/")) path.substringBeforeLast("/") else if (path.isNotEmpty()) "" else null

        head {
            title { +"$currentDirName - OmniFlow" }
            meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
            style { unsafe { raw(ServerHtmlGenerator.getBrowserStyles()) } }
        }
        body {
            nav("navbar") {
                a(href = if (parentPath != null) "/browse?path=$parentPath" else "/", classes = "back-btn") {
                    if (parentPath != null) +"←" else +"🏠"
                }
                div("navbar-title") { +currentDirName }
                div("navbar-actions") {
                    button(classes = "action-icon") { attributes["onclick"] = "triggerUpload()"; +"⬆️" }
                    a(href = "/browse?path=$path&view=${if(view == "grid") "list" else "grid"}", classes = "action-icon") {
                        if(view == "grid") +"≡" else +"▦"
                    }
                }
            }
            input(InputType.file) { id = "uploadInput"; attributes["multiple"] = "true"; attributes["style"] = "display:none"; attributes["onchange"] = "handleUpload()" }
            div("upload-status") { id = "uploadStatus" }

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
                                else if (isImage(file)) img(classes = "file-thumb") { src = "/thumbnail/${file.path}" }
                                else span("file-icon") { +ServerHtmlGenerator.getFileIcon(file) }
                            }
                            div("file-details") {
                                span("file-name") { +file.name }
                                span("file-info") { if (file.isDirectory) +"Carpeta" else +file.formattedSize }
                            }
                        }
                    }
                }
            }
            script { unsafe { raw(ServerHtmlGenerator.getBrowserScripts(path)) } }
        }
    }

    private fun HTML.renderFileViewer(file: FileItem) {
        val parentPath = file.path.substringBeforeLast("/", "")
        head {
            title { +"${file.name} - OmniFlow" }
            meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
            style { unsafe { raw(ServerHtmlGenerator.getViewerStyles()) } }
        }
        body {
            nav("navbar") {
                a(href = "/browse?path=$parentPath", classes = "back-btn") { +"← Volver" }
                div("navbar-title") { +file.name }
                button(classes = "action-icon") { id = "menuBtn"; attributes["onclick"] = "toggleMenu(event)"; +"⋮" }
                div("dropdown-menu") {
                    id = "dropdownMenu"
                    a(href = "/download/${file.path}", classes = "menu-item") { +"⬇️ Descargar" }
                    button(classes = "menu-item") { attributes["onclick"] = "renameFile('${file.path}')"; +"✏️ Renombrar" }
                    button(classes = "menu-item menu-item-danger") { attributes["onclick"] = "deleteFile('${file.path}')"; +"🗑️ Eliminar" }
                }
            }
            div("viewer-container") {
                div("preview-section") {
                    if (isImage(file)) img(classes = "preview-image") { src = "/preview/${file.path}" }
                    else div("generic-preview") { div("file-icon-large") { +ServerHtmlGenerator.getFileIcon(file) } }
                }
                div("file-info-panel") {
                    h3 { +"Información" }
                    div("info-grid") {
                        infoItem("Nombre", file.name)
                        infoItem("Tamaño", file.formattedSize)
                        infoItem("Tipo", file.mimeType ?: "Desconocido")
                    }
                    a(href = "/download/${file.path}", classes = "btn-primary") { +"Descargar Archivo" }
                }
            }
            script { unsafe { raw(ServerHtmlGenerator.getCommonScripts()) } }
        }
    }

    private fun DIV.infoItem(label: String, value: String) {
        div("info-item") { span("info-label") { +label }; span("info-value") { +value } }
    }

    private fun addLog(level: LogLevel, message: String) {
        val log = ServerLog(System.currentTimeMillis(), level, message)
        _logs.value = (listOf(log) + _logs.value).take(100)
    }

    private fun isImage(file: FileItem) = listOf("jpg", "jpeg", "png", "webp", "gif").contains(file.extension?.lowercase())

    private fun generateSessionToken(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return (1..8).map { chars[random.nextInt(chars.length)] }.joinToString("")
    }

    private fun createSessionAuthPlugin() = createApplicationPlugin(name = "OmniFlowSessionAuth") {
        onCall { call ->
            if (sessionToken.isEmpty()) return@onCall

            val path = call.request.path()
            val queryToken = call.request.queryParameters["token"]?.trim()
            val cookieToken = call.request.cookies["omniflow_token"]?.trim()
            val headerToken = call.request.header("X-OmniFlow-Token")?.trim()
                ?: call.request.header(HttpHeaders.Authorization)?.removePrefix("Bearer ")?.trim()

            val providedToken = queryToken ?: headerToken ?: cookieToken
            if (providedToken == sessionToken) {
                if (queryToken == sessionToken && cookieToken != sessionToken) {
                    call.response.cookies.append(
                        Cookie(
                            name = "omniflow_token",
                            value = sessionToken,
                            path = "/",
                            httpOnly = true,
                            extensions = mapOf("SameSite" to "Lax")
                        )
                    )
                }
                return@onCall
            }

            addLog(LogLevel.WARNING, "Acceso no autorizado bloqueado en $path")
            if (path.startsWith("/api/") || path.startsWith("/download/")) {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Token de sesión inválido o ausente"))
            } else {
                call.respondText(
                    text = """
                        <!DOCTYPE html>
                        <html lang="es">
                        <head>
                            <meta charset="UTF-8">
                            <meta name="viewport" content="width=device-width, initial-scale=1.0">
                            <title>OmniFlow - Acceso Protegido</title>
                            <style>
                                body { font-family: system-ui, sans-serif; background: #0f172a; color: #f8fafc; display: flex; justify-content: center; align-items: center; min-height: 100vh; margin: 0; }
                                .card { background: #1e293b; padding: 2rem; border-radius: 12px; box-shadow: 0 10px 25px rgba(0,0,0,0.4); width: 100%; max-width: 360px; text-align: center; }
                                input { width: 100%; padding: 0.75rem; margin: 1rem 0; border-radius: 8px; border: 1px solid #334155; background: #0f172a; color: #fff; font-size: 1rem; text-align: center; letter-spacing: 2px; text-transform: uppercase; box-sizing: border-box; }
                                button { width: 100%; padding: 0.75rem; border: none; border-radius: 8px; background: #3b82f6; color: #fff; font-size: 1rem; font-weight: 600; cursor: pointer; }
                                button:hover { background: #2563eb; }
                            </style>
                        </head>
                        <body>
                            <div class="card">
                                <h2>OmniFlow Files</h2>
                                <p>Ingresa el token de sesión mostrado en tu dispositivo:</p>
                                <form method="GET" action="/">
                                    <input type="text" name="token" placeholder="TOKEN" required autofocus />
                                    <button type="submit">Acceder</button>
                                </form>
                            </div>
                        </body>
                        </html>
                    """.trimIndent(),
                    contentType = ContentType.Text.Html,
                    status = HttpStatusCode.Unauthorized
                )
            }
        }
    }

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
        val (height, width) = options.outHeight to options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2; val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) inSampleSize *= 2
        }
        return inSampleSize
    }
}
