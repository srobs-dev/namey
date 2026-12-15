# Namey

Open-source Android app and home-screen widget that shows whose name day it is today.

Works offline, with no ads, no tracking and no Google services.

> Early development: the app works, but nothing has been released yet.

## Planned for the first version

- [x] Slovak name-day calendar (other countries later)
- [x] Today screen
- [x] Home-screen widget that updates after midnight
- [x] Search and settings
- [x] Optional daily reminder
- [x] Browsing the whole calendar

## Calendar data

Calendars are JSON files in `app/src/main/assets/calendars/`, one per country.

The Slovak one follows the [official calendar](https://www.culture.gov.sk/sk/oficialne-kalendarium)
of the Ministry of Culture of the Slovak Republic, 2025 edition.

## Building

Requires JDK 17 or newer and Android SDK platform 37.

```
./gradlew assembleDebug
```

The APK ends up in `app/build/outputs/apk/debug/`. Run the tests with `./gradlew testDebugUnitTest`.

## License

Namey is free software under the [GNU General Public License, version 3](LICENSE).
