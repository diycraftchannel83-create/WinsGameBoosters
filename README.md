# Wins Game Booster
Android Native Kotlin + Jetpack Compose gaming diagnostics MVP.

- Package: com.winsmediatama.winsgamebooster
- Minimum SDK: Android 8.0 / API 26
- UI: Neon HUD
- Diagnostics: TCP connection latency/jitter/loss estimate to 1.1.1.1:443, available RAM, thermal status and display refresh rate.
- Game launcher: Mobile Legends package visibility is scoped to com.mobile.legends.

## Important measurement limits
Network timing is a TCP connection test to Cloudflare, not Mobile Legends match-server ping. Android does not provide a universal API for reading another app's FPS. The app does not kill other apps, alter CPU/GPU clocks, modify game files, or claim unsupported optimizations.

## Build
Open in Android Studio with JDK 17 and Android SDK 37. GitHub Actions builds debug APK and release AAB (unsigned unless signing is configured).
