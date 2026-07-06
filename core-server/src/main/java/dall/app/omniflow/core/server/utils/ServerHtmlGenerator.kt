package dall.app.omniflow.core.server.utils

import dall.app.omniflow.core.model.DeviceType
import dall.app.omniflow.core.model.FileItem

/**
 * Generador de código HTML, CSS y JS para la interfaz web del servidor.
 */
object ServerHtmlGenerator {

    fun getHomePageStyles() = """
        :root { --primary: #6200ee; --bg: #f5f5f7; --card: #ffffff; --text: #1c1c1e; }
        body { background: var(--bg); margin: 0; display: flex; align-items: center; justify-content: center; min-height: 100vh; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; }
        .container { background: var(--card); padding: 40px; border-radius: 28px; width: 90%; max-width: 400px; text-align: center; box-shadow: 0 4px 20px rgba(0,0,0,0.08); }
        .logo { font-size: 64px; margin-bottom: 10px; }
        .tagline { color: #666; margin-bottom: 30px; }
        .device-card { background: #f0f0f2; padding: 15px; border-radius: 18px; margin: 20px 0; display: flex; align-items: center; text-align: left; }
        .device-icon { font-size: 30px; margin-right: 15px; }
        .device-label { color: #888; display: block; font-size: 11px; text-transform: uppercase; letter-spacing: 0.5px; }
        .device-name { font-weight: 600; color: var(--text); }
        .btn-primary { background: var(--primary); color: white; padding: 16px; border-radius: 14px; text-decoration: none; display: flex; align-items: center; justify-content: center; font-weight: 600; gap: 10px; transition: transform 0.2s; }
        .btn-primary:active { transform: scale(0.98); }
        .features { display: flex; justify-content: space-around; margin: 25px 0; font-size: 12px; color: #666; }
        .feature { display: flex; flex-direction: column; align-items: center; gap: 5px; }
        .footer { margin-top: 30px; font-size: 11px; color: #aaa; }
    """.trimIndent()

    fun getViewerStyles() = """
        :root { --primary: #6200ee; --bg: #f5f5f7; --navbar: #ffffff; }
        body { background: var(--bg); margin: 0; font-family: -apple-system, sans-serif; }
        .navbar { height: 64px; background: var(--navbar); display: flex; align-items: center; padding: 0 20px; box-shadow: 0 1px 5px rgba(0,0,0,0.05); position: sticky; top: 0; z-index: 100; }
        .back-btn { text-decoration: none; color: var(--text); display: flex; align-items: center; gap: 8px; font-weight: 500; }
        .navbar-title { flex: 1; text-align: center; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; padding: 0 15px; }
        .viewer-container { max-width: 1000px; margin: 24px auto; display: grid; grid-template-columns: 1fr 320px; gap: 24px; padding: 0 20px; }
        @media(max-width: 850px){ .viewer-container { grid-template-columns: 1fr; } }
        .preview-section { background: #000; border-radius: 20px; min-height: 400px; display: flex; align-items: center; justify-content: center; overflow: hidden; box-shadow: 0 10px 30px rgba(0,0,0,0.1); }
        .preview-image, .preview-video { max-width: 100%; max-height: 80vh; }
        .file-info-panel { background: #fff; padding: 24px; border-radius: 20px; box-shadow: 0 4px 15px rgba(0,0,0,0.05); align-self: start; }
        .info-grid { margin: 20px 0; }
        .info-item { margin-bottom: 16px; }
        .info-label { color: #888; display: block; font-size: 10px; text-transform: uppercase; letter-spacing: 1px; margin-bottom: 4px; }
        .info-value { font-weight: 500; word-break: break-all; }
        .btn-primary { background: var(--primary); color: #fff; text-decoration: none; display: flex; align-items: center; justify-content: center; gap: 10px; padding: 14px; border-radius: 12px; font-weight: 600; margin-top: 20px; }
        .dropdown-menu { display: none; position: absolute; right: 20px; top: 60px; background: #fff; box-shadow: 0 8px 24px rgba(0,0,0,0.15); border-radius: 14px; padding: 8px; min-width: 180px; }
        .dropdown-menu.show { display: block; }
        .menu-item { display: flex; align-items: center; gap: 12px; width: 100%; padding: 12px; border: none; background: none; text-align: left; cursor: pointer; border-radius: 8px; color: #333; text-decoration: none; }
        .menu-item:hover { background: #f5f5f7; }
        .menu-item-danger { color: #ff3b30; }
        .text-preview { background: #fff; width: 100%; padding: 20px; font-family: monospace; white-space: pre-wrap; overflow-x: auto; max-height: 70vh; }
    """.trimIndent()

