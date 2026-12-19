package com.hovrah.filewander.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hovrah.filewander.data.filesystem.FileItem
import com.hovrah.filewander.data.filesystem.GetFilesResult
import com.hovrah.filewander.ui.theme.FileWanderTheme
import com.hovrah.filewander.viewmodel.FilesState
import java.io.File

// контейнер (сетка) в котором будут находиться файлы
@Composable
fun FileItemContainer(
    files: FilesState,
    modifier: Modifier = Modifier,
    onDismissError: () -> Unit = {}
) {
    when (files) {
        is FilesState.Success -> {
            if (files.files.isNotEmpty()) {
                LazyVerticalGrid( // ленивый контейнер для сетки
                    columns = GridCells.Adaptive(minSize = 120.dp),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = modifier
                ) {
                    items(items = files.files, key = { it.file.path }) { item ->
                        FileItemTile(
                            fileItem = item,
                            onClick = {}
                        )
                    }
                }
            } else {
                Box(
                    modifier = modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Folder is empty")
                }
            }
        }
        is FilesState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Text(text = "Loading your files...")
                }
            }
        }
        is FilesState.Error -> {
            val errorMessage = when (files.error) {
                is GetFilesResult.Error.DirectoryNotFound -> "Folder not found"
                is GetFilesResult.Error.PermissionDenied -> "Permission denied"
                is GetFilesResult.Error.NotADirectory -> "Current path is not a folder"
                is GetFilesResult.Error.Unknown -> "Unknown error"
            }

            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(text = errorMessage)
            }

            AlertDialog(
                onDismissRequest = onDismissError,
                title = { Text(text = "Error") },
                text = { Text(text = errorMessage) },
                confirmButton = {
                    TextButton(onClick = onDismissError) {
                        Text(text = "Ok")
                    }
                }
            )
        }
    }
}

// превью
@Preview(showBackground = true)
@Composable
private fun FileItemContainerPreview() {
    val sampleFiles = listOf(
        FileItem(
            file = File("/storage/emulated/0/Documents"),
            name = "Documents",
            size = 0L,
            extension = "",
            lastModified = 0L,
            isDirectory = true
        ),
        FileItem(
            file = File("/storage/emulated/0/Download"),
            name = "Download",
            size = 0L,
            extension = "",
            lastModified = 0L,
            isDirectory = true
        ),
        FileItem(
            file = File("/storage/emulated/0/Pictures/photo.jpg"),
            name = "photo.jpg",
            size = 1024L,
            extension = "jpg",
            lastModified = 0L,
            isDirectory = false
        ),
        FileItem(
            file = File("/storage/emulated/0/Documents/report.pdf"),
            name = "report.pdf",
            size = 2048L,
            extension = "pdf",
            lastModified = 0L,
            isDirectory = false
        ),
        FileItem(
            file = File("/storage/emulated/0/Music/song.mp3"),
            name = "song.mp3",
            size = 4096L,
            extension = "mp3",
            lastModified = 0L,
            isDirectory = false
        )
    )

    FileWanderTheme {
        FileItemContainer(
            files = FilesState.Error(GetFilesResult.Error.PermissionDenied)
        )
    }
}
