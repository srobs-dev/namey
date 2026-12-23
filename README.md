# Namey

Whose name day is it today? Namey shows it in a small Android app and on your home screen.

It works offline, with no ads, no tracking and no Google services.

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="32%" alt="Today's names and the next name days">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="32%" alt="A day with its names and stars">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="32%" alt="The whole year in dark appearance, with names that have a star">
</p>

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="48%" alt="The home-screen widget">
</p>

## Features

- Today's names and the name days coming up next
- Slovak and Czech calendars, one or both, in the order you choose
- A star for the names that matter to you, even from a calendar that is off
- Add a name day to your phone's calendar, every year
- Home-screen widgets that change at midnight and adapt to their size, each with its own settings
- Search with or without diacritics, and the whole year in one list
- Optional reminder: every day, or only for names with a star
- Six themes, each light and dark, and six app icons to choose from
- English, Slovak and Czech

## Calendars

When you first open Namey, choose the calendars you want to use. You can change it later in
Settings: turn calendars on or off and drag them into the order you like. With more than one
calendar on, each name shows the code of its calendar, such as SK or CZ.

## Days and stars

Tap any day, in Today or in Search, to see its names. There you can:

- Give a name a star. Names with a star come first everywhere: in Today, in Search, in the widget
  and in the reminder. A name with a star from a calendar that is off still shows, with its code.
- Add the name day to your calendar. Choose the names, and Namey opens your calendar app with an
  all-day event that repeats every year. If your calendar app does not take the repetition, turn
  it on there.

In Search, "With a star" lists only the names with a star.

## Widgets

When you add a widget, its settings open. Each widget has its own:

- Calendars: the ones chosen in the app, or one particular calendar, even one that is off in the
  app. Its code then shows by the date.
- Order of names from several calendars: taking turns, or by calendar.
- Tomorrow's name, in the large widget.

To change them later on Android 12 and newer, touch and hold the widget and open its settings (a
gear or a pencil, depending on the launcher). On Android 8 to 11, remove the widget and add it
again.

## Reminder

In Settings, under Reminders, choose when a notification comes, at the time you choose:

- Off
- Only names with a star: on their name day, and if you like also 1 day, 3 days or a week before
- Every day: who has their name day today and tomorrow

There is at most one notification a day.

## Install

Get it from:

- [GitHub Releases](https://github.com/srobs-dev/namey/releases)
- [Obtainium](https://obtainium.imranr.dev/), by adding `https://github.com/srobs-dev/namey`
- [Zapstore](https://zapstore.dev/apps/io.github.srobs_dev.namey)
- F-Droid, later

Namey needs Android 8 or newer.

## Permissions

Namey has no internet permission. It only asks for what the widget and the reminder need:

| Permission | Why |
| --- | --- |
| Notifications | The daily reminder. Android asks when you turn it on. |
| Exact alarms | To change the widget at midnight and remind you on time. |
| Run at startup | To set the reminder again after the phone restarts. |

## Calendar data

Calendars are JSON files in `app/src/main/assets/calendars/`, one per country.

- The Slovak one follows the [official calendar](https://www.culture.gov.sk/sk/oficialne-kalendarium)
  of the Ministry of Culture of the Slovak Republic, 2025 edition.
- The Czech one comes from [fnesveda/Namedays](https://github.com/fnesveda/Namedays) by František
  Nesveda, under the MIT License (`cz-LICENSE.txt` next to it).

If you find a mistake, please [open an issue](https://github.com/srobs-dev/namey/issues).

## Building

Requires JDK 17 or newer and Android SDK platform 37.

```
./gradlew assembleDebug
```

The APK ends up in `app/build/outputs/apk/debug/`. Run the tests with `./gradlew testDebugUnitTest`.

## Support

Namey is free. If you like it, you can send a small thank-you:

- Lightning: `srobs-dev@cake.cash`
- Bitcoin: `bc1qu7gmw8e6c7qzx50sgrs8uj53ynw85xhsg83y46`

## License

Namey is open source under the [MIT License](LICENSE).
