package com.hovrah.filewander

import com.hovrah.filewander.data.filesystem.FileOperationResult
import com.hovrah.filewander.data.filesystem.LocalFileSystemManager
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LocalFileSystemManagerDeleteFileTest {

    // подключение тестовой папки на JVM
    @get:Rule
    val tempFolder = TemporaryFolder()

    private val manager = LocalFileSystemManager(UnconfinedTestDispatcher())

    // 1. удаление единичного файла - SuccessDeleting, файл удален, другие файлы в папке остаются
    @Test
    fun `deleteFile on single file returns SuccessDeleting and leaves other files`() = runTest {
        val fileToDelete = tempFolder.newFile("delete_me.txt").apply { writeText("data1") }
        val otherFile = tempFolder.newFile("keep_me.txt").apply { writeText("data2") }

        val result = manager.deleteFile(fileToDelete)

        assertEquals(FileOperationResult.SuccessDeleting, result)
        assertFalse(fileToDelete.exists())
        assertTrue(otherFile.exists())
    }

    // удаление пустой папки - SuccessDeleting, файл удален, другие файлы в папке остаются
    @Test
    fun `deleteFile on single empty folder returns SuccessDeleting and leaves other files`() = runTest {
        val folderToDelete = tempFolder.newFolder("dir_to_delete")
        val otherFile = tempFolder.newFile("keep_me.txt").apply { writeText("data2") }

        val result = manager.deleteFile(folderToDelete)

        assertEquals(FileOperationResult.SuccessDeleting, result)
        assertFalse(folderToDelete.exists())
        assertTrue(otherFile.exists())
    }

    // 2. удаление файла который только для чтения, а папка нормальная - SuccessDeleting
    @Test
    fun `deleteFile on read-only file when parent is writable returns SuccessDeleting`() = runTest {
        val readOnlyFile = tempFolder.newFile("readonly.txt").apply { writeText("read only data") }
        readOnlyFile.setWritable(false)
        assumeTrue(tempFolder.root.canWrite())

        val result = manager.deleteFile(readOnlyFile)

        assertEquals(FileOperationResult.SuccessDeleting, result)
        assertFalse(readOnlyFile.exists())
    }

    // 3. удаление файла, которого не существует - FileNotFound
    @Test
    fun `deleteFile when file does not exist returns FileNotFound`() = runTest {
        val nonexistentFile = File(tempFolder.root, "nonexistent.txt")

        val result = manager.deleteFile(nonexistentFile)

        assertEquals(FileOperationResult.Error.FileNotFound, result)
    }

    // 4. удаление папки с вложенностью - SuccessDeleting, папка и ее файлы удалены
    @Test
    fun `deleteFile on folder with nested contents returns SuccessDeleting and removes all contents`() = runTest {
        val folder = tempFolder.newFolder("dir_to_delete")
        val childFile = File(folder, "child.txt").apply { writeText("child data") }
        val subFolder = File(folder, "sub_dir").apply { mkdir() }
        val subChildFile = File(subFolder, "sub_child.txt").apply { writeText("sub child data") }

        val result = manager.deleteFile(folder)

        assertEquals(FileOperationResult.SuccessDeleting, result)
        assertFalse(folder.exists())
        assertFalse(childFile.exists())
        assertFalse(subFolder.exists())
        assertFalse(subChildFile.exists())
    }

    // 5. удаление файла в папке, которая только для чтения - PermissionDenied
    @Test
    fun `deleteFile when parent directory is unwritable returns PermissionDenied`() = runTest {
        val unwritableParent = tempFolder.newFolder("unwritable_dir")
        val file = File(unwritableParent, "file.txt").apply { createNewFile() }

        unwritableParent.setWritable(false)
        assumeFalse(unwritableParent.canWrite())

        try {
            val result = manager.deleteFile(file)

            assertEquals(FileOperationResult.Error.PermissionDenied, result)
            assertTrue(file.exists())
        } finally {
            unwritableParent.setWritable(true)
        }
    }

    // 6. удаление всей структуры папок, в которой одна из глубоких подпапок без прав на запись - PermissionDenied
    @Test
    fun `deleteFile on directory with nested unwritable subfolder returns PermissionDenied`() = runTest {
        val rootDir = tempFolder.newFolder("root")
        val subDir = File(rootDir, "sub").apply { mkdir() }
        val lockedDir = File(subDir, "locked").apply { mkdir() }
        val fileInLocked = File(lockedDir, "x.txt").apply { writeText("data") }

        lockedDir.setWritable(false)
        assumeFalse(lockedDir.canWrite())
        assertTrue(subDir.exists())
        assertTrue(lockedDir.exists())
        try {
            val result = manager.deleteFile(rootDir)

            assertEquals(FileOperationResult.Error.PermissionDenied, result)
            assertTrue(fileInLocked.exists())
            assertTrue(rootDir.exists())
        } finally {
            lockedDir.setWritable(true)
        }
    }
}
