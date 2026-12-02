package com.hovrah.filewander

import com.hovrah.filewander.data.filesystem.ConflictStrategy
import com.hovrah.filewander.data.filesystem.FileOperationResult
import com.hovrah.filewander.data.filesystem.LocalFileSystemManager
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Ignore
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LocalFileSystemManagerMoveFileTest {

    // подключение тестовой папки на JVM
    @get:Rule
    val tempFolder = TemporaryFolder()

    private val manager = LocalFileSystemManager(UnconfinedTestDispatcher())

    // 1. при перебросе файла в новое валидное место возвращается Success(file)
    @Test
    fun `moveFile to valid directory returns Success`() = runTest {
        val sourceDir = tempFolder.newFolder("dirA")
        val targetDir = tempFolder.newFolder("dirB")
        val file = File(sourceDir, "test.txt").apply { writeText("hello world") }
        val expectedTargetFile = File(targetDir, "test.txt")

        val result = manager.moveFile(file, targetDir)

        assertEquals(FileOperationResult.Success(expectedTargetFile), result)
        assertFalse(file.exists())
        assertTrue(expectedTargetFile.exists())
        assertEquals("hello world", expectedTargetFile.readText())
    }

    @Test
    fun `moveFile to same parent directory returns Success`() = runTest {
        val sourceDir = tempFolder.newFolder("sameDir")
        val file = File(sourceDir, "same.txt").apply { writeText("same content") }

        val result = manager.moveFile(file, sourceDir)

        assertEquals(FileOperationResult.Success(file), result)
        assertTrue(file.exists())
        assertEquals("same content", file.readText())
    }

    // 2. при перебросе в неизвестную папку возвращается новая ошибка - DestinationNotFound
    @Test
    fun `moveFile to nonexistent directory returns DestinationNotFound`() = runTest {
        val file = tempFolder.newFile("test.txt")
        val nonexistentDir = File(tempFolder.root, "nonexistent_folder")

        val result = manager.moveFile(file, nonexistentDir)

        assertEquals(FileOperationResult.Error.DestinationNotFound, result)
        assertTrue(file.exists())
    }

    // 3. при перебросе неизвестного файла - FileNotFound
    @Test
    fun `moveFile when source file does not exist returns FileNotFound`() = runTest {
        val nonexistentFile = File(tempFolder.root, "nonexistent.txt")
        val targetDir = tempFolder.newFolder("target_folder")

        val result = manager.moveFile(nonexistentFile, targetDir)

        assertEquals(FileOperationResult.Error.FileNotFound, result)
    }

    // 4. при перебросе папки саму в себя и в свои подпапки - MovingDirectoryIntoItself
    @Test
    fun `moveFile directory into itself returns MovingDirectoryIntoItself`() = runTest {
        val sourceDir = tempFolder.newFolder("my_folder")

        val result = manager.moveFile(sourceDir, sourceDir)

        assertEquals(FileOperationResult.Error.MovingDirectoryIntoItself, result)
        assertTrue(sourceDir.exists())
    }

    @Test
    fun `moveFile directory into its subdirectory returns MovingDirectoryIntoItself`() = runTest {
        val parentDir = tempFolder.newFolder("parent_folder")
        val subDir = File(parentDir, "sub_folder").apply { mkdir() }

        val result = manager.moveFile(parentDir, subDir)

        assertEquals(FileOperationResult.Error.MovingDirectoryIntoItself, result)
        assertTrue(parentDir.exists())
        assertTrue(subDir.exists())
    }

    // 5. при перебросе файла для которого нету доступа или нету доступа к его родительской папке - PermissionDenied
    @Test
    fun `moveFile when source parent directory is unwritable returns PermissionDenied`() = runTest {
        val unwritableParent = tempFolder.newFolder("unwritable_parent")
        val file = File(unwritableParent, "file.txt").apply { createNewFile() }
        val targetDir = tempFolder.newFolder("target_dir")

        unwritableParent.setWritable(false)
        assumeFalse(unwritableParent.canWrite())

        try {
            val result = manager.moveFile(file, targetDir)

            assertEquals(FileOperationResult.Error.PermissionDenied, result)
            assertTrue(file.exists())
        } finally {
            unwritableParent.setWritable(true) // в конечном итоге, желательно обратно вернуть права, чтобы tempFolder мог все очистить после теста
        }
    }

    @Test
    fun `moveFile when target directory is unwritable returns PermissionDenied`() = runTest {
        val sourceDir = tempFolder.newFolder("source_dir")
        val file = File(sourceDir, "file.txt").apply { createNewFile() }
        val unwritableTargetDir = tempFolder.newFolder("unwritable_target")

        unwritableTargetDir.setWritable(false)
        assumeFalse(unwritableTargetDir.canWrite())

        try {
            val result = manager.moveFile(file, unwritableTargetDir)

            assertEquals(FileOperationResult.Error.PermissionDenied, result)
            assertTrue(file.exists())
        } finally {
            unwritableTargetDir.setWritable(true)  // в конечном итоге, желательно обратно вернуть права, чтобы tempFolder мог все очистить после теста
        }
    }

    // 6. если в новом месте есть точно такой же файл - пока DestinationExists по дефолтном конфликте
    @Test
    fun `moveFile when target file already exists returns DestinationExists`() = runTest {
        val sourceDir = tempFolder.newFolder("dir1")
        val targetDir = tempFolder.newFolder("dir2")
        val sourceFile = File(sourceDir, "item.txt").apply { writeText("source content") }
        val existingTargetFile = File(targetDir, "item.txt").apply { writeText("existing content") }

        val result = manager.moveFile(sourceFile, targetDir)

        assertEquals(FileOperationResult.Error.DestinationExists, result)
        assertTrue(sourceFile.exists())
        assertEquals("source content", sourceFile.readText())
        assertTrue(existingTargetFile.exists())
        assertEquals("existing content", existingTargetFile.readText())
    }

    // 7. при перебросе в файл - NotADirectory
    @Test
    fun `moveFile when target is a file instead of directory returns NotADirectory`() = runTest {
        val sourceFile = tempFolder.newFile("source.txt")
        val targetFileAsDir = tempFolder.newFile("target_file.txt")

        val result = manager.moveFile(sourceFile, targetFileAsDir)

        assertEquals(FileOperationResult.Error.NotADirectory, result)
        assertTrue(sourceFile.exists())
    }

    // перемещение папки с содержимым в другую папку - Success
    @Test
    fun `moveFile on folder with contents returns Success and preserves contents`() = runTest {
        val sourceDir = tempFolder.newFolder("source_folder")
        File(sourceDir, "a.txt").apply { writeText("some content") }
        val targetDir = tempFolder.newFolder("target_folder")
        val expectedMovedFolder = File(targetDir, "source_folder")

        val result = manager.moveFile(sourceDir, targetDir)

        assertEquals(FileOperationResult.Success(expectedMovedFolder), result)
        assertFalse(sourceDir.exists())
        assertTrue(expectedMovedFolder.exists())
        assertTrue(expectedMovedFolder.isDirectory)

        val movedChildFile = File(expectedMovedFolder, "a.txt")
        assertTrue(movedChildFile.exists())
        assertEquals("some content", movedChildFile.readText())
    }

    // 8. при перебросе файла с LEAVE_BOTH - (пока пропущено)
    @Ignore
    @Test
    fun `moveFile when target exists with LEAVE_BOTH returns Success with numbered name`() = runTest {
        val sourceDir = tempFolder.newFolder("dirA")
        val targetDir = tempFolder.newFolder("dirB")
        val sourceFile = File(sourceDir, "file.txt").apply { writeText("new file") }
        val targetFile = File(targetDir, "file.txt").apply { writeText("old file") }
        val expectedFile = File(targetDir, "file (1).txt")

        val result = manager.moveFile(sourceFile, targetDir, ConflictStrategy.LEAVE_BOTH)

        assertEquals(FileOperationResult.Success(expectedFile), result)
        assertTrue(targetFile.exists())
        assertEquals("old file", targetFile.readText())
        assertFalse(sourceFile.exists())
        assertTrue(expectedFile.exists())
        assertEquals("new file", expectedFile.readText())
    }

    // 9. при перебросе файла с OVERWRITE - (пока пропущено)
    @Ignore
    @Test
    fun `moveFile when target exists with OVERWRITE returns Success and overwrites target`() = runTest {
        val sourceDir = tempFolder.newFolder("dirA")
        val targetDir = tempFolder.newFolder("dirB")
        val sourceFile = File(sourceDir, "file.txt").apply { writeText("new content") }
        val targetFile = File(targetDir, "file.txt").apply { writeText("old content") }

        val result = manager.moveFile(sourceFile, targetDir, ConflictStrategy.OVERWRITE)

        assertEquals(FileOperationResult.Success(targetFile), result)
        assertFalse(sourceFile.exists())
        assertTrue(targetFile.exists())
        assertEquals("new content", targetFile.readText())
    }
}
