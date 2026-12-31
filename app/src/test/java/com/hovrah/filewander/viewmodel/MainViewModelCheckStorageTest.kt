package com.hovrah.filewander.viewmodel

import com.hovrah.filewander.data.filesystem.FileItem
import com.hovrah.filewander.data.filesystem.GetFilesResult
import com.hovrah.filewander.data.filesystem.ManageStorageResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

class MainViewModelCheckStorageTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `checkStorage updates state to GRANTED and reloads currentDirectory`() = runTest {
        val (viewModel, fake, manageStorageFake, startDir) = createLoadedViewModel(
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
            MainScreenState(currentDir, FilesState.Success(expectedFiles), ManageStorageResult.GRANTED, backStack = listOf(startDir)),
            viewModel.state.value
        )
    }

    @Test
    fun `checkStorage updates state to DENIED and reloads currentDirectory`() = runTest {
        val (viewModel, fake, manageStorageFake, startDir) = createLoadedViewModel(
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
            MainScreenState(currentDir, FilesState.Success(expectedFiles), ManageStorageResult.DENIED, backStack = listOf(startDir)),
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

        assertEquals(1, manageStorageFake.checkCallsCount) // 1 вызов при создании ViewModel (в _state)

        viewModel.checkStorage()

        assertEquals(emptyList<File>(), fake.requestedDirectories)
        assertEquals(ManageStorageResult.DENIED, viewModel.state.value.manageStorage)
        assertEquals(2, manageStorageFake.checkCallsCount) // 2й вызов после checkStorage()
    }
}
