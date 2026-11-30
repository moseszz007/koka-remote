# Koka Remote

[![android](https://github.com/moseszz007/koka-remote/actions/workflows/android.yml/badge.svg)](https://github.com/moseszz007/koka-remote/actions/workflows/android.yml)

**Скачать MVP APK:** [KokaRemote-0.1.0-debug.apk](https://github.com/moseszz007/koka-remote/releases/download/v0.1.0-mvp/KokaRemote-0.1.0-debug.apk)

Android-клиент для OpenWrt / LuCI в стиле темы **Koka**. Гибрид: нативные экраны
на Jetpack Compose для ежедневных задач + WebView с LuCI для редких настроек.

> Debug-APK собран GitHub Actions (run #4). В текущем окружении нет Android SDK,
> поэтому локально APK не собирался. Часть команд зависит от ACL на конкретном
> роутере — см. «Ограничения».

## Что уже есть

- Список роутеров, добавление по IP/хосту и **QR-коду**, удаление, выбор активного.
- Вход в LuCI: `POST /cgi-bin/luci`, cookie-сессия, CSRF, восстановление сессии.
- **ubus JSON-RPC** через `/cgi-bin/luci/admin/ubus`.
- Дашборд: WAN/LAN, IP, протокол, CPU load, память, температура, клиенты, аптайм.
- Интерфейсы: статус, IP, RX/TX, перезапуск, включение/выключение.
- Wi-Fi: SSID, канал, сигнал, смена SSID/пароля, гостевая сеть (если настроена).
- Службы: `service list`, статус, перезапуск через `/etc/init.d/<name>`.
- Быстрые действия: перезагрузка, бэкап (`sysupgrade -b`) с сохранением через SAF,
  обновление списков (команда настраивается в профиле роутера).
- Вкладка **«Все настройки»** — WebView с cookie-сессией и темой Koka.
- Тёмная/светлая тема Koka, русский интерфейс.
- Виджет «Статус роутера» + WorkManager (раз в 15 минут и по кнопке).
- Биометрия (BiometricPrompt) для открытия профилей роутеров.
- TOFU для самоподписанных HTTPS-сертификатов: отпечаток запоминается,
  при смене подключение блокируется. Для WebView — тот же отпечаток.
- Пароль не сохраняется; сессии и отпечатки — в `EncryptedSharedPreferences`.

## Структура

```
app/src/main/java/io/github/moseszz007/kokaremote/
  MainActivity.kt            Compose-хост, тема, ViewModel
  KokaApp.kt                 Application + контейнер зависимостей
  data/                      модели, SecureStore, TOFU, LuCI/ubus-клиент, репозиторий
  ui/                        экраны Compose, тема Koka, компоненты
  ui/screens/                дашборд, сеть, Wi-Fi, службы, WebView
  widget/                    виджет и его данные
  work/StatusWorker.kt       фоновое обновление
  util/                      QR, биометрия
```

## Сборка

1. Android Studio (Ladybug или новее), JDK 17.
2. SDK Platform 35, Build Tools.
3. Открыть корень проекта, дождаться Gradle sync.
4. Run на устройстве/эмуляторе.

CLI:

```sh
./gradlew assembleDebug
```

Gradle 8.9, AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01.

## Подключение к роутеру

- Нужен доступ к LuCI по HTTP/HTTPS и пользователь с правом входа.
- Для ubus-операций (перезапуск служб, файлы, uci) ACL пользователя должен
  разрешать соответствующие объекты. Для теста можно использовать `root`.
- HTTP разрешён (network security config). Для HTTPS с самоподписанным
  сертификатом включите «Доверять самоподписанному» — сработает TOFU.
- Android 16+ запрашивает доступ к локальной сети; разрешение объявлено в манифесте.

## Ограничения MVP

- Нет нативного редактора фаервола/DHCP/сложных маршрутов — только WebView.
- Загрузка файлов через WebView (прошивка, пакеты) не настроена.
- Команда обновления списков по умолчанию `/etc/init.d/zapret restart`;
  её можно изменить в профиле роутера.
- Виджет обновляется не чаще раза в 15 минут (ограничение WorkManager).
- Нет push с роутера; для уведомлений нужны ntfy/Telegram или foreground-service.
- Строки интерфейса пока в коде на русском; вынос в ресурсы — следующий шаг.
- Пароль не хранится, поэтому после истечения сессии нужен повторный вход.

## Дальше

- Нативные экраны клиентов DHCP, логов, обновлений и статуса Zapret/dnsproxy.
- Выбор пользователя с ограниченными ACL при добавлении роутера.
- Material You / Koka-палитры, тёмная тема Koka 1:1 с веб-версией.
- Скриншоты и CI-сборка APK в GitHub Actions.
