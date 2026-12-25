<div align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="96" alt="Иконка Soclefa" />
  <h1>Soclefa</h1>
  <p>Локальный музыкальный плеер для Android без интернета, рекламы и лишних зависимостей.</p>

  <p>
    <a href="https://github.com/Cawird/Soclefa/actions/workflows/android.yml"><img src="https://github.com/Cawird/Soclefa/actions/workflows/android.yml/badge.svg" alt="Android CI" /></a>
    <a href="https://github.com/Cawird/Soclefa/releases/latest"><img src="https://img.shields.io/github/v/release/Cawird/Soclefa?label=Release" alt="Последний релиз" /></a>
    <img src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-3DDC84" alt="Android 7.0 и выше" />
    <img src="https://img.shields.io/badge/INTERNET-not%20required-success" alt="Интернет не требуется" />
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="Лицензия MIT" /></a>
  </p>

  <p><a href="https://github.com/Cawird/Soclefa/releases/latest/download/app-release.apk"><strong>Скачать последний APK</strong></a></p>
</div>

Все треки, плейлисты, обложки, тексты и настройки хранятся только на устройстве.

## Скриншоты

<p align="center">
  <img src="docs/screenshots/01-player-dark.png" width="30%" alt="Плеер в тёмной теме">
  <img src="docs/screenshots/02-player-light.png" width="30%" alt="Плеер в светлой теме">
  <img src="docs/screenshots/03-library-dark.png" width="30%" alt="Медиатека в тёмной теме">
</p>

<p align="center">
  <img src="docs/screenshots/04-library-light.png" width="30%" alt="Медиатека в светлой теме">
  <img src="docs/screenshots/05-playlists-dark.png" width="30%" alt="Плейлисты с составными обложками папок">
  <img src="docs/screenshots/06-playlists-light.png" width="30%" alt="Плейлисты в светлой теме">
</p>

<p align="center">
  <img src="docs/screenshots/07-lyrics-dark.png" width="30%" alt="Текст песни в тёмной теме">
  <img src="docs/screenshots/08-lyrics-light.png" width="30%" alt="Текст песни в светлой теме">
  <img src="docs/screenshots/09-lyrics-timing-dark.png" width="30%" alt="Биполярный ползунок тайминга текста">
</p>

<p align="center">
  <img src="docs/screenshots/10-track-editor-dark.png" width="30%" alt="Редактор трека">
  <img src="docs/screenshots/11-equalizer-dark.png" width="30%" alt="Эквалайзер">
  <img src="docs/screenshots/12-active-track-bars.png" width="30%" alt="Живые полоски поверх обложки трека">
</p>

<p align="center">
  <img src="docs/screenshots/13-selected-color-ring.png" width="30%" alt="Кольцо выбранного акцентного цвета">
  <img src="docs/screenshots/14-queue-once.png" width="30%" alt="Полный плеер в режиме очереди один раз">
</p>

## Возможности

- **Медиатека:** автоматическое сканирование аудио через `MediaStore` (с переключателем для аудиофайлов помимо музыки) и ручное добавление отдельных файлов через системный проводник (SAF).
- **Вкладки и поиск:** Все треки, Плейлисты и Избранное. Поиск по названию, исполнителю и имени файла; отдельная сортировка для каждой вкладки. Долгое нажатие на кнопку вкладки показывает статистику.
- **Плейлисты:** создание, переименование и удаление плейлистов, массовое удаление треков, перетаскивание треков за обложку, импорт и экспорт в формате `.m3u8`.
- **Воспроизведение (`Media3`):** фоновый сервис `MediaSessionService`, уведомление и управление с гарнитуры, режимы повтора и перемешивания, скорость `0.75×–2.0×`, плавное затухание при паузе и старте.
- **Таймер сна:** 15 / 30 / 45 / 60 минут или до конца трека с плавным снижением громкости в последние 8 секунд; автоматически ставится на паузу вместе с музыкой.
- **Эквалайзер:** системный `android.media.audiofx.Equalizer` с пресетами, общим режимом и отдельными настройками для каждого трека.
- **Тексты песен:** поддержка `.lrc` и обычного текста, загрузка из файла, автопрокрутка, переход по нажатию на строку и встроенный редактор синхронизации.
- **Локальные правки тегов и обложек:** изменение названия, исполнителя, обложки и текста без модификации исходного аудиофайла, со сбросом к оригиналу.
- **Обложки:** двухуровневый кэш (`LruCache` в `RGB_565` + диск `256×256`), поддержка пользовательских обложек с учётом поворота EXIF и динамического акцента фона в плеере.
- **Оформление:** системная, тёмная и светлая темы, 5 акцентных цветов.
- **Резервное копирование (`.zip`):** экспорт и восстановление плейлистов, избранного, настроек, правок треков, эквалайзера, обложек и текстов с проверкой путей, дубликатов, лимитами размера/количества файлов и распаковкой во временную папку на диске.

