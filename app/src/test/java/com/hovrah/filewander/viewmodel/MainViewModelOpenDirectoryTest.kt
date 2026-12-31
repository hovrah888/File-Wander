package com.hovrah.filewander.viewmodel

import com.hovrah.filewander.data.filesystem.FileItem
import com.hovrah.filewander.data.filesystem.GetFilesResult
import com.hovrah.filewander.data.filesystem.ManageStorageResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

class MainViewModelOpenDirectoryTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `openDirectory updates state with new directory and files on success`() = runTest {
        val (viewModel, fake, _, startDir) = createLoadedViewModel()
        val targetDir = File("/storage/emulated/0/Documents")
        val expectedFiles = listOf(
            FileItem(
                file = File("/storage/emulated/0/Documents/doc.pdf"),
                name = "doc.pdf",
                size = 2048L,
                extension = "pdf",
                lastModified = 2000L,
                isDirectory = false
            )
        )
        fake.getFilesHandler = { GetFilesResult.Success(expectedFiles) }

        viewModel.openDirectory(targetDir)

        val expectedState = MainScreenState(
            currentDirectory = targetDir,
            files = FilesState.Success(expectedFiles),
            manageStorage = ManageStorageResult.GRANTED,
            backStack = listOf(startDir)
        )
        assertEquals(expectedState, viewModel.state.value)
    }

    @Test
    fun `openDirectory calls fileSystemManager with requested directory`() = runTest {
        val (viewModel, fake) = createLoadedViewModel()
        val targetDir = File("/storage/emulated/0/Documents")

        viewModel.openDirectory(targetDir)

        assertEquals(listOf(targetDir), fake.requestedDirectories)
    }

    @Test
    fun `openDirectory updates state with Error and new directory when fileSystemManager fails`() = runTest {
        val (viewModel, fake, _, startDir) = createLoadedViewModel()
        val targetDir = File("/storage/emulated/0/Restricted")
        fake.getFilesHandler = { GetFilesResult.Error.PermissionDenied }

        viewModel.openDirectory(targetDir)

        val expectedState = MainScreenState(
            currentDirectory = targetDir,
            files = FilesState.Error(GetFilesResult.Error.PermissionDenied),
            manageStorage = ManageStorageResult.GRANTED,
            backStack = listOf(startDir)
        )
        assertEquals(expectedState, viewModel.state.value)
    }

    @Test
    fun `openDirectory shows Loading state during directory transition`() = runTest {
        val (viewModel, fake, _, startDir) = createLoadedViewModel()
        val targetDir = File("/storage/emulated/0/Download")
        val expectedFiles = listOf(
            FileItem(
                file = File("/storage/emulated/0/Download/file.apk"),
                name = "file.apk",
                size = 5000L,
                extension = "apk",
                lastModified = 3000L,
                isDirectory = false
            )
        )

        val gate = CompletableDeferred<GetFilesResult>()
        fake.getFilesHandler = { gate.await() }
        viewModel.openDirectory(targetDir)

        assertEquals(
            MainScreenState(targetDir, FilesState.Loading, ManageStorageResult.GRANTED, backStack = listOf(startDir)),
            viewModel.state.value
        )
        assertEquals(listOf(targetDir), fake.requestedDirectories)

        gate.complete(GetFilesResult.Success(expectedFiles))
        assertEquals(
            MainScreenState(targetDir, FilesState.Success(expectedFiles), ManageStorageResult.GRANTED, backStack = listOf(startDir)),
            viewModel.state.value
        )
    }

    @Test
    fun `openDirectory with race condition`() = runTest {
        val (viewModel, fake, _, startDir) = createLoadedViewModel()

        val dirA = File("/storage/emulated/0/A")
        val dirB = File("/storage/emulated/0/B")

        val filesA = listOf(
            FileItem(
                file = File("/storage/emulated/0/A/a.txt"),
                name = "a.txt",
                size = 5000L,
                extension = "txt",
                lastModified = 3000L,
                isDirectory = false
            )
        )
        val filesB = listOf(
            FileItem(
                file = File("/storage/emulated/0/B/b.txt"),
                name = "b.txt",
                size = 5000L,
                extension = "txt",
                lastModified = 3000L,
                isDirectory = false
            )
        )

        val gateA = CompletableDeferred<GetFilesResult>()
        val gateB = CompletableDeferred<GetFilesResult>()
        fake.getFilesHandler = { dir -> if (dir == dirA) gateA.await() else gateB.await() }

        viewModel.openDirectory(dirA)
        viewModel.openDirectory(dirB)

        gateB.complete(GetFilesResult.Success(filesB))
        gateA.complete(GetFilesResult.Success(filesA)) // запоздавший ответ A

        assertEquals(
            MainScreenState(dirB, FilesState.Success(filesB), ManageStorageResult.GRANTED, backStack = listOf(startDir, dirA)),
            viewModel.state.value
        )
    }
}
