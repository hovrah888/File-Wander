package com.hovrah.filewander.viewmodel

import com.hovrah.filewander.data.filesystem.ConflictStrategy
import com.hovrah.filewander.data.filesystem.FileOperationResult
import com.hovrah.filewander.data.filesystem.FileSystemManager
import com.hovrah.filewander.data.filesystem.GetFilesResult
import java.io.File

// фейк для FileSystemManager
class FakeFileSystemManager : FileSystemManager {

    var getFilesHandler: suspend (File) -> GetFilesResult =
        { GetFilesResult.Success(emptyList()) } // правило на один вызов

    val requestedDirectories = mutableListOf<File>()   // кого просили открыть

    override suspend fun getFiles(directory: File): GetFilesResult {
        requestedDirectories.add(directory)
        return getFilesHandler(directory)
    }

    override suspend fun createDirectory(
        parent: File,
        name: String,
        conflictStrategy: ConflictStrategy
    ): FileOperationResult {
        TODO("Not yet implemented")
    }

    override suspend fun renameFile(
        file: File,
        newName: String,
        conflictStrategy: ConflictStrategy
    ): FileOperationResult {
        TODO("Not yet implemented")
    }

    override suspend fun moveFile(
        file: File,
        newDirectory: File,
        conflictStrategy: ConflictStrategy
    ): FileOperationResult {
        TODO("Not yet implemented")
    }

    override suspend fun deleteFile(file: File): FileOperationResult {
        TODO("Not yet implemented")
    }


}