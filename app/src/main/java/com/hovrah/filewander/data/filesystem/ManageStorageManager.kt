package com.hovrah.filewander.data.filesystem

// менеджер для проверки состояния MANAGE_EXTERNAL_STORAGE
interface ManageStorageManager {
    fun checkExternalStorage() : ManageStorageResult
}