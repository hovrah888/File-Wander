package com.hovrah.filewander.viewmodel

import com.hovrah.filewander.data.filesystem.GetFilesResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

class MainViewModelClickFileTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `clickFile opens directory when clicked item is a directory`() = runTest {
        val (viewModel, fake, _, _) = createLoadedViewModel()
        val folder = testFileItem("Documents", isDirectory = true)
        val expectedFiles = listOf(testFileItem("notes.txt", size = 18L))
        fake.getFilesHandler = { GetFilesResult.Success(expectedFiles) }

        viewModel.clickFile(folder)

        assertEquals(listOf(folder.file), fake.requestedDirectories)
        assertEquals(folder.file, viewModel.state.value.currentDirectory)
        assertEquals(FilesState.Success(expectedFiles), viewModel.state.value.files)
    }

    @Test
    fun `clickFile does nothing when clicked item is a file`() = runTest {
        val (viewModel, fake, _, startDir) = createLoadedViewModel()
        val regularFile = testFileItem("notes.txt", size = 18L, isDirectory = false)

        viewModel.clickFile(regularFile)

        assertEquals(emptyList<File>(), fake.requestedDirectories)
        assertEquals(startDir, viewModel.state.value.currentDirectory)
    }
}
