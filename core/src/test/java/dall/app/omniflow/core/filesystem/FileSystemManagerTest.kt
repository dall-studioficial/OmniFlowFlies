package dall.app.omniflow.core.filesystem

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dall.app.omniflow.core.filesystem.FileSystemManager.SaveResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream

@RunWith(RobolectricTestRunner::class)
class FileSystemManagerTest {

    private lateinit var fileSystemManager: FileSystemManager

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        fileSystemManager = FileSystemManager(context)
    }

    @Test
    fun `getFile blocks path traversal attempts`() {
        val traversalResult = fileSystemManager.getFile("../../etc/passwd")
        assertNull("Path traversal outside root must return null", traversalResult)
    }

    @Test
    fun `listDirectory blocks path traversal attempts`() {
        val response = fileSystemManager.listDirectory("../../")
        assertTrue("Path traversal in listDirectory must return empty items", response.items.isEmpty())
    }

    @Test
    fun `createFolder and deleteFile work inside root`() {
        val folderName = "omniflow_test_folder_${System.currentTimeMillis()}"
        val created = fileSystemManager.createFolder("", folderName)
        assertNotNull("Folder should be created", created)
        assertTrue("Created item should be a directory", created!!.isDirectory)

        val deleted = fileSystemManager.deleteFile(folderName)
        assertTrue("Created folder should be deleted", deleted)
        assertNull("Deleted folder should no longer exist", fileSystemManager.getFile(folderName))
    }

    @Test
    fun `saveFile handles name collisions when overwrite is false`() {
        val fileName = "test_collision_${System.currentTimeMillis()}.txt"
        val firstSave = fileSystemManager.saveFile(
            parentPath = "",
            originalName = fileName,
            inputStream = ByteArrayInputStream("first".toByteArray()),
            overwrite = false
        )
        assertTrue(firstSave is SaveResult.Success)

        val secondSave = fileSystemManager.saveFile(
            parentPath = "",
            originalName = fileName,
            inputStream = ByteArrayInputStream("second".toByteArray()),
            overwrite = false
        )
        assertTrue(secondSave is SaveResult.Success)
        val secondName = (secondSave as SaveResult.Success).file.name
        assertFalse("Second file should be renamed on collision", secondName == fileName)

        // Cleanup
        fileSystemManager.deleteFile(fileName)
        fileSystemManager.deleteFile(secondName)
    }

    @Test
    fun `renameFile updates file name`() {
        val originalName = "rename_src_${System.currentTimeMillis()}.txt"
        val newName = "rename_dst_${System.currentTimeMillis()}.txt"
        fileSystemManager.saveFile(
            parentPath = "",
            originalName = originalName,
            inputStream = ByteArrayInputStream("data".toByteArray()),
            overwrite = true
        )

        val renamed = fileSystemManager.renameFile(originalName, newName)
        assertNotNull(renamed)
        assertEquals(newName, renamed!!.name)

        // Cleanup
        fileSystemManager.deleteFile(newName)
    }
}
