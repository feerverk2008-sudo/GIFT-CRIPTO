# Locker — System Service

Пакет: `com.venice.locker`

## Сборка

Вариант 1: пустой репозиторий GitHub → Actions → build → артефакт `locker-apk`.
Вариант 2: Android Studio → Build → Build APK(s).
Вариант 3: `gradle assembleDebug`.

## Установка

1. `adb install app/build/outputs/apk/debug/app-debug.apk`
2. Разрешения: «Поверх других приложений», отключить оптимизацию батареи,
   служба доступности.
3. Полный киоск: `adb shell dpm set-device-owner com.venice.locker/.AdminReceiver`

Вход по коду: `*#*#7777#*#*`.

## Пароль

SHA-256 с солью `21bfcabe7031b2dc` в Vault.java.

## Ресурсы

`assets/girl.png` — фоновый слой (режим screen).
Иконка: `mipmap-anydpi-v26/ic_launcher.xml` + `drawable-nodpi/ic_fg.png`, цвет фона в `values/colors.xml`.
