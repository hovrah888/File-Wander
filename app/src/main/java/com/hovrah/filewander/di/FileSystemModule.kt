package com.hovrah.filewander.di

import com.hovrah.filewander.data.filesystem.FileSystemManager
import com.hovrah.filewander.data.filesystem.LocalFileSystemManager
import com.hovrah.filewander.data.filesystem.LocalManageStorageManager
import com.hovrah.filewander.data.filesystem.ManageStorageManager
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import jakarta.inject.Singleton

@Module //объявляет модуль, содержащий способы предоставления зависимостей
@InstallIn(SingletonComponent::class) // регистрирует модуль в компоненте приложения (действует во время всего выполнения SingletonComponent)
abstract class FileSystemModule {

    @Binds // binds используется для абстрактных функций для интерфейсов и ничего не создает сама
    // то есть, тут объявляется соответствие:  FileSystemManager(интерфейс) - LocalFileSystemManager(реализация)
    // когда просят `FileSystemManager`, дать `LocalFileSystemManager`. А создавать `LocalFileSystemManager` Hilt будет по его `@Inject constructor`

    @Singleton // один экземпляр на весь контейнер и отдавать его всем
    abstract fun bindFileSystemManager(impl: LocalFileSystemManager): FileSystemManager


    // то же самое для интерфейса ManageStorageManager
    @Binds
    @Singleton
    abstract fun bindManageStorageManager(
        impl: LocalManageStorageManager
    ): ManageStorageManager
}