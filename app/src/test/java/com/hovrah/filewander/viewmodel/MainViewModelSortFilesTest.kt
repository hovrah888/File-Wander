package com.hovrah.filewander.viewmodel

import com.hovrah.filewander.data.filesystem.GetFilesResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

class MainViewModelSortFilesTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `openDirectory sorts files with folders first and by NAME ASCENDING by default`() = runTest {
        val (viewModel, fake, _, _) = createLoadedViewModel()
        val fileB = testFileItem("b.txt", size = 100L)
        val dirZ = testFileItem("Zeta", isDirectory = true)
        val fileA = testFileItem("A.txt", size = 200L)
        val dirA = testFileItem("alpha", isDirectory = true)

        fake.getFilesHandler = { GetFilesResult.Success(listOf(fileB, dirZ, fileA, dirA)) }
        viewModel.openDirectory(File("/storage/emulated/0/Documents"))

        val state = viewModel.state.value
        assertEquals(SortType.NAME, state.sortType)
        assertEquals(SortOrder.ASCENDING, state.sortOrder)
        assertEquals(
            FilesState.Success(listOf(dirA, dirZ, fileA, fileB)),
            state.files
        )
    }

    @Test
    fun `changeSort sorts by NAME DESCENDING keeping folders first`() = runTest {
        val (viewModel, fake, _, _) = createLoadedViewModel()
        val fileB = testFileItem("b.txt", size = 100L)
        val dirZ = testFileItem("Zeta", isDirectory = true)
        val fileA = testFileItem("A.txt", size = 200L)
        val dirA = testFileItem("alpha", isDirectory = true)

        fake.getFilesHandler = { GetFilesResult.Success(listOf(fileB, dirZ, fileA, dirA)) }
        viewModel.openDirectory(File("/storage/emulated/0/Documents"))
        fake.requestedDirectories.clear()

        viewModel.changeSort(SortType.NAME, SortOrder.DESCENDING)

        val state = viewModel.state.value
        assertEquals(emptyList<File>(), fake.requestedDirectories)
        assertEquals(SortType.NAME, state.sortType)
        assertEquals(SortOrder.DESCENDING, state.sortOrder)
        assertEquals(
            FilesState.Success(listOf(dirZ, dirA, fileB, fileA)),
            state.files
        )
    }

    @Test
    fun `changeSort sorts by SIZE ASCENDING with folders first and name tie-breaker`() = runTest {
        val (viewModel, fake, _, _) = createLoadedViewModel()
        val dirZ = testFileItem("Zeta", isDirectory = true)
        val dirA = testFileItem("alpha", isDirectory = true)
        val big = testFileItem("big.zip", size = 500L)
        val sameB = testFileItem("same_b.txt", size = 100L)
        val sameA = testFileItem("same_a.txt", size = 100L)
        val tiny = testFileItem("tiny.txt", size = 10L)

        fake.getFilesHandler = { GetFilesResult.Success(listOf(big, dirZ, sameB, tiny, dirA, sameA)) }
        viewModel.openDirectory(File("/storage/emulated/0/Documents"))

        viewModel.changeSort(SortType.SIZE, SortOrder.ASCENDING)

        val state = viewModel.state.value
        assertEquals(SortType.SIZE, state.sortType)
        assertEquals(SortOrder.ASCENDING, state.sortOrder)
        assertEquals(
            FilesState.Success(listOf(dirA, dirZ, tiny, sameA, sameB, big)),
            state.files
        )
    }

    @Test
    fun `changeSort sorts by SIZE DESCENDING keeping folders first`() = runTest {
        val (viewModel, fake, _, _) = createLoadedViewModel()
        val dirZ = testFileItem("Zeta", isDirectory = true)
        val dirA = testFileItem("alpha", isDirectory = true)
        val big = testFileItem("big.zip", size = 500L)
        val medium = testFileItem("medium.txt", size = 100L)
        val tiny = testFileItem("tiny.txt", size = 10L)

        fake.getFilesHandler = { GetFilesResult.Success(listOf(tiny, dirA, big, dirZ, medium)) }
        viewModel.openDirectory(File("/storage/emulated/0/Documents"))

        viewModel.changeSort(SortType.SIZE, SortOrder.DESCENDING)

        val state = viewModel.state.value
        assertEquals(SortType.SIZE, state.sortType)
        assertEquals(SortOrder.DESCENDING, state.sortOrder)
        assertEquals(
            FilesState.Success(listOf(dirZ, dirA, big, medium, tiny)),
            state.files
        )
    }

    @Test
    fun `changeSort during Loading updates sort options and applies them when loading finishes`() = runTest {
        val (viewModel, _, _, gate, _) = createSuspendedViewModel()
        val dir = testFileItem("Folder", isDirectory = true)
        val small = testFileItem("small.txt", size = 10L)
        val big = testFileItem("big.zip", size = 500L)

        viewModel.changeSort(SortType.SIZE, SortOrder.DESCENDING)

        assertEquals(FilesState.Loading, viewModel.state.value.files)
        assertEquals(SortType.SIZE, viewModel.state.value.sortType)
        assertEquals(SortOrder.DESCENDING, viewModel.state.value.sortOrder)

        gate.complete(GetFilesResult.Success(listOf(small, big, dir)))

        assertEquals(
            FilesState.Success(listOf(dir, big, small)),
            viewModel.state.value.files
        )
    }
}
