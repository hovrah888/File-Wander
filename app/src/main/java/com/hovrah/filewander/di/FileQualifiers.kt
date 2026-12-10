package com.hovrah.filewander.di

import javax.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.BINARY) // определяет, что аннотация сохраняется в скомпилированном коде.
annotation class StartDirectory