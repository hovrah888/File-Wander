package com.hovrah.filewander.viewmodel

import com.hovrah.filewander.data.filesystem.ConflictStrategy
import com.hovrah.filewander.data.filesystem.FileItem
import com.hovrah.filewander.data.filesystem.FileOperationResult
import com.hovrah.filewander.data.filesystem.FileSystemManager
import com.hovrah.filewander.data.filesystem.GetFilesResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.io.File

class MainViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // класс и метод для выноса дублированных строк при подготовке к проверке с gate
    private data class Setup(
        val viewModel: MainViewModel,
        val fake: FakeFileSystemManager,
        val gate: CompletableDeferred<GetFilesResult>,
        val startDir: File,
    )

    private fun createSuspendedViewModel(startDir: File = File("/storage/emulated/0")) : Setup{
        val fake = FakeFileSystemManager()
        val gate = CompletableDeferred<GetFilesResult>()
        fake.getFilesHandler = { gate.await() }
        val viewModel = MainViewModel(fake, startDir)
        return Setup(viewModel, fake, gate, startDir)
    }

    @Test
    fun `init opens startDestination directory automatically and loads files`() = runTest {
        val expectedFiles = listOf(
            FileItem(
                file = File("/storage/emulated/0/test.txt"),
                name = "test.txt",
                size = 1024L,
                extension = "txt",
                lastModified = 1000L,
                isDirectory = false
            )
        )

        val (viewModel, fake, gate, startDir) = createSuspendedViewModel()

        assertEquals(MainScreenState(startDir, FilesState.Loading), viewModel.state.value)
        assertEquals(listOf(startDir), fake.requestedDirectories)

        gate.complete(GetFilesResult.Success(expectedFiles)) // разблокировка


        val expectedState = MainScreenState(
            currentDirectory = startDir,
            files = FilesState.Success(expectedFiles)
        )
        assertEquals(expectedState, viewModel.state.value)
    }

    @Test
    fun `init sets Error-PermissionDenied state when getFiles fails for startDestination`() = runTest {

        val (viewModel, fake, gate, startDir) = createSuspendedViewModel()

        assertEquals(MainScreenState(startDir, FilesState.Loading), viewModel.state.value)
        assertEquals(listOf(startDir), fake.requestedDirectories)

        gate.complete(GetFilesResult.Error.PermissionDenied) // разблокировка

        val expectedState = MainScreenState(
            currentDirectory = startDir,
            files = FilesState.Error(GetFilesResult.Error.PermissionDenied)
        )
        assertEquals(expectedState, viewModel.state.value)
    }
    @Test
    fun `init sets Error-DirectoryNotFound state when getFiles fails for startDestination`() = runTest {

        val (viewModel, fake, gate, startDir) = createSuspendedViewModel()

        assertEquals(MainScreenState(startDir, FilesState.Loading), viewModel.state.value)
        assertEquals(listOf(startDir), fake.requestedDirectories)

        gate.complete(GetFilesResult.Error.DirectoryNotFound) // разблокировка

        val expectedState = MainScreenState(
            currentDirectory = startDir,
            files = FilesState.Error(GetFilesResult.Error.DirectoryNotFound)
        )
        assertEquals(expectedState, viewModel.state.value)
    }


}
