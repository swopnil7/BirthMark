# Contributing to BirthMark

Thanks for helping improve BirthMark.

## Before you start

- Search existing issues before opening a new one.
- Keep pull requests focused on a single change.
- Do not include generated build output, local SDK paths, keystores, or secrets.

## Development

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

Use JDK 21 and an Android SDK with API 37 installed.

## Code style

- Follow the existing Kotlin and Compose style.
- Keep domain logic in `core/` and screen-specific code in `feature/`.
- Prefer small, reusable composables in `ui/components/`.
- Add a unit test for calendar, recurrence, reminder, mapping, or backup logic
  changes.
- Keep user-facing text clear and concise.

## Pull requests

Include:

- What changed and why
- How it was tested
- Screenshots or a short recording for UI changes
- Any migration or compatibility notes

## License

By contributing, you agree that your contributions are licensed under the
GNU General Public License v3.0.
