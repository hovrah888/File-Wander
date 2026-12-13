package com.hovrah.filewander.data.filesystem

import android.os.Environment
import jakarta.inject.Inject

// реализация
class LocalManageStorageManager @Inject constructor() : ManageStorageManager { // тоже нужен @Inject constructor(), чтобы hilt понимал, как создавать объект
    override fun checkExternalStorage() : ManageStorageResult =
        if (Environment.isExternalStorageManager()) { // для Environment.isExternalStorageManager() обязателен minSdk 30!!!
           ManageStorageResult.GRANTED
        } else {
            ManageStorageResult.DENIED
        }
}