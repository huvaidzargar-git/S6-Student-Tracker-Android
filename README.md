# S6-Student-Tracker-Android
Native Kotlin Android version of the Semester 6 Student Tracker

## Native Android v2.0

Offline, native Kotlin Android app for tracking Semester 6 attendance, marks,
timetable, assignments, practicals and attendance reports. Student data stays
on the device unless you explicitly export a backup.

## 📥 Download & Install

**Latest Release: v2.0**

[Download S6 Student Tracker for Android](https://github.com/huvaidzargar-git/S6-Student-Tracker-Android/releases/latest)

Download **`app-release.apk`** from the release's Assets section, then:

1. Open the downloaded APK on your Android phone.
2. If prompted, allow your browser or file manager to install unknown apps. On
   most Android versions, tap **Settings** in the prompt and enable **Allow
   from this source** for that app.
3. Return to the installer and tap **Install**.
4. Open **S6 Student Tracker** after installation.

For security, you can turn off **Allow from this source** again after
installing. Future updates will be published on the same
[Releases page](https://github.com/huvaidzargar-git/S6-Student-Tracker-Android/releases/latest).

## Features

- Attendance by subject, date and status (attended, leave, missed or bunked)
- Attendance summaries and monthly reports
- Minor/internal and major/external marks, plus expected-mark predictions
- Weekly Monday–Saturday timetable
- Assignment and practical score tracking
- Safe-bunk calculator for a configurable attendance target
- JSON backup export, import and local data reset

The app uses the existing package ID `com.huvaid.s6tracker`. It is a fully
native Jetpack Compose and Material 3 interface; it does not load an HTML page
or require network access. The Compose migration continues to use the existing
`TrackerData` models and on-device `TrackerStore`, so existing local tracker
data remains in the same store.

## Build a debug APK

Open the repository in Android Studio and let Gradle sync, or run:

```sh
gradle assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Keep release signing stable

Android requires both the package ID and signing key to match for an installed
app to accept an update. The previous tracker used the default debug signing
key, which is not a durable release key. Once that key is lost, the old install
cannot be updated in place; uninstall it before installing the first release
from this project. After that, keep the same release keystore and credentials
for every update.

Create a release keystore on a device you control and keep a secure offline
backup. Never commit the keystore or its passwords. For example:

```sh
keytool -genkeypair -v -keystore student-tracker-release.jks \
  -alias student-tracker -keyalg RSA -keysize 2048 -validity 10000
```

For local builds, provide:

```sh
export ANDROID_KEYSTORE_PATH=/secure/path/student-tracker-release.jks
export ANDROID_KEYSTORE_PASSWORD='your-store-password'
export ANDROID_KEY_ALIAS='student-tracker'
export ANDROID_KEY_PASSWORD='your-key-password'
export ANDROID_VERSION_CODE=2
export ANDROID_VERSION_NAME=2.0
gradle assembleRelease
```

For GitHub Actions releases, add these repository Actions secrets:

- `ANDROID_KEYSTORE_BASE64`: base64-encoded keystore file
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Encode the keystore for `ANDROID_KEYSTORE_BASE64` with `base64 -w 0 student-tracker-release.jks`.
The release workflow decodes the keystore only in its temporary runner, uses
the release run number for a monotonically increasing version code, and uses
the tag (for example `v2.0`) as the version name. If the keystore is lost,
Android cannot install later builds as updates to that signing identity.
