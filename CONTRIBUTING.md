# Contributing to SchoolTimer

## Report a bug

Search [existing issues](https://github.com/Sasha992sasha/SchoolTimer/issues) first. Include the SchoolTimer version, Android version, steps to reproduce, and expected and actual results. For timing bugs, include the weekday, local time and time zone.

Use the [example schedule](docs/example.json) or fictional data. Remove personal details from screenshots and logs. For vulnerabilities, follow the [security reporting instructions](SECURITY.md).

## Submit a change

1. Create a branch from `main` and follow the [build instructions](README.md#build-from-source).
2. Keep each pull request focused. Add a regression test when changing timetable or countdown logic.
3. Run `./gradlew test lintDebug assembleDebug` from the repository root.
4. Describe the change and how you tested it. Include a screenshot for visible UI changes.

Leave generated files, local SDK settings, credentials and signing keys out of commits.
