package com.hovrah.filewander.data.filesystem

import com.hovrah.filewander.di.DefaultDispatcher
import com.hovrah.filewander.di.IoDispatcher
import jakarta.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Files.createDirectory
import java.nio.file.FileAlreadyExistsException
import java.nio.file.NoSuchFileException
import java.nio.file.AccessDeniedException
import java.nio.file.FileVisitResult
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

// extension-функция для перезаписи "сырого" File -> FileItem
fun File.toFileItem(): FileItem {
    val isDir = this.isDirectory
    return FileItem(
        file = this,
        name = this.name,
        size = if (isDir) 0L else this.length(), // для директорий длина обычно не определена
        extension = if (isDir) "" else this.extension, // расширение файла
        lastModified = this.lastModified(), // время последнего изменения
        isDirectory = isDir
    )
}
const val MAX_NAME_LENGTH = 40
// реализация интерфейса FileSystemManager внутри соответственного класса
class LocalFileSystemManager @Inject constructor( // пометка на конструкторе для Hilt, чтобы он знал какой диспетчер точно передать, а не просто условный CoroutineDispatcher
    @IoDispatcher private val dispatcher: CoroutineDispatcher,
    ) : FileSystemManager {
    private fun isValidName(name : String) : Boolean {
        val isInvalid = name.contains("/")
                || name == "."
                || name == ".."
                || name.length >= MAX_NAME_LENGTH
                || name.isBlank()
        return isInvalid
    }
    override suspend fun getFiles(directory: File): GetFilesResult = withContext(dispatcher) {
        if (!directory.exists()) {
            return@withContext GetFilesResult.Error.DirectoryNotFound
        }
        if (!directory.isDirectory) {
            return@withContext GetFilesResult.Error.NotADirectory
        }
        if (!directory.canRead()) {
            return@withContext GetFilesResult.Error.PermissionDenied
        }
        val filesArray = directory.listFiles()
            ?: return@withContext GetFilesResult.Error.Unknown("Failed to list files in directory")


        val fileItems = filesArray.map { it.toFileItem() }

        GetFilesResult.Success(fileItems)
    }

    override suspend fun createDirectory(
        parent: File,
        name: String,
        conflictStrategy: ConflictStrategy
    ): FileOperationResult = withContext(dispatcher) {
        if (!parent.exists()){
            return@withContext FileOperationResult.Error.FileNotFound
        }
        if (parent.isFile){
            return@withContext FileOperationResult.Error.NotADirectory
        }
        if (!parent.canWrite()){
            return@withContext FileOperationResult.Error.PermissionDenied
        }
        if (isValidName(name)) return@withContext FileOperationResult.Error.InvalidNewName
//        if (parent.usableSpace == 0L) {
//            return@withContext FileOperationResult.Error.NotEnoughSpace
//        }

        val targetDir = File(parent, name)

        if (targetDir.exists()) {
            when (conflictStrategy) {
                ConflictStrategy.FAIL_IF_EXISTS -> {
                    return@withContext FileOperationResult.Error.DestinationExists
                }
                // пока без OVERWRITE и LEAVE_BOTH
                else -> {}
            }
        }

        // повторные проверки того же самого тут ДОПУСТИМЫ
        // ведь ФС может измениться между проверкой и использованием, по факту race condition,
        // или другими словами TOCTOU (Time Of Check To Time Of Use).
        return@withContext try {
            val createdPath = createDirectory(targetDir.toPath())
            FileOperationResult.Success(createdPath.toFile())
        } catch (e: FileAlreadyExistsException) {
            FileOperationResult.Error.DestinationExists
        } catch (e: NoSuchFileException) {
            FileOperationResult.Error.FileNotFound
        } catch (e: AccessDeniedException) {
            FileOperationResult.Error.PermissionDenied
        } catch (e: IOException) {
            // IOException может означать NotEnoughSpace
            if (e.message?.contains("No space left", ignoreCase = true) == true) {
                FileOperationResult.Error.NotEnoughSpace
            } else {
                FileOperationResult.Error.Unknown(e.message ?: "Failed to create directory")
            }
        }
    }

    override suspend fun renameFile(
        file: File,
        newName: String,
        conflictStrategy: ConflictStrategy
    ): FileOperationResult = withContext(dispatcher) {
        if (!file.exists()) {
            return@withContext FileOperationResult.Error.FileNotFound
        }

        if (isValidName(newName)) return@withContext FileOperationResult.Error.InvalidNewName

        if (file.name == newName) {
            return@withContext FileOperationResult.Success(file)
        }
        val parent = file.parentFile ?: return@withContext FileOperationResult.Error.FileNotFound // родитель может вернуть null, если это корневая директория, или относительный путь без указания папки
        if (!parent.canWrite()) {
            return@withContext FileOperationResult.Error.PermissionDenied
        }

        val targetFile = File(parent, newName)

        if (targetFile.exists()){
            when (conflictStrategy) {
                ConflictStrategy.FAIL_IF_EXISTS -> {
                    return@withContext FileOperationResult.Error.DestinationExists
                }
                // пока без OVERWRITE и LEAVE_BOTH
                else -> {}
            }
        }

        return@withContext try {
            val movedPath = Files.move(file.toPath(), targetFile.toPath()) // тут третий необязательный параметр - список опций, управляющих поведением при перемещении
            FileOperationResult.Success(movedPath.toFile())
        } catch (e: FileAlreadyExistsException) {
            FileOperationResult.Error.DestinationExists
        } catch (e: NoSuchFileException) {
            FileOperationResult.Error.FileNotFound
        } catch (e: AccessDeniedException) {
            FileOperationResult.Error.PermissionDenied
        } catch (e: IOException) {
            FileOperationResult.Error.Unknown(e.message ?: "Failed to rename file")
        }
    }

    override suspend fun moveFile(
        file: File,
        newDirectory: File,
        conflictStrategy: ConflictStrategy
    ): FileOperationResult = withContext(dispatcher) {
        if (!file.exists()) {
            return@withContext FileOperationResult.Error.FileNotFound
        }

        if (!newDirectory.exists()) {
            return@withContext FileOperationResult.Error.DestinationNotFound
        }

        if (!newDirectory.isDirectory) {
            return@withContext FileOperationResult.Error.NotADirectory
        }

        val targetDirPath = try {
            newDirectory.toPath().toRealPath()
        } catch (e: IOException) {
            return@withContext FileOperationResult.Error.Unknown(e.message ?: "Failed to resolve destination path")
        }

        if (file.isDirectory) {
            try {
                val sourcePath = file.toPath().toRealPath()
                if (targetDirPath.startsWith(sourcePath)) { // проверка на вложенность в самого себя
                    return@withContext FileOperationResult.Error.MovingDirectoryIntoItself
                }
            } catch (e: IOException) { // toRealPath может выдавать IOException, поэтому его отлавливаем
                return@withContext FileOperationResult.Error.Unknown(e.message ?: "Failed to resolve directory path")
            }
        }

        val parent = file.parentFile
        if ((parent != null && !parent.canWrite()) || !newDirectory.canWrite()) {
            return@withContext FileOperationResult.Error.PermissionDenied
        }

        if (parent != null) {
            try {
                if (parent.toPath().toRealPath() == targetDirPath) {
                    return@withContext FileOperationResult.Success(file)
                }
            } catch (e: IOException) {
                return@withContext FileOperationResult.Error.Unknown(
                    e.message ?: "Failed to resolve parent path"
                )
            }
        }


        val targetFile = File(newDirectory, file.name)

        if (targetFile.exists()) {
            when (conflictStrategy) {
                ConflictStrategy.FAIL_IF_EXISTS -> {
                    return@withContext FileOperationResult.Error.DestinationExists
                }
                // пока без OVERWRITE и LEAVE_BOTH
                else -> {}
            }
        }

        return@withContext try {
            val movedPath = Files.move(file.toPath(), targetFile.toPath())
            FileOperationResult.Success(movedPath.toFile())
        } catch (e: FileAlreadyExistsException) {
            FileOperationResult.Error.DestinationExists
        } catch (e: NoSuchFileException) {
            FileOperationResult.Error.FileNotFound
        } catch (e: AccessDeniedException) {
            FileOperationResult.Error.PermissionDenied
        } catch (e: IOException) {
            FileOperationResult.Error.Unknown(e.message ?: "Failed to move file")
        }
    }

    override suspend fun deleteFile(file: File): FileOperationResult = withContext(dispatcher) {
        if (!file.exists()) {
            return@withContext FileOperationResult.Error.FileNotFound
        }

        // обход и очистка всех файлов снизу вверх (walkFileTree)
        return@withContext try {                        // в аргументе visitor создан АНОНИМНЫЙ ОБЪЕКТ! по факту, заводить отдельный класс будет избыточно, поэтому можно сделать так
            Files.walkFileTree(file.toPath(), object : SimpleFileVisitor<Path>() {
                override fun visitFile(path: Path, attrs: BasicFileAttributes): FileVisitResult {
                    Files.delete(path) // этот метод умеет бросать AccessDeniedException
                    //path.toFile().delete() // для теста! при этом случае delete вернет просто false
                    return FileVisitResult.CONTINUE
                }

                override fun postVisitDirectory(dir: Path, exc: IOException?): FileVisitResult {
                    if (exc != null) throw exc
                    Files.delete(dir)
                    return FileVisitResult.CONTINUE
                }
            })
            FileOperationResult.SuccessDeleting
        } catch (e: NoSuchFileException) {
            FileOperationResult.Error.FileNotFound
        } catch (e: AccessDeniedException) {
            FileOperationResult.Error.PermissionDenied
        } catch (e: IOException) {
            FileOperationResult.Error.Unknown(e.message ?: "Failed to delete file")
        }
    }
}