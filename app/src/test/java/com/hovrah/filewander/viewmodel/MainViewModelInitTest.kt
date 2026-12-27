package com.hovrah.filewander.viewmodel

import com.hovrah.filewander.data.filesystem.FileItem
import com.hovrah.filewander.data.filesystem.GetFilesResult
import com.hovrah.filewander.data.filesystem.ManageStorageResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

class MainViewModelInitTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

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

        gate.complete(GetFilesResult.Success(expectedFiles))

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

        gate.complete(GetFilesResult.Error.PermissionDenied)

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

        gate.complete(GetFilesResult.Error.DirectoryNotFound)

        val expectedState = MainScreenState(
            currentDirectory = startDir,
            files = FilesState.Error(GetFilesResult.Error.DirectoryNotFound),
            manageStorage = ManageStorageResult.GRANTED
        )
        assertEquals(expectedState, viewModel.state.value)
    }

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
}
