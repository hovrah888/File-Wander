package com.hovrah.filewander.di

import android.os.Environment
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.io.File

@Module //объявляет модуль, содержащий способы предоставления зависимостей
@InstallIn(SingletonComponent::class) // регистрирует модуль в компоненте приложения
object FileModule {

    @Provides
    @StartDirectory
    fun provideStartDirectory(): File {
        //return File("/storage/emulated/0/Android/data")
        return Environment.getExternalStorageDirectory()
    }

}