## Про MANAGE_EXTERNAL_STORAGE
Без разрешения папки видны, а файлы нет. Приложение не получило ошибки: оно получило Success с урезанным списком. Система молча скрыла чужие файлы.
Строки <uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" /> в манифесте недостаточно. Объявление разрешения лишь делает приложение видимым в списке «Доступ ко всем файлам» в настройках. Само разрешение выдаёт пользователь. Команда adb shell appops set com.hovrah.filewander MANAGE_EXTERNAL_STORAGE allow как раз эмулирует это действие пользователя, чтобы не ходить по настройкам.
После выдачи разрешения всё работает: расширения, размеры, файлы разных типов.

## minSdk 30
MANAGE_EXTERNAL_STORAGE и Environment.isExternalStorageManager() появились ровно в API 30. Не нужно проверять Build.VERSION.SDK_INT >= Build.VERSION_CODES.R и не будет риска NoSuchMethodError на старых устройствах.
ManageStorageManager сводится к одной строке и ему даже не нужен Context

## Decisions:
- The application uses minsdk 30!
- OVERWRITE and LEAVE_BOTH are deferred (two tests in @Ignore), moving between partitions is not tested on the device, links are not checked when deleting, path protection is at the Recycle Bin level, FileNotFound when a file disappears during a bypass
