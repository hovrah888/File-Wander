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

    private data class LoadedSetup(
        val viewModel: MainViewModel,
        val fake: FakeFileSystemManager,
        val startDir: File,
    )

    // помощник с затвором (gate)
    private fun createSuspendedViewModel(startDir: File = File("/storage/emulated/0")) : Setup{
        val fake = FakeFileSystemManager()
        val gate = CompletableDeferred<GetFilesResult>()
        fake.getFilesHandler = { gate.await() }
        val viewModel = MainViewModel(fake, startDir)
        return Setup(viewModel, fake, gate, startDir)
    }

    // помощник без затвора
    private fun createLoadedViewModel(startDir: File = File("/storage/emulated/0")) : LoadedSetup {
        val fake = FakeFileSystemManager()
        val viewModel = MainViewModel(fake)
        fake.requestedDirectories.clear()  // стартовый запрос не мешает тестам перехода
        return LoadedSetup(viewModel, fake, startDir)
    }


    // тесты под init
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

    // тесты под openDirectory

    //  openDirectory(x) (фейк отвечает сразу) путь стал x, список от x.
    @Test
    fun `openDirectory updates state with new directory and files on success`() = runTest {
        val (viewModel, fake) = createLoadedViewModel()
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
            files = FilesState.Success(expectedFiles)
        )
        assertEquals(expectedState, viewModel.state.value)
    }

    // Менеджер вызван с x (журнал [x]).
    @Test
    fun `openDirectory calls fileSystemManager with requested directory`() = runTest {
        val (viewModel, fake) = createLoadedViewModel()
        val targetDir = File("/storage/emulated/0/Documents")

        viewModel.openDirectory(targetDir)

        assertEquals(listOf(targetDir), fake.requestedDirectories)
    }

    // Фейк вернул ошибку для x: состояние Error, путь x .
    @Test
    fun `openDirectory updates state with Error and new directory when fileSystemManager fails`() = runTest {
        val (viewModel, fake) = createLoadedViewModel()
        val targetDir = File("/storage/emulated/0/Restricted")
        fake.getFilesHandler = { GetFilesResult.Error.PermissionDenied } // блок через фейк

        viewModel.openDirectory(targetDir)

        val expectedState = MainScreenState(
            currentDirectory = targetDir,
            files = FilesState.Error(GetFilesResult.Error.PermissionDenied)
        )
        assertEquals(expectedState, viewModel.state.value)
    }


    // Loading при переходе
    @Test
    fun `openDirectory shows Loading state during directory transition`() = runTest {
        val (viewModel, fake) = createLoadedViewModel()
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

        assertEquals(MainScreenState(targetDir, FilesState.Loading), viewModel.state.value)
        assertEquals(listOf(targetDir), fake.requestedDirectories)

        gate.complete(GetFilesResult.Success(expectedFiles))
        assertEquals(MainScreenState(targetDir, FilesState.Success(expectedFiles)), viewModel.state.value)
    }

    @Test
    fun `openDirectory with race condition`() = runTest {
        val (viewModel, fake) = createLoadedViewModel()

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
            ),
        )
        val filesB = listOf(
            FileItem(
                file = File("/storage/emulated/0/B/b.txt"),
                name = "b.txt",
                size = 5000L,
                extension = "txt",
                lastModified = 3000L,
                isDirectory = false
            ),
        )

        val gateA = CompletableDeferred<GetFilesResult>()
        val gateB = CompletableDeferred<GetFilesResult>()
        fake.getFilesHandler = { dir -> if (dir == dirA) gateA.await() else gateB.await() }

        viewModel.openDirectory(dirA)
        viewModel.openDirectory(dirB)

        gateB.complete(GetFilesResult.Success(filesB))
        gateA.complete(GetFilesResult.Success(filesA))   // запоздавший ответ A

        assertEquals(MainScreenState(dirB, FilesState.Success(filesB)), viewModel.state.value)
    }
}
