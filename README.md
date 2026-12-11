## Про MANAGE_EXTERNAL_STORAGE
Без разрешения папки видны, а файлы нет. Приложение не получило ошибки: оно получило Success с урезанным списком. Система молча скрыла чужие файлы.
Строки <uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" /> в манифесте недостаточно. Объявление разрешения лишь делает приложение видимым в списке «Доступ ко всем файлам» в настройках. Само разрешение выдаёт пользователь. Команда adb shell appops set com.hovrah.filewander MANAGE_EXTERNAL_STORAGE allow как раз эмулирует это действие пользователя, чтобы не ходить по настройкам.
После выдачи разрешения всё работает: расширения, размеры, файлы разных типов.

## Decisions:
- The application uses minsdk 26, because it requires java.nio.file
- OVERWRITE and LEAVE_BOTH are deferred (two tests in @Ignore), moving between partitions is not tested on the device, links are not checked when deleting, path protection is at the Recycle Bin level, FileNotFound when a file disappears during a bypass
