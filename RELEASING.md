# Releasing

Pushing a `v*` tag runs the Release workflow and publishes a signed APK and AAB.
`versionName` comes from the tag; `versionCode` comes from the workflow run
number.

## Prerequisites

Configure these repository secrets:

| Secret | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded release keystore |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | Key alias |
| `ANDROID_KEY_PASSWORD` | Key password |

Create the keystore once, outside the repository:

```bash
keytool -genkeypair \
  -v \
  -keystore birthmark-release.jks \
  -alias birthmark \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000
```

Encode it for the `ANDROID_KEYSTORE_BASE64` secret:

```bash
base64 -w0 birthmark-release.jks > birthmark-release.jks.b64
```

## Release

```bash
git tag v0.1.0-alpha
git push origin v0.1.0-alpha
```

Verify the Release workflow and the attached `BirthMark-v0.1.0-alpha.apk` and
`BirthMark-v0.1.0-alpha.aab` assets.

## Local build

```bash
KEYSTORE_PATH=/absolute/path/to/birthmark-release.jks \
KEYSTORE_PASSWORD='…' \
KEY_ALIAS=birthmark \
KEY_PASSWORD='…' \
VERSION_NAME=0.1.0-alpha \
VERSION_CODE=1 \
./gradlew :app:assembleRelease :app:bundleRelease
```

Artifacts:

```text
app/build/outputs/apk/release/app-release.apk
app/build/outputs/bundle/release/app-release.aab
```

## Versioning

- `versionName` follows semantic versioning, for example `0.2.0-alpha`.
- `versionCode` must increase for every published build.
- Tags use the `v` prefix, for example `v0.2.0-alpha`.
