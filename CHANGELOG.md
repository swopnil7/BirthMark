# Changelog

All notable changes to BirthMark are documented here, newest first.
This file is maintained alongside the GitHub release notes; the in-app
updater checks GitHub releases, and each release's notes link back here.

## [0.3.0-alpha] - 2026-12-12

### Added

- Favorites: star people from their profile, with a Favorites section
  on Today and a Favorites-only filter in People.
- Transparent home-screen widgets setting (Settings → Appearance).
- Auto-backup: daily JSON backup to a folder you pick
  (Settings → Data → Auto-backup), with the last-run time shown.
- Calendar export (.ics) and import (.ics / .csv) in Settings → Data.

## [0.2.1-alpha] - 2026-12-12

### Fixed

- Update dialog showed two **Close** buttons when no update was available.
  It now shows a single Close button in the "You're up to date" state.

## [0.2.0-alpha] - 2026-12-12

### Added

- Home-screen widgets: "Next up" (header + next 3 people) and
  "Next up compact" (next 2). Both resize between 2/3/4 columns and
  1/2 rows and switch design to match; tapping an entry opens that person.

### Performance

- Shared person/settings flows to eliminate duplicate database and
  JSON/DataStore work across collectors.
- Reduced calendar, IO, and reminder work.
- Isolated recomposition and split oversized screens.
- Added baseline profile and macrobenchmark modules.

## [0.1.0-alpha] - 2026-12-05

### Added

- Initial alpha release.

[0.3.0-alpha]: https://github.com/swopnil7/BirthMark/compare/v0.2.1-alpha...v0.3.0-alpha
[0.2.1-alpha]: https://github.com/swopnil7/BirthMark/compare/v0.2.0-alpha...v0.2.1-alpha
[0.2.0-alpha]: https://github.com/swopnil7/BirthMark/compare/v0.1.0-alpha...v0.2.0-alpha
[0.1.0-alpha]: https://github.com/swopnil7/BirthMark/releases/tag/v0.1.0-alpha