## Приватность

- Разрешение `INTERNET` **не запрашивается**.
- Облачное резервное копирование отключено (`allowBackup="false"`).
- Используются только локальные хранилища приложения (`DataStore Preferences` и атомарные файлы в `filesDir`).

## Установка

[Скачать последний APK](https://github.com/Cawird/Soclefa/releases/latest/download/app-release.apk) или открыть [последний релиз](https://github.com/Cawird/Soclefa/releases/latest).

Для обновления установите APK нового релиза поверх установленной версии: подпись и `applicationId`
должны совпадать. Не устанавливайте APK с разными сертификатами поверх одной копии приложения —
Android потребует сначала удалить старую версию, при этом пользовательские данные могут быть потеряны.

## Сборка из исходников

Требования: Android Studio с JDK 17 и Android SDK.

```bash
git clone https://github.com/Cawird/Soclefa.git
cd Soclefa
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Для `release`-сборки включены R8 и `shrinkResources` (нужен собственный keystore для подписи; не добавляйте файлы подписи и `local.properties` в репозиторий).

## Стек

- **Платформа:** Android (`minSdk 24`, `targetSdk 37`, `compileSdk 37.1`, Java 17)
- **Сборка:** AGP `9.5.3`, Gradle, Kotlin `2.4.21`
- **UI:** Jetpack Compose (BOM `2026.12.00`), Material 3
- **Аудио:** Media3 ExoPlayer & Session `1.11.1`
- **Данные:** DataStore Preferences `1.3.0`, Coroutines `1.11.0`, атомарные JSON-файлы (`AtomicFileStore`)
- **Тесты:** JUnit `4.13.2`

## Структура проекта

```text
app/src/main/java/com/example/localmusicplayer/
├── MainActivity.kt
├── data/
│   ├── AlbumArtLoader.kt
│   ├── AtomicFileStore.kt
│   ├── BackupManager.kt
│   ├── EqualizerRepository.kt
│   ├── LyricsLoader.kt
│   ├── M3u8Codec.kt
│   ├── ManualTracksRepository.kt
│   ├── MediaStoreAudioScanner.kt
│   ├── PlayerPreferences.kt
│   ├── PlaylistRepository.kt
│   └── TrackOverridesRepository.kt
├── model/
│   └── Models.kt
├── playback/
│   ├── PlaybackController.kt
│   ├── PlaybackRuntime.kt
│   └── PlaybackService.kt
└── ui/
    ├── EqualizerSheet.kt
    ├── LyricsSyncOverlay.kt
    ├── Motion.kt
    ├── MusicPlayerApp.kt
    ├── PlaylistsView.kt
    ├── TrackArtwork.kt
    ├── icons/
    │   ├── AppIcons.kt
    │   ├── ContextActionGlyphs.kt
    │   └── SimpleGlyphs.kt
    └── theme/
        └── Theme.kt
```

## Статус и планы

- Проверка на старых версиях Android (API 24–25) запланирована дополнительно.

## Лицензия

Проект распространяется под лицензией [MIT](LICENSE).
