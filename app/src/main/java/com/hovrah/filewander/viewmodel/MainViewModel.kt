package com.hovrah.filewander.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hovrah.filewander.data.filesystem.FileItem
import com.hovrah.filewander.data.filesystem.FileSystemManager
import com.hovrah.filewander.data.filesystem.GetFilesResult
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
)

@HiltViewModel // "замена viewmodel factory от hilt"
class MainViewModel @Inject constructor(
    private val fileSystemManager: FileSystemManager,
    @StartDirectory startDestination: File
) : ViewModel() {
    private val _state = MutableStateFlow<MainScreenState>(
        MainScreenState(currentDirectory = startDestination, files = FilesState.Loading)
    )
    val state = _state.asStateFlow()

    private var loadJob: Job? = null // для отмены корутины в openDirectory (см ниже)

    init {
        openDirectory(startDestination) // открытие стартовой папки в начале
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
                is GetFilesResult.Success -> FilesState.Success(result.files)
                is GetFilesResult.Error -> FilesState.Error(result)
            }

            _state.update { it.copy(currentDirectory = directory, files = newFilesState) }

        }
    }

}