# School Timer 2.0

Native Android school timetable app built with Kotlin, Jetpack Compose and Material 3.

## Features

- Live lesson / break / before school / after school state
- Countdown updated every second
- Current and next lesson
- Completed / total lessons
- Weekly timetable
- Full timetable editor
- Add/remove lessons and validate time ranges
- JSON import from clipboard/text or `.json` file
- JSON export through Android document picker
- Persistent local schedule
- Dark mode and Material You dynamic colors on Android 12+
- Seven selectable accent colors
- Ukrainian UI
- Home-screen widget
- Offline operation
- Unit tests for the time engine

## Build system

The project uses Android Gradle Plugin 9.4.0 and Kotlin 2.3.21. AGP 9.4 requires Gradle 9.6 and JDK 17+.

If Android Studio is currently using an older project Gradle setup, open **Settings > Build, Execution, Deployment > Build Tools > Gradle** and use a compatible Gradle JDK, or let the Gradle wrapper download the required distribution.

The previous AGP 8.13 setup must not be run with Gradle 9.6: AGP 8.x is incompatible with that Gradle version.

## Package

`com.schooltimer.app`