    fun getBrowserStyles() = """
        :root { --primary: #6200ee; --bg: #f5f5f7; }
        body { background: var(--bg); margin: 0; font-family: -apple-system, sans-serif; }
        .navbar { height: 64px; background: #fff; display: flex; align-items: center; padding: 0 20px; position: sticky; top: 0; z-index: 100; box-shadow: 0 1px 5px rgba(0,0,0,0.05); }
        .navbar-title { flex: 1; font-weight: 600; margin-left: 15px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
        .action-icon { background: none; border: none; font-size: 22px; padding: 10px; cursor: pointer; text-decoration: none; color: #333; border-radius: 50%; display: flex; align-items: center; justify-content: center; }
        .action-icon:hover { background: #f0f0f2; }
        .browser-container { padding: 20px; max-width: 1200px; margin: 0 auto; }
        .grid-view { display: grid; grid-template-columns: repeat(auto-fill, minmax(130px, 1fr)); gap: 20px; }
        .file-item { background: #fff; border-radius: 20px; padding: 16px; text-align: center; cursor: pointer; transition: transform 0.2s, box-shadow 0.2s; box-shadow: 0 2px 8px rgba(0,0,0,0.04); }
        .file-item:hover { transform: translateY(-4px); box-shadow: 0 8px 20px rgba(0,0,0,0.08); }
        .file-icon { font-size: 48px; }
        .file-thumb { width: 64px; height: 64px; object-fit: cover; border-radius: 12px; }
        .file-name { font-size: 13px; font-weight: 500; margin-top: 10px; display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
        .file-info { font-size: 11px; color: #888; margin-top: 2px; display: block; }
        .upload-status { position: fixed; bottom: 20px; left: 50%; transform: translateX(-50%); background: #fff; padding: 12px 24px; border-radius: 30px; box-shadow: 0 4px 15px rgba(0,0,0,0.15); font-size: 14px; display: none; z-index: 1000; }
        .list-view .file-item { display: flex; align-items: center; text-align: left; margin-bottom: 8px; border-radius: 12px; }
        .list-view .file-icon-wrapper { margin-right: 20px; width: 48px; height: 48px; display: flex; align-items: center; justify-content: center; }
        .list-view .file-name { margin-top: 0; font-size: 15px; }
    """.trimIndent()

    fun getCommonScripts() = """
        function toggleMenu(e) { e.stopPropagation(); document.getElementById('dropdownMenu').classList.toggle('show'); }
        document.onclick = () => document.getElementById('dropdownMenu')?.classList.remove('show');
        async function deleteFile(p) { 
            if(confirm('¿Seguro que quieres eliminar este archivo?')) { 
                let f=new URLSearchParams(); f.append('path',p); 
                let r=await fetch('/api/delete',{method:'POST',body:f}); 
                if(r.ok) location.href='/browse?path='+p.substring(0,p.lastIndexOf('/')); 
                else alert('Error al eliminar'); 
            } 
        }
        async fun renameFile(p) {
            const oldName = p.split('/').pop();
            const newName = prompt('Nuevo nombre:', oldName);
            if(!newName || newName === oldName) return;
            let f=new URLSearchParams(); f.append('path',p); f.append('newName',newName);
            let r=await fetch('/api/rename',{method:'POST',body:f});
            if(r.ok) location.reload(); else alert('Error al renombrar');
        }
    """.trimIndent()

    fun getBrowserScripts(currentPath: String) = """
        function triggerUpload() { document.getElementById('uploadInput').click(); }
        async function handleUpload() {
            const input = document.getElementById('uploadInput');
            if (!input.files.length) return;
            
            const status = document.getElementById('uploadStatus');
            status.style.display = 'block';
            status.textContent = 'Subiendo ' + input.files.length + ' archivo(s)...';
            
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
                    status.textContent = '✓ Subida completada';
                    setTimeout(() => location.reload(), 1000);
                } else {
                    status.textContent = '❌ Error: ' + (result.error || 'Fallo en subida');
                    setTimeout(() => status.style.display = 'none', 3000);
                }
            } catch (e) {
                status.textContent = '❌ Error de red';
                setTimeout(() => status.style.display = 'none', 3000);
            }
        }
        async function showCreateFolderDialog(p) {
            const name = prompt('Nombre de la nueva carpeta:');
            if(!name) return;
            let f=new URLSearchParams(); f.append('parentPath',p); f.append('folderName',name);
            let r=await fetch('/api/createFolder',{method:'POST',body:f});
            if(r.ok) location.reload(); else alert('Error al crear carpeta');
        }
    """.trimIndent()

    fun getDeviceEmoji(deviceType: DeviceType): String = when (deviceType) {
        DeviceType.MOBILE -> "📱"
        DeviceType.TV -> "📺"
        DeviceType.WEAR -> "⌚"
        DeviceType.AUTO -> "🚗"
    }

    fun getFileIcon(file: FileItem): String {
        if (file.isDirectory) return "📁"
        return when {
            file.mimeType?.startsWith("image/") == true -> "🖼️"
            file.mimeType?.startsWith("video/") == true -> "🎬"
            file.mimeType?.startsWith("audio/") == true -> "🎵"
            file.extension?.lowercase() == "pdf" -> "📕"
            file.extension?.lowercase() in listOf("txt", "md", "json", "xml") -> "📄"
            file.extension?.lowercase() in listOf("zip", "rar", "7z") -> "📦"
            file.extension?.lowercase() == "apk" -> "🤖"
            else -> "📄"
        }
    }
}
