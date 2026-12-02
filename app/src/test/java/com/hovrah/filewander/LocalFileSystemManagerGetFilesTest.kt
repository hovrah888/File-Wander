package com.hovrah.filewander

import com.hovrah.filewander.data.filesystem.GetFilesResult
import com.hovrah.filewander.data.filesystem.LocalFileSystemManager
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LocalFileSystemManagerGetFilesTest {

    // подключение тестовой папки на JVM
    @get:Rule
    val tempFolder = TemporaryFolder()

    private val manager = LocalFileSystemManager(UnconfinedTestDispatcher())

    // при попытке получить содержимое файла как содержимое папки - возникает ошибка NotADirectory
    @Test
    fun `getFiles on a file returns NotADirectory`() = runTest {
        val file = tempFolder.newFile("a.txt")

        val result = manager.getFiles(file)
        assertEquals(GetFilesResult.Error.NotADirectory, result)
    }

    // при попытке получить содержимое несуществующей папки - возникает ошибка DirectoryNotFound
    @Test
    fun `getFiles on a nonexistent folder returns DirectoryNotFound`() = runTest {
        val nonexistentFolder = File(tempFolder.root, "a")
        val result = manager.getFiles(nonexistentFolder)

        assertEquals(GetFilesResult.Error.DirectoryNotFound, result)
    }

    // при попытке получить содержимое пустой папки files будет пустым
    @Test
    fun `getFiles on a empty folder returns Success`() = runTest {
        val emptyFolder = tempFolder.newFolder("a")
        val result = manager.getFiles(emptyFolder)

        assertEquals(GetFilesResult.Success(emptyList()), result)
    }

    // при попытке получить содержимое папки с файлом и подпапкой — возвращается Success со списком FileItem
    @Test
    fun `getFiles on folder with contents returns Success with list of FileItems`() = runTest {
        val parentFolder = tempFolder.newFolder("parent")

        File(parentFolder, "sub_file.txt").apply {
            createNewFile()
            writeText("hello")
        }
        File(parentFolder, "sub_folder.1").apply { mkdir() }

        val result = manager.getFiles(parentFolder)

        assertTrue(result is GetFilesResult.Success)

        val files = (result as GetFilesResult.Success).files
        assertEquals(2, files.size)

        val fileItem = files.first { it.name == "sub_file.txt" }
        val folderItem = files.first { it.name == "sub_folder.1" }

        // свойства файла
        assertFalse(fileItem.isDirectory)
        assertEquals("sub_file.txt", fileItem.name)
        assertEquals("txt", fileItem.extension)
        assertEquals(5, fileItem.size)

        // свойства подпапки
        assertTrue(folderItem.isDirectory)
        assertEquals("sub_folder.1", folderItem.name)
        assertEquals("", folderItem.extension)
        assertEquals(0, folderItem.size)
    }

    // при отсутствии прав чтения — возвращается PermissionDenied
    @Test
    fun `getFiles on unreadable folder returns PermissionDenied`() = runTest {
        val unreadableFolder = tempFolder.newFolder("a")

        unreadableFolder.setReadable(false)
        assumeFalse(unreadableFolder.canRead())
        val result = manager.getFiles(unreadableFolder)

        assertEquals(GetFilesResult.Error.PermissionDenied, result)
    }
}
