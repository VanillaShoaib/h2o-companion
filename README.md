# H₂O Companion

Always remember to stay Hydrated

H₂O Companion is a small Android app for tracking water intake. I made it as a simple offline tracker with no account and no ads. It is built with Kotlin and Jetpack Compose.

## Download

Get the latest signed APK from the [Releases page](https://github.com/VanillaShoaib/h2o-companion/releases/latest).

There is also a small website here: [https://vanillashoaib.github.io/h2o-companion/](https://vanillashoaib.github.io/h2o-companion/).

## What it does

- Calculates a daily water goal from your weight, activity level, climate, and active hours. You can also set the goal yourself, from 1,000 to 6,000 ml.
- Sends local reminders on a preset or custom interval from 30 to 120 minutes during your active window. Windows can cross midnight, for example 7:00 AM to 12:00 AM.
- Lets you log water with your own quick add buttons, such as 1 cup, 1 glass, or a custom bottle size. You can also choose the amount used by the notification button. Snooze is fixed at 15 minutes.
- Holds reminders for a while after you log a drink, and stops them for the rest of the day once you reach your goal.
- Shows a 60 day history in Insights.
- Has an optional daily summary notification.
- Includes 8 offline articles with sources and 24 tips.
- Exports and imports your data as a JSON file.
- Has no accounts, ads, analytics, or `INTERNET` permission.
- Uses Material 3, with System, Light, and Dark themes, plus an optional dynamic color setting on Android 12+.

## AI disclosure

I used AI tools to help build this app. I tested the main flows on a real Android device, but I have not reviewed every line of code and there has not been an independent security audit. This is a personal project. If you find a bug or something that looks wrong, please open an issue.

## Build

You need:

- JDK 17 or newer
- Android SDK Platform 36
- Android SDK Build-Tools 36.0.0
- The SDK path in `local.properties`

From the project root:

```bash
env -u LD_PRELOAD ./gradlew :app:assembleDebug
```

The debug APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

The `env -u LD_PRELOAD` part is needed in Termux. Removing Termux's preload shim lets the Gradle managed `aapt2` binary run on Android.

To run the tests and lint:

```bash
env -u LD_PRELOAD ./gradlew :app:testDebugUnitTest :app:lintDebug
```

## Release build

Release signing uses two local files that are not committed: `keystore.properties` and `h2o-release.jks`. Back them up and keep them private. You need the same key for future updates.

```bash
env -u LD_PRELOAD ./gradlew :app:assembleRelease :app:bundleRelease
```

Outputs:

```text
app/build/outputs/apk/release/app-release.apk
app/build/outputs/bundle/release/app-release.aab
```

The release APK uses a different key from the debug APK. If you already have the debug app installed, export a backup first, uninstall the debug app, install the release APK, then import the backup.

## First run

1. Finish the four onboarding steps: welcome, profile, active window and reminders, then goal.
2. On Android 13+, allow notifications so reminders and summaries can show.
3. On Android 12+, allow exact alarms if you want reminders on time. If you don't, the app uses inexact alarms.
4. Some phone manufacturers add extra battery restrictions. If reminders arrive late, allow unrestricted background use for the app.

## Project layout

```text
app/src/main/java/com/h2ocompanion/app/
  domain/       Goal calculation, reminder planning, statistics, formatters, tips
  data/         Room, DataStore, repositories, content, JSON backup
  reminders/    Alarm scheduling, notifications, boot/time receivers
  ui/           Theme, shared components, view models, and all screens
app/src/main/assets/articles.json
app/src/test/   Domain unit tests
```

## Privacy

H₂O Companion has no account system, ads, analytics, or `INTERNET` permission. Your data is stored on your phone and is only exported when you ask for it. See [PRIVACY.md](PRIVACY.md) for the full policy.

## Medical disclaimer

H₂O Companion is a general wellness and reminder tool. It is not a medical device and does not give medical advice, diagnosis, or treatment. Talk to a qualified healthcare professional if you have specific hydration needs.

## License

MIT License. See [LICENSE](LICENSE).

## App details

- Package: `com.h2ocompanion.app`
- Minimum SDK: 26
- Compile and target SDK: 36
- Version: 1.1.0
