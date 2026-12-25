# Lokana-Mobile

**Lokana Mobile** — ruang kerja admin di HP: WA pelanggan dan layanan web lain dalam satu aplikasi ringan, native Kotlin. Sama seperti Lokana desktop, kurangnya cuma Excel. Dulu bernama Sodium-Android, diganti nama 25 Des 2026. No Tauri — Android WebView asli.

## Features (MVP 0.1.0)

- **5 built-in services** in one app: WhatsApp Web, Telegram Web, Messenger, Instagram, X. Each service keeps its own long-lived WebView (the Sodium desktop model), so login sessions survive switching.
- **Desktop user-agent** for service pages, so web versions render like on a computer.
- **Unread badges** on the bottom navigation / navigation rail, parsed from page titles (same `(n)` rule as Sodium desktop, capped at 999).
- **OS notifications** when an unread count rises while the app is in the background. Tap a notification to open that service. Count-only content, no message text.
- **Settings**: enable/disable services, notification toggle, about.
- **Adaptive UI**: navigation bar on phones, navigation rail on tablets (Material 3 adaptive NavigationSuite).
- **Edge-to-edge** UI.

## Tech

- Kotlin 2.1.20, AGP 8.6.1, Gradle 8.7, compileSdk/targetSdk 35, minSdk 24
- Jetpack Compose (BOM 2024.09.00) + Material 3, Navigation Compose, DataStore Preferences
- MVVM, single Activity, single module (deliberate MVP choice — see below)
- 26 local unit tests (JUnit4, pure JVM, no Android imports)

## Build

```bash
./gradlew testDebugUnitTest assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Or download the APK from the [latest release](https://github.com/Thecaracter/Lokana-Mobile/releases) / CI artifact.

## Install

1. Download `app-debug.apk` from the release (or the `lokana-mobile-debug` CI artifact).
2. On the phone: allow install from unknown sources when asked, then open the APK.
3. Log in to each service once — sessions are kept by the WebView cookie store.

## Known limitations (MVP)

- Debug-signed APK only for now (no release keystore yet).
- One WebView per enabled service stays alive — memory grows with enabled services.
- No per-service DOM selectors; unread comes from page titles only.
- Notifications are count-only and only fire when the app is in the background; if Android kills the background WebView, no notification.
- No JS dialogs, no file chooser (WebViews are created from the application context).
- `Divider` in Settings is deprecated in Material 3 1.3.0 (warning only).
- Single module, manual DI (no Hilt) — a deliberate MVP choice.
- targetSdk 35.

## Project structure

```
app/src/main/java/id/lokana/mobile/
├── MainActivity.kt / LokanaApplication.kt
├── model/Service.kt            # built-in service list
├── webview/                    # WebViewManager, UnreadParser, LokanaJsBridge, UrlUtils
├── data/SettingsRepository.kt  # DataStore preferences
├── notifications/              # UnreadNotifier, AppLifecycle
└── ui/                         # MainScreen, MainViewModel, ServiceWebViews, SettingsScreen, theme
```

## License

MIT — see [LICENSE](LICENSE).
