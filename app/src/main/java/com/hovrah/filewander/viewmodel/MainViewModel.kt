package com.hovrah.filewander.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hovrah.filewander.data.filesystem.FileItem
import com.hovrah.filewander.data.filesystem.FileSystemManager
import com.hovrah.filewander.data.filesystem.GetFilesResult
import com.hovrah.filewander.data.filesystem.ManageStorageManager
import com.hovrah.filewander.data.filesystem.ManageStorageResult
import com.hovrah.filewander.di.StartDirectory
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject

sealed class FilesState {
    data object Loading : FilesState()
    data class Success(val files: List<FileItem>) : FilesState()
    data class Error(val error: GetFilesResult.Error) : FilesState()
}

data class MainScreenState(
    // по факту, значения связаны друг с другом и их можно закрыть в общем значении, чтобы предотвратить разбежности
    val currentDirectory: File,
    val files: FilesState,
    val manageStorage: ManageStorageResult,
    val sortType: SortType = SortType.NAME,
    val sortOrder: SortOrder = SortOrder.ASCENDING
)

enum class SortType { NAME, SIZE, DATE, EXTENSION }
enum class SortOrder { ASCENDING, DESCENDING }

@HiltViewModel // "замена viewmodel factory от hilt"
class MainViewModel @Inject constructor(
    private val fileSystemManager: FileSystemManager,
    private val manageStorageManager: ManageStorageManager,
    @StartDirectory startDirectory: File
) : ViewModel() {
    private val _state = MutableStateFlow(
        MainScreenState(currentDirectory = startDirectory, files = FilesState.Loading, manageStorage = manageStorageManager.checkExternalStorage())
    )
    val state = _state.asStateFlow()

    private var loadJob: Job? = null // для отмены корутины в openDirectory (см ниже)

    init {
        openDirectory(startDirectory) // открытие стартовой папки в начале
    }

    fun checkStorage() {
        val previous = _state.value.manageStorage
        val current = manageStorageManager.checkExternalStorage()

        if (current == previous) return // ничего не изменилось - не трогать экран

        _state.update { it.copy(manageStorage = current) } // при denied тоже показывать файлы, хоть и не все!
        openDirectory(_state.value.currentDirectory)// доступ изменился в любую сторону - обновить список
    }

    fun openDirectory(directory: File) {
        loadJob?.cancel() // чтобы не было состояния логической гонки, нужно отменять предыдущую загрузку,
        // как только начинается новая. Для этого задачу, которую возвращает launch,
        // надо хранить в поле, и перед запуском следующей вызывать у неё cancel()

        loadJob = viewModelScope.launch {

            _state.update { it.copy(currentDirectory = directory, files = FilesState.Loading) }

            // Получаем файлы
            val result = fileSystemManager.getFiles(directory)

            val newFilesState = when (result) {
                is GetFilesResult.Success -> FilesState.Success(sortFiles(result.files, _state.value.sortType, _state.value.sortOrder))
                is GetFilesResult.Error -> FilesState.Error(result)
            }

            _state.update { it.copy(currentDirectory = directory, files = newFilesState) }

        }
    }

    fun sortFiles(files: List<FileItem>, type: SortType, order: SortOrder): List<FileItem> {
        val byName = compareBy<FileItem> { it.name.lowercase() }

        val byType = when (type) { // по какому критерию
            SortType.NAME -> byName
            SortType.SIZE -> compareBy<FileItem> { it.size }.then(byName)
            SortType.DATE -> TODO()
            SortType.EXTENSION -> TODO()
        }

        // в каком порядке
        val directed = if (order == SortOrder.ASCENDING) byType else byType.reversed()

        // первыми будут папки
        val foldersFirst = compareBy<FileItem> { !it.isDirectory }.then(directed)

        return files.sortedWith(foldersFirst)
    }

    fun changeSort(type: SortType, order: SortOrder) { // для обновления способа сортировки
        _state.update { current ->
            val updatedFiles = when (val filesState = current.files) { // проверка на валидность файлов
                is FilesState.Success -> FilesState.Success(
                    sortFiles(filesState.files, type, order)
                )
                else -> filesState
            }
            current.copy(
                sortType = type,
                sortOrder = order,
                files = updatedFiles
            )
        }
    }

    fun clickFile(fileItem : FileItem){
        if (fileItem.isDirectory) openDirectory(fileItem.file)
    }

}