package com.hovrah.filewander.di
import javax.inject.Qualifier

// квалификаторы нужны, чтобы hilt мог различить, какой именно экземпляр/реализация класса/интерфейса нужен

@Qualifier
@Retention(AnnotationRetention.BINARY) // определяет, что аннотация сохраняется в скомпилированном коде.
annotation class IoDispatcher

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher
