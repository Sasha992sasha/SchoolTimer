<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.webp" width="96" height="96" alt="SchoolTimer app icon">
</p>

<h1 align="center">SchoolTimer</h1>

<p align="center">
  A lightweight, offline timetable for Android and iOS.<br>
  See how much time is left in class and what’s next.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-26734D?style=flat" alt="Android 8.0 or later">
  <img src="https://img.shields.io/badge/Signed_APK-1.42_MB-26734D?style=flat" alt="Signed APK size 1.42 MB">
</p>

<p align="center">
  <strong><a href="https://github.com/Sasha992sasha/SchoolTimer/releases/latest">Download the latest release</a></strong>
</p>

<p align="center">
  <img src="docs/screenshots/home.png" width="30%" alt="Live Physics countdown with Math next, in dark mode">
  &nbsp;
  <img src="docs/screenshots/schedule.png" width="30%" alt="Tuesday’s five lessons and their start and end times, in light mode">
  &nbsp;
  <img src="docs/screenshots/settings.png" width="30%" alt="Dark theme, seven accent colors and schedule controls">
</p>

## Your school day

- **Follow the countdown.** Check when the first lesson starts, how much time remains in each lesson or break, and how many lessons you’ve finished.
- **Plan the week.** Set lesson times once, then fill in subjects for each day. Leave a slot blank for a free period.
- **Keep a temporary schedule.** Give an exam week its own timetable and countdown without changing your regular schedule.
- **Check the home screen.** The widget follows your main schedule and opens SchoolTimer with a tap.

The native **Material 3** interface supports light and dark themes. Pick one of seven accents or turn on **Use device colors** on Android 12 or later to follow the system’s Material You palette. Your manual choice is saved.

## Install the stable Android version

SchoolTimer runs on **Android 8.0 (API 26) or later**. The [signed 2.1 APK](https://github.com/Sasha992sasha/SchoolTimer/releases/download/v2.1/SchoolTimer-2.1.apk) is **1,418,947 bytes** (1.42 MB).

1. Open the [latest release](https://github.com/Sasha992sasha/SchoolTimer/releases/latest) and download the `.apk` under **Assets**.
2. Open the file on your device. If Android prompts you, allow installs from the browser or file manager you used.
3. Tap **Install** or **Update**. Create an empty schedule or import a JSON file.

## Try a schedule

[Open the example timetable](docs/example.json) used in the screenshots. On GitHub, select **Download raw file**, then choose **Import JSON** in SchoolTimer. To try it alongside an existing schedule, use **Temporary → Change schedule → Import JSON**.

Each weekday uses the same ordered list of time slots. In the JSON file, use lowercase weekday names, local 24-hour times and `null` for a free period. You can export the main and temporary schedules separately.

## Build from source

SchoolTimer uses Kotlin, Jetpack Compose, Material 3 and Kotlinx Serialization. The Compose Multiplatform UI, schedule format and timer live in `:shared`. Android retains the original SharedPreferences store and home-screen widget in the Android integration. iOS uses Application Support and UserDefaults.

Use **JDK 25** (as in CI) and **Android SDK Platform 37**. Set `ANDROID_HOME` to your SDK directory or open the project in Android Studio to configure it. The Gradle Wrapper is included.

```sh
git clone https://github.com/Sasha992sasha/SchoolTimer.git
cd SchoolTimer
git switch kmp-migration
./gradlew :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. On Windows, use `gradlew.bat` in place of `./gradlew`.

```sh
./gradlew :shared:testAndroidHostTest :app:test :app:lintDebug :app:lintRelease
./gradlew :app:assembleRelease
```

The release variant uses R8 and resource shrinking. Local builds use the debug key by default. They cannot update an installation signed with the GitHub release key.

## Test the iOS build

The Xcode project has two shared schemes. Start with **SchoolTimer**. **SchoolTimerWidget** also embeds a WidgetKit extension that requires a shared App Group after signing. Both variants use the same application ID and are alternatives, not separate installations.

On a Mac with Xcode 27, JDK 25 and Android SDK 37 installed, run from the repository root:

```sh
./gradlew :shared:iosSimulatorArm64Test
iosApp/build-ipa.sh SchoolTimer
iosApp/build-ipa.sh SchoolTimerWidget
```

On Linux or Windows, use [iOS unsigned](https://github.com/Sasha992sasha/SchoolTimer/actions/workflows/ios.yml) on GitHub. Pushes changing the shared module, Xcode project or build configuration on the migration branch start the workflow. GitHub enables manual dispatch once the workflow is on the default branch. Download **SchoolTimer-unsigned**, unpack the outer artifact ZIP and keep the IPA intact. Follow the [SideStore setup guide](https://docs.sidestore.io/docs/installation/install) and open the IPA through My Apps. The unsigned file requires signing before use. Back up both schedules before changing signing identities.

[Changelog](CHANGELOG.md) · [Contributing](CONTRIBUTING.md) · [Report a vulnerability](SECURITY.md)

## License

SchoolTimer is licensed under the [GNU General Public License v3.0](LICENSE) (`GPL-3.0-only`).
