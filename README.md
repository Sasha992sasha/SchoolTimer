# SchoolTimer

An offline school timetable and countdown widget for Android 8.0 and newer.
Built with Kotlin, Jetpack Compose and Material 3.

Create a schedule or import JSON. The Home tab and widget follow the main schedule.
The Temporary tab has a separate editor, timer and JSON import/export. Changing it
leaves the main schedule intact.

## Schedule format

Each weekday uses the same time slots. Leave a subject blank or use `null` for a
free period. Use lowercase English weekday keys and local 24-hour times.

```json
{
  "version": 2,
  "schoolName": "Class A",
  "lessonTimes": [
    { "number": 1, "start": "08:30", "end": "09:15" },
    { "number": 2, "start": "09:25", "end": "10:10" }
  ],
  "schedule": {
    "monday": ["Math", "Physics"],
    "tuesday": [null, "Art"]
  }
}
```

## Build

Use Android SDK 36 and JDK 17 or newer. Set `ANDROID_HOME` or configure the SDK
in Android Studio. The Gradle wrapper is included.

```sh
./gradlew test lintDebug assembleDebug assembleRelease
```

Release builds use R8 and resource shrinking. Both variants retain the original
debug signing configuration for local testing. Use a protected release key for
distribution and keep the same key for subsequent updates.
