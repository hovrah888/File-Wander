package com.hovrah.filewander

import com.hovrah.filewander.data.filesystem.ConflictStrategy
import com.hovrah.filewander.data.filesystem.FileOperationResult
import com.hovrah.filewander.data.filesystem.LocalFileSystemManager
import com.hovrah.filewander.data.filesystem.MAX_NAME_LENGTH
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Ignore
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LocalFileSystemManagerRenameFileTest {

    // подключение тестовой папки на JVM
    @get:Rule
    val tempFolder = TemporaryFolder()

    private val manager = LocalFileSystemManager(UnconfinedTestDispatcher())

    // 1. файл переименован в свободное имя - Success с новым File; старого имени на диске нет, новое есть
    @Test
    fun `renameFile to free name returns Success`() = runTest {
        val oldFile = tempFolder.newFile("old.txt").apply { writeText("hello") }
        val newFile = File(tempFolder.root, "new.txt")

        val result = manager.renameFile(oldFile, "new.txt")

        assertEquals(FileOperationResult.Success(newFile), result)
        assertFalse(oldFile.exists())
        assertTrue(newFile.exists())
        assertEquals("hello", newFile.readText())
    }

    // 2. новое имя занято файлом (стратегия по умолчанию) - DestinationExists; оба файла на месте
    @Test
    fun `renameFile when target file already exists returns DestinationExists`() = runTest {
        val oldFile = tempFolder.newFile("old.txt").apply { writeText("old content") }
        val existingFile = tempFolder.newFile("existing.txt").apply { writeText("existing content") }

        val result = manager.renameFile(oldFile, "existing.txt")

        assertEquals(FileOperationResult.Error.DestinationExists, result)
        assertTrue(oldFile.exists())
        assertTrue(existingFile.exists())
        assertEquals("old content", oldFile.readText())
        assertEquals("existing content", existingFile.readText())
    }

    // 3. переименование в то же имя с OVERWRITE - Success; файл существует, содержимое не изменилось
    @Test
    fun `renameFile to same name with OVERWRITE returns Success`() = runTest {
        val file = tempFolder.newFile("same.txt").apply { writeText("keep content") }

        val result = manager.renameFile(file, "same.txt", ConflictStrategy.OVERWRITE)

        assertEquals(FileOperationResult.Success(file), result)
        assertTrue(file.exists())
        assertEquals("keep content", file.readText())
    }

    // 4. исходного файла нет - FileNotFound
    @Test
    fun `renameFile when source file does not exist returns FileNotFound`() = runTest {
        val nonexistentFile = File(tempFolder.root, "nonexistent.txt")

        val result = manager.renameFile(nonexistentFile, "new_name.txt")

        assertEquals(FileOperationResult.Error.FileNotFound, result)
    }

    // 5. если имя некорректно - InvalidNewName
    @Test
    fun `renameFile with invalid name returns InvalidNewName`() = runTest {
        val oldFile = tempFolder.newFile("valid.txt")
        val invalidNames = listOf(
            "a/2",
            ".",
            "..",
            "",
            "   ",
            "a".repeat(MAX_NAME_LENGTH)
        )

        invalidNames.forEach { invalidName ->
            val result = manager.renameFile(oldFile, invalidName)
            assertEquals(
                "Expected InvalidNewName for name: $invalidName",
                FileOperationResult.Error.InvalidNewName,
                result
            )
        }
    }

    // 6. нету доступа к записи файла - Success (для переименования нужен доступ родительской папки, а не файла)
    @Test
    fun `renameFile when file is unwritable but parent is writable returns Success`() = runTest {
        val oldFile = tempFolder.newFile("unwritable.txt").apply { writeText("data") }
        oldFile.setWritable(false)
        assumeTrue(tempFolder.root.canWrite())

        val newFile = File(tempFolder.root, "renamed.txt")
        val result = manager.renameFile(oldFile, "renamed.txt")

        assertEquals(FileOperationResult.Success(newFile), result)
        assertFalse(oldFile.exists())
        assertTrue(newFile.exists())
    }

    // 7. нету доступа к записи самой родительской папки файла - PermissionDenied
    @Test
    fun `renameFile when parent directory is unwritable returns PermissionDenied`() = runTest {
        val unwritableParent = tempFolder.newFolder("unwritable_parent")
        val file = File(unwritableParent, "file.txt").apply { createNewFile() }

        unwritableParent.setWritable(false)
        assumeFalse(unwritableParent.canWrite())

        val result = manager.renameFile(file, "new_name.txt")

        assertEquals(FileOperationResult.Error.PermissionDenied, result)
    }

    // 8. новое имя занято файлом с LEAVE_BOTH - Success оба файла остались, у нового файла к имени (1), оригинал остается как есть
    @Ignore
    @Test
    fun `renameFile when target exists with LEAVE_BOTH returns Success with numbered name`() = runTest {
        val oldFile = tempFolder.newFile("photo.jpg").apply { writeText("new photo") }
        val targetFile = tempFolder.newFile("target.jpg").apply { writeText("existing photo") }
        val expectedFile = File(tempFolder.root, "target (1).jpg")

        val result = manager.renameFile(oldFile, "target.jpg", ConflictStrategy.LEAVE_BOTH)

        assertEquals(FileOperationResult.Success(expectedFile), result)
        assertTrue(targetFile.exists())
        assertEquals("existing photo", targetFile.readText())
        assertFalse(oldFile.exists())
        assertTrue(expectedFile.exists())
        assertEquals("new photo", expectedFile.readText())
    }

    // 9. новое имя занято файлом с OVERWRITE - Success файл останется один с новым именем, данные перейдут из старого в новый файл
    @Ignore
    @Test
    fun `renameFile when target exists with OVERWRITE returns Success and overwrites target`() = runTest {
        val oldFile = tempFolder.newFile("source.txt").apply { writeText("source data") }
        val targetFile = tempFolder.newFile("target.txt").apply { writeText("old target data") }

        val result = manager.renameFile(oldFile, "target.txt", ConflictStrategy.OVERWRITE)

        assertEquals(FileOperationResult.Success(targetFile), result)
        assertFalse(oldFile.exists())
        assertTrue(targetFile.exists())
        assertEquals("source data", targetFile.readText())
    }

    // 10. новое имя файла занято папкой - DestinationExists файл и папка остаются в исходных состояниях
    @Test
    fun `renameFile when target name is occupied by folder returns DestinationExists`() = runTest {
        val oldFile = tempFolder.newFile("file.txt").apply { writeText("file data") }
        val targetDir = tempFolder.newFolder("dir_name")

        val result = manager.renameFile(oldFile, "dir_name")

        assertEquals(FileOperationResult.Error.DestinationExists, result)
        assertTrue(oldFile.exists())
        assertTrue(targetDir.exists())
        assertTrue(targetDir.isDirectory)
    }

    // 11. переименование папки с содержимым - Success все файлы в ней остаются нетронутыми
    @Test
    fun `renameFile on folder with contents returns Success and preserves contents`() = runTest {
        val oldFolder = tempFolder.newFolder("old_dir")
        val childFile = File(oldFolder, "inside.txt").apply { writeText("inside data") }

        val newFolder = File(tempFolder.root, "new_dir")
        val result = manager.renameFile(oldFolder, "new_dir")

        assertEquals(FileOperationResult.Success(newFolder), result)
        assertFalse(oldFolder.exists())
        assertTrue(newFolder.exists())
        assertTrue(newFolder.isDirectory)

        val renamedChildFile = File(newFolder, "inside.txt")
        assertTrue(renamedChildFile.exists())
        assertEquals("inside data", renamedChildFile.readText())
    }

    // 12. переименование в то же имя с дефолтной стратегией - Success; файл существует, содержимое не изменилось
    @Test
    fun `renameFile to same name with default strategy returns Success`() = runTest {
        val file = tempFolder.newFile("same_default.txt").apply { writeText("same data") }

        val result = manager.renameFile(file, "same_default.txt")

        assertEquals(FileOperationResult.Success(file), result)
        assertTrue(file.exists())
        assertEquals("same data", file.readText())
    }
}
