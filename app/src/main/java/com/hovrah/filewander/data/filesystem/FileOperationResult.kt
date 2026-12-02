package com.hovrah.filewander.data.filesystem

import java.io.File

// состояние для результата работы над файлом
sealed class FileOperationResult{

    data class Success(val file : File) : FileOperationResult()

    data object SuccessDeleting : FileOperationResult() // успех конкретно для удаления  

    // вложенный sealed class для видов ошибок
    sealed class Error : FileOperationResult() {
        data object FileNotFound : Error()
        data object DestinationNotFound : Error()
        data object PermissionDenied : Error()
        data object DestinationExists : Error()
        data object NotADirectory : Error()
        data object MovingDirectoryIntoItself : Error()
        data object OverwriteNotSupported : Error() // пока временное решение для перезаписи папок и файлов разных типов
        data object InvalidNewName : Error()
        data object NotEnoughSpace: Error()
        data class Unknown(val message : String) : Error()
    }
}