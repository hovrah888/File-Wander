package com.hovrah.filewander.di
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

@Module //объявляет модуль, содержащий способы предоставления зависимостей
@InstallIn(SingletonComponent::class) // регистрирует модуль в компоненте приложения (действует во время всего выполнения SingletonComponent)
object DispatchersModule {

    @Provides // для функции, которая создает объект (Dispatchers.IO)
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher {
        return Dispatchers.IO
    }

    @Provides // для функции, которая создает объект (Dispatchers.Default)
    @DefaultDispatcher
    fun provideDefaultDispatcher(): CoroutineDispatcher {
        return Dispatchers.Default
    }
}
