package dall.app.omniflow.core.model

/** Utilidades de tipo para archivos. */
fun FileItem.isImage(): Boolean {
    val mime = mimeType?.lowercase()
    if (mime?.startsWith("image/") == true) return true
    val ext = extension?.lowercase() ?: return false
    return ext in setOf(
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif"
    )
}
