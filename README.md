# BirthMark

[![CI](https://github.com/swopnil7/BirthMark/actions/workflows/ci.yml/badge.svg)](https://github.com/swopnil7/BirthMark/actions/workflows/ci.yml)
[![Latest release](https://img.shields.io/github/v/release/swopnil7/BirthMark?display_name=tag)](https://github.com/swopnil7/BirthMark/releases)
[![License: GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-blue.svg)](LICENSE)

BirthMark tracks birthdays, anniversaries, name days, memorials, and other
recurring dates. Data stays on the device; the only network access is the
optional update check.

## Status

`0.1.0-alpha` is the first public build. Expect rough edges.

## Features

- Birthdays-first by default; optional anniversaries, name days, memorials, and
  custom events
- Today and calendar views with countdowns, search, and filters
- Seven calendar systems, reminders, contact linking, tags, trash/undo, and
  local JSON backup
- Dynamic color, custom schemes, optional high refresh rate, and a Quick
  Settings tile
- Optional in-app update checks for GitHub releases

## Install

Download the latest APK from
[GitHub Releases](https://github.com/swopnil7/BirthMark/releases).

BirthMark requires Android 8.0 or newer.

## Build

You need JDK 21 and Android SDK 37.

```bash
git clone https://github.com/swopnil7/BirthMark.git
cd BirthMark
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

To install it on a connected device:

```bash
./gradlew :app:installDebug
```

## Test

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

## Releases

Releases are built by GitHub Actions from version tags:

```bash
git tag v0.1.0-alpha
git push origin v0.1.0-alpha
```

The workflow builds a signed APK and AAB and attaches both to the GitHub
Release. See [RELEASING.md](RELEASING.md) for signing secrets and local build
steps.

## Stack

Kotlin, Jetpack Compose, Material 3, Navigation Compose, Room, DataStore,
WorkManager, Koin, kotlinx.serialization, and Time4J.

## Layout

```text
app/src/main/kotlin/io/github/swopnil/birthmark/
├── core/       calendars, models, persistence, reminders, backup
├── di/         Koin modules
├── feature/    today, people, calendar, settings, editor, trash
├── qs/         Quick Settings tile
└── ui/         theme, navigation, shared components
```

## Contributing

Issues and pull requests are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md)
before opening a PR.

## License

BirthMark is licensed under the
[GNU General Public License v3.0](LICENSE).
