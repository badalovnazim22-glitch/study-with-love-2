# Study with Love 2.0

Новая отдельная версия приложения Study with Love. Старый проект не затрагивается.

## Технологии
- Kotlin only
- Jetpack Compose + Material 3
- MVVM, разделение на data / domain / presentation
- Room и DataStore для локального хранения (подключаются по мере переноса функций)
- JDK 17, Android SDK 36

## Сборка
Откройте проект в Android Studio (Gradle 8.13, Android Gradle Plugin 8.13.0) и выполните задачу `app:assembleDebug`.

Application ID: `com.studywithlove.app.v2` — приложение устанавливается отдельно от прежней версии.

## План переноса
Функции старого приложения переносятся по одной. После каждого этапа запускаются unit-тесты, Android Lint и сборка APK.
