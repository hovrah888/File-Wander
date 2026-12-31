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
    val sortOrder: SortOrder = SortOrder.ASCENDING,

    // стеки для истории навигации
    val backStack: List<File> = emptyList(),
    val frontStack: List<File> = emptyList()
) {
    val canGoBack: Boolean get() = backStack.isNotEmpty()
    val canGoForward: Boolean get() = frontStack.isNotEmpty()
}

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
        loadDirectory(startDirectory) // открытие стартовой папки в начале без записи в историю
    }


    // вынесение логики для "разделения по обязанностям"
    private fun loadDirectory(directory: File){
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(files = FilesState.Loading) } // только files (currentDirectory из обоих update внутри launch уходит, к моменту загрузки он уже выставлен)
            val result = fileSystemManager.getFiles(directory)
            val newFilesState = when (result) {
                is GetFilesResult.Success -> FilesState.Success(sortFiles(result.files, _state.value.sortType, _state.value.sortOrder))
                is GetFilesResult.Error -> FilesState.Error(result)
            }
            _state.update { it.copy(files = newFilesState) } // тоже только files
        }
    }

    // функция проверки доступа к хранилищу
    fun checkStorage() { // вызывает только loadDirectory, без обновления стеков
        val previous = _state.value.manageStorage
        val current = manageStorageManager.checkExternalStorage()

        if (current == previous) return // ничего не изменилось - не трогать экран

        _state.update { it.copy(manageStorage = current) } // при denied тоже показывать файлы, хоть и не все!

        loadDirectory(_state.value.currentDirectory) // доступ изменился в любую сторону - обновить список без влияния на историю
    }

    fun openDirectory(directory: File) { // стеки + loadDirectory
        val current = _state.value.currentDirectory
        if (directory == current) return

        _state.update {
            it.copy(
                currentDirectory = directory,
                backStack = it.backStack + current,
                frontStack = emptyList()
            )
        }
        loadDirectory(directory)
    }

    fun goBack() { // стеки + loadDirectory
        val previous = _state.value.backStack.lastOrNull() ?: return // посмотреть верхний

        _state.update {
            it.copy(
                currentDirectory = previous,
                backStack = it.backStack.dropLast(1), // аналог pop
                frontStack = it.frontStack + it.currentDirectory // аналог push
            )
        }
        loadDirectory(previous)
    }
    fun goForward() { // стеки + loadDirectory
        val next = _state.value.frontStack.lastOrNull() ?: return

        _state.update {
            it.copy(
                currentDirectory = next,
                backStack = it.backStack + it.currentDirectory,
                frontStack = it.frontStack.dropLast(1)
            )
        }
        loadDirectory(next)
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