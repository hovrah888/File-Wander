package com.hovrah.filewander.viewmodel

import com.hovrah.filewander.data.filesystem.ConflictStrategy
import com.hovrah.filewander.data.filesystem.FileItem
import com.hovrah.filewander.data.filesystem.FileOperationResult
import com.hovrah.filewander.data.filesystem.FileSystemManager
import com.hovrah.filewander.data.filesystem.GetFilesResult
import com.hovrah.filewander.data.filesystem.ManageStorageResult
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
        val manageStorageFake: FakeManageStorageManager,
        val gate: CompletableDeferred<GetFilesResult>,
        val startDir: File,
    )

    private data class LoadedSetup(
        val viewModel: MainViewModel,
        val fake: FakeFileSystemManager,
        val manageStorageFake: FakeManageStorageManager,
        val startDir: File,
    )

    // помощник с затвором (gate)
    private fun createSuspendedViewModel(
        startDir: File = File("/storage/emulated/0"),
        initialStorage: ManageStorageResult = ManageStorageResult.GRANTED
    ): Setup {
        val fake = FakeFileSystemManager()
        val manageStorageFake = FakeManageStorageManager(initialStorage)
        val gate = CompletableDeferred<GetFilesResult>()
        fake.getFilesHandler = { gate.await() }
        val viewModel = MainViewModel(fake, manageStorageFake, startDir)
        return Setup(viewModel, fake, manageStorageFake, gate, startDir)
    }

    // помощник без затвора
    private fun createLoadedViewModel(
        startDir: File = File("/storage/emulated/0"),
        initialStorage: ManageStorageResult = ManageStorageResult.GRANTED
    ): LoadedSetup {
        val fake = FakeFileSystemManager()
        val manageStorageFake = FakeManageStorageManager(initialStorage)
        val viewModel = MainViewModel(fake, manageStorageFake, startDir)
        fake.requestedDirectories.clear()  // стартовый запрос не мешает тестам перехода
        return LoadedSetup(viewModel, fake, manageStorageFake, startDir)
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

        val (viewModel, fake, _, gate, startDir) = createSuspendedViewModel()

        assertEquals(MainScreenState(startDir, FilesState.Loading, ManageStorageResult.GRANTED), viewModel.state.value)
        assertEquals(listOf(startDir), fake.requestedDirectories)

        gate.complete(GetFilesResult.Success(expectedFiles)) // разблокировка


        val expectedState = MainScreenState(
            currentDirectory = startDir,
            files = FilesState.Success(expectedFiles),
            manageStorage = ManageStorageResult.GRANTED
        )
        assertEquals(expectedState, viewModel.state.value)
    }

    @Test
    fun `init sets Error-PermissionDenied state when getFiles fails for startDestination`() = runTest {

        val (viewModel, fake, _, gate, startDir) = createSuspendedViewModel()

        assertEquals(MainScreenState(startDir, FilesState.Loading, ManageStorageResult.GRANTED), viewModel.state.value)
        assertEquals(listOf(startDir), fake.requestedDirectories)

        gate.complete(GetFilesResult.Error.PermissionDenied) // разблокировка

        val expectedState = MainScreenState(
            currentDirectory = startDir,
            files = FilesState.Error(GetFilesResult.Error.PermissionDenied),
            manageStorage = ManageStorageResult.GRANTED
        )
        assertEquals(expectedState, viewModel.state.value)
    }
    @Test
    fun `init sets Error-DirectoryNotFound state when getFiles fails for startDestination`() = runTest {

        val (viewModel, fake, _, gate, startDir) = createSuspendedViewModel()

        assertEquals(MainScreenState(startDir, FilesState.Loading, ManageStorageResult.GRANTED), viewModel.state.value)
        assertEquals(listOf(startDir), fake.requestedDirectories)

        gate.complete(GetFilesResult.Error.DirectoryNotFound) // разблокировка

        val expectedState = MainScreenState(
            currentDirectory = startDir,
            files = FilesState.Error(GetFilesResult.Error.DirectoryNotFound),
            manageStorage = ManageStorageResult.GRANTED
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
            files = FilesState.Success(expectedFiles),
            manageStorage = ManageStorageResult.GRANTED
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
            files = FilesState.Error(GetFilesResult.Error.PermissionDenied),
            manageStorage = ManageStorageResult.GRANTED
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

        assertEquals(MainScreenState(targetDir, FilesState.Loading, ManageStorageResult.GRANTED), viewModel.state.value)
        assertEquals(listOf(targetDir), fake.requestedDirectories)

        gate.complete(GetFilesResult.Success(expectedFiles))
        assertEquals(MainScreenState(targetDir, FilesState.Success(expectedFiles), ManageStorageResult.GRANTED), viewModel.state.value)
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

        assertEquals(MainScreenState(dirB, FilesState.Success(filesB), ManageStorageResult.GRANTED), viewModel.state.value)
    }

    // тесты под checkStorage


    @Test
    fun `init sets DENIED manageStorage and still loads startDirectory`() = runTest {
        val (viewModel, fake, _, gate, startDir) = createSuspendedViewModel(
            initialStorage = ManageStorageResult.DENIED
        )

        assertEquals(MainScreenState(startDir, FilesState.Loading, ManageStorageResult.DENIED), viewModel.state.value)
        assertEquals(listOf(startDir), fake.requestedDirectories)

        gate.complete(GetFilesResult.Success(emptyList()))

        assertEquals(
            MainScreenState(startDir, FilesState.Success(emptyList()), ManageStorageResult.DENIED),
            viewModel.state.value
        )
    }

    @Test
    fun `checkStorage updates state to GRANTED and reloads currentDirectory`() = runTest {
        val (viewModel, fake, manageStorageFake, _) = createLoadedViewModel(
            initialStorage = ManageStorageResult.DENIED
        )
        val currentDir = File("/storage/emulated/0/Documents")
        viewModel.openDirectory(currentDir)
        fake.requestedDirectories.clear()

        val expectedFiles = listOf(
            FileItem(
                file = File("/storage/emulated/0/Documents/notes.txt"),
                name = "notes.txt",
                size = 18L,
                extension = "txt",
                lastModified = 1000L,
                isDirectory = false
            )
        )
        fake.getFilesHandler = { GetFilesResult.Success(expectedFiles) }
        manageStorageFake.result = ManageStorageResult.GRANTED

        viewModel.checkStorage()

        assertEquals(listOf(currentDir), fake.requestedDirectories)
        assertEquals(
            MainScreenState(currentDir, FilesState.Success(expectedFiles), ManageStorageResult.GRANTED),
            viewModel.state.value
        )
    }

    @Test
    fun `checkStorage updates state to DENIED and reloads currentDirectory`() = runTest {
        val (viewModel, fake, manageStorageFake, _) = createLoadedViewModel(
            initialStorage = ManageStorageResult.GRANTED
        )
        val currentDir = File("/storage/emulated/0/Documents")
        viewModel.openDirectory(currentDir)
        fake.requestedDirectories.clear()

        val expectedFiles = listOf(
            FileItem(
                file = File("/storage/emulated/0/Documents/notes.txt"),
                name = "notes.txt",
                size = 18L,
                extension = "txt",
                lastModified = 1000L,
                isDirectory = false
            )
        )

        fake.getFilesHandler = { GetFilesResult.Success(expectedFiles) }
        manageStorageFake.result = ManageStorageResult.DENIED

        viewModel.checkStorage()

        assertEquals(listOf(currentDir), fake.requestedDirectories)
        assertEquals(
            MainScreenState(currentDir, FilesState.Success(expectedFiles), ManageStorageResult.DENIED),
            viewModel.state.value
        )

    }

    @Test
    fun `checkStorage does not reload directory when status remains GRANTED`() = runTest {
        val (viewModel, fake, manageStorageFake, _) = createLoadedViewModel(
            initialStorage = ManageStorageResult.GRANTED
        )

        assertEquals(1, manageStorageFake.checkCallsCount) // 1 вызов при создании ViewModel (в _state)

        viewModel.checkStorage()

        assertEquals(emptyList<File>(), fake.requestedDirectories)
        assertEquals(ManageStorageResult.GRANTED, viewModel.state.value.manageStorage)
        assertEquals(2, manageStorageFake.checkCallsCount) // 2й вызов после checkStorage()
    }

    @Test
    fun `checkStorage does not reload directory when status remains DENIED`() = runTest {
        val (viewModel, fake, manageStorageFake, _) = createLoadedViewModel(
            initialStorage = ManageStorageResult.DENIED
        )

        assertEquals(1, manageStorageFake.checkCallsCount) //  1 вызов при создании ViewModel (в _state)

        viewModel.checkStorage()

        assertEquals(emptyList<File>(), fake.requestedDirectories)
        assertEquals(ManageStorageResult.DENIED, viewModel.state.value.manageStorage)
        assertEquals(2, manageStorageFake.checkCallsCount) // 2й вызов после checkStorage()
    }
}
