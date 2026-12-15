# Namey

Open-source Android app and home-screen widget that shows whose name day it is today.

Works offline, with no ads, no tracking and no Google services.

> Early development: the project builds, but the calendar and the widget are not in yet.

## Planned for the first version

- Slovak name-day calendar (other countries later)
- Today screen, search and settings
- Home-screen widget that updates at midnight

## Building

Requires JDK 17 or newer and Android SDK platform 37.

```
./gradlew assembleDebug
```

The APK ends up in `app/build/outputs/apk/debug/`.
