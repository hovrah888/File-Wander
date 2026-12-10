package com.hovrah.filewander

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp //обязательный класс. создаёт корневой контейнер. Без него Hilt не работает (класс нужно прописать в манифесте).
// нужно прописать его в манифесте
class FileWanderApp : Application()