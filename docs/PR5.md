## Задание 5. Живые данные

[Запись экрана](https://github.com/Kirill3735/android-homework/blob/homework-5/docs/demo.mp4) · [Logcat](https://github.com/Kirill3735/android-homework/blob/homework-5/docs/logcat.txt)

На видео закрепляю Backend-37, возвращаюсь к списку и снова открываю карточку. Удаляю запись через Database Inspector. Сводка меняется, в карточке появляется кнопка возврата.

Поиск по имени выполняется с задержкой 350 мс. Фильтры и сортировка применяются вместе в Room. Погода обновляется раз в минуту при открытом списке.

В Logcat для prodDebug видны два обновления с интервалом в минуту. При повороте отсчёт продолжается. После сворачивания до возврата в приложение запросов нет.

```text
12-14 13:53:44.698 I/ServerSync( 5155): started orientation=1
12-14 13:53:47.232 I/ServerSync( 5155): list visible, next in 0 ms
12-14 13:53:47.232 I/ServerSync( 5155): list refresh
12-14 13:53:47.268 I/ServerSync( 5155): request MOSCOW
12-14 13:53:47.310 I/ServerSync( 5155): stopped rotation=true
12-14 13:53:47.400 I/ServerSync( 5155): started orientation=2
12-14 13:53:47.689 I/ServerSync( 5155): list visible, next in 59543 ms
12-14 13:53:52.418 I/ServerSync( 5155): stopped rotation=true
12-14 13:53:52.472 I/ServerSync( 5155): started orientation=1
12-14 13:53:52.877 I/ServerSync( 5155): list visible, next in 54355 ms
12-14 13:54:47.236 I/ServerSync( 5155): list refresh
12-14 13:54:47.240 I/ServerSync( 5155): request MOSCOW
12-14 13:54:50.342 I/ServerSync( 5155): stopped rotation=false
12-14 13:57:04.291 I/ServerSync( 5155): started orientation=1
12-14 13:57:04.804 I/ServerSync( 5155): list visible, next in 0 ms
12-14 13:57:04.804 I/ServerSync( 5155): list refresh
12-14 13:57:04.815 I/ServerSync( 5155): request MOSCOW
```

StateFlow во ViewModel объединяет данные Room с поиском, фильтрами и сортировкой. В Compose остаются положение прокрутки и состояние навигации. Одноразовые сообщения приходят через Channel, поэтому поворот их не повторяет.
