package com.hovrah.filewander.viewmodel

import com.hovrah.filewander.data.filesystem.GetFilesResult
import com.hovrah.filewander.data.filesystem.ManageStorageResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

class MainViewModelNavigationTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `goBack and goForward move directories between backStack and frontStack`() = runTest {
        val (viewModel, fake, _, startDir) = createLoadedViewModel()
        val dirA = File("/storage/emulated/0/A")
        val dirB = File("/storage/emulated/0/B")

        viewModel.openDirectory(dirA)
        viewModel.openDirectory(dirB)

        assertEquals(dirB, viewModel.state.value.currentDirectory)
        assertEquals(listOf(startDir, dirA), viewModel.state.value.backStack)
        assertEquals(emptyList<File>(), viewModel.state.value.frontStack)
        assertTrue(viewModel.state.value.canGoBack)
        assertFalse(viewModel.state.value.canGoForward)

        viewModel.goBack()

        assertEquals(dirA, viewModel.state.value.currentDirectory)
        assertEquals(listOf(startDir), viewModel.state.value.backStack)
        assertEquals(listOf(dirB), viewModel.state.value.frontStack)
        assertTrue(viewModel.state.value.canGoBack)
        assertTrue(viewModel.state.value.canGoForward)

        viewModel.goBack()

        assertEquals(startDir, viewModel.state.value.currentDirectory)
        assertEquals(emptyList<File>(), viewModel.state.value.backStack)
        assertEquals(listOf(dirB, dirA), viewModel.state.value.frontStack)
        assertFalse(viewModel.state.value.canGoBack)
        assertTrue(viewModel.state.value.canGoForward)

        viewModel.goForward()

        assertEquals(dirA, viewModel.state.value.currentDirectory)
        assertEquals(listOf(startDir), viewModel.state.value.backStack)
        assertEquals(listOf(dirB), viewModel.state.value.frontStack)

        viewModel.goForward()

        assertEquals(dirB, viewModel.state.value.currentDirectory)
        assertEquals(listOf(startDir, dirA), viewModel.state.value.backStack)
        assertEquals(emptyList<File>(), viewModel.state.value.frontStack)

        assertEquals(listOf(dirA, dirB, dirA, startDir, dirA, dirB), fake.requestedDirectories)
    }

    @Test
    fun `goBack does nothing when backStack is empty`() = runTest {
        val (viewModel, fake, _, startDir) = createLoadedViewModel()

        viewModel.goBack()

        assertEquals(startDir, viewModel.state.value.currentDirectory)
        assertEquals(emptyList<File>(), fake.requestedDirectories)
    }

    @Test
    fun `goForward does nothing when frontStack is empty`() = runTest {
        val (viewModel, fake, _, startDir) = createLoadedViewModel()

        viewModel.goForward()

        assertEquals(startDir, viewModel.state.value.currentDirectory)
        assertEquals(emptyList<File>(), fake.requestedDirectories)
    }

    @Test
    fun `openDirectory clears frontStack and ignores opening currentDirectory`() = runTest {
        val (viewModel, fake, _, startDir) = createLoadedViewModel()
        val dirA = File("/storage/emulated/0/A")
        val dirB = File("/storage/emulated/0/B")
        val dirC = File("/storage/emulated/0/C")

        viewModel.openDirectory(dirA)
        viewModel.openDirectory(dirB)
        viewModel.goBack()
        fake.requestedDirectories.clear()

        viewModel.openDirectory(dirA)
        assertEquals(emptyList<File>(), fake.requestedDirectories)
        assertEquals(listOf(startDir), viewModel.state.value.backStack)
        assertEquals(listOf(dirB), viewModel.state.value.frontStack)

        viewModel.openDirectory(dirC)
        assertEquals(dirC, viewModel.state.value.currentDirectory)
        assertEquals(listOf(startDir, dirA), viewModel.state.value.backStack)
        assertEquals(emptyList<File>(), viewModel.state.value.frontStack)
        assertEquals(listOf(dirC), fake.requestedDirectories)
    }

    @Test
    fun `checkStorage reloads current directory without changing navigation stacks`() = runTest {
        val (viewModel, fake, manageStorageFake, startDir) = createLoadedViewModel(
            initialStorage = ManageStorageResult.DENIED
        )
        val dirA = File("/storage/emulated/0/A")
        val dirB = File("/storage/emulated/0/B")

        viewModel.openDirectory(dirA)
        viewModel.openDirectory(dirB)
        viewModel.goBack()
        fake.requestedDirectories.clear()

        fake.getFilesHandler = { GetFilesResult.Success(emptyList()) }
        manageStorageFake.result = ManageStorageResult.GRANTED

        viewModel.checkStorage()

        assertEquals(listOf(dirA), fake.requestedDirectories)
        assertEquals(dirA, viewModel.state.value.currentDirectory)
        assertEquals(listOf(startDir), viewModel.state.value.backStack)
        assertEquals(listOf(dirB), viewModel.state.value.frontStack)
        assertEquals(ManageStorageResult.GRANTED, viewModel.state.value.manageStorage)
    }

    @Test
    fun `goBack from directory with error loads previous directory and pushes error directory to frontStack`() = runTest {
        val (viewModel, fake, _, startDir) = createLoadedViewModel()
        val errorDir = File("/storage/emulated/0/Restricted")
        val previousFiles = listOf(testFileItem("notes.txt", size = 18L))

        fake.getFilesHandler = { dir ->
            if (dir == errorDir) GetFilesResult.Error.PermissionDenied
            else GetFilesResult.Success(previousFiles)
        }

        viewModel.openDirectory(errorDir)
        assertEquals(errorDir, viewModel.state.value.currentDirectory)
        assertEquals(FilesState.Error(GetFilesResult.Error.PermissionDenied), viewModel.state.value.files)
        assertEquals(listOf(startDir), viewModel.state.value.backStack)

        viewModel.goBack()

        assertEquals(startDir, viewModel.state.value.currentDirectory)
        assertEquals(FilesState.Success(previousFiles), viewModel.state.value.files)
        assertEquals(emptyList<File>(), viewModel.state.value.backStack)
        assertEquals(listOf(errorDir), viewModel.state.value.frontStack)
    }
}
