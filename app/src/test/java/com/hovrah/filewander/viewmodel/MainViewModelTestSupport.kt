package com.hovrah.filewander.viewmodel

import com.hovrah.filewander.data.filesystem.FileItem
import com.hovrah.filewander.data.filesystem.GetFilesResult
import com.hovrah.filewander.data.filesystem.ManageStorageResult
import kotlinx.coroutines.CompletableDeferred
import java.io.File

internal data class Setup(
    val viewModel: MainViewModel,
    val fake: FakeFileSystemManager,
    val manageStorageFake: FakeManageStorageManager,
    val gate: CompletableDeferred<GetFilesResult>,
    val startDir: File,
)

internal data class LoadedSetup(
    val viewModel: MainViewModel,
    val fake: FakeFileSystemManager,
    val manageStorageFake: FakeManageStorageManager,
    val startDir: File,
)

// помощник с затвором (gate)
internal fun createSuspendedViewModel(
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
internal fun createLoadedViewModel(
    startDir: File = File("/storage/emulated/0"),
    initialStorage: ManageStorageResult = ManageStorageResult.GRANTED
): LoadedSetup {
    val fake = FakeFileSystemManager()
    val manageStorageFake = FakeManageStorageManager(initialStorage)
    val viewModel = MainViewModel(fake, manageStorageFake, startDir)
    fake.requestedDirectories.clear() // стартовый запрос не мешает тестам перехода
    return LoadedSetup(viewModel, fake, manageStorageFake, startDir)
}

internal fun testFileItem(
    name: String,
    size: Long = 0L,
    isDirectory: Boolean = false
) = FileItem(
    file = File("/storage/emulated/0/Documents/$name"),
    name = name,
    size = size,
    extension = if (isDirectory) "" else name.substringAfterLast('.', ""),
    lastModified = 1000L,
    isDirectory = isDirectory
)
