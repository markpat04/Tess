# Build TESS from source

## Choose the source snapshot

The downloadable 1.1.0 candidate is built from tag `v1.1.0-rc.1`. Its complete source is public, including the OCR model weights. The native reference port remains under review in [PR #6](https://github.com/markpat04/Tess/pull/6). `main` currently contains the earlier Android baseline plus community documentation.

To reproduce the candidate, clone the repository and select its tag:

```sh
git clone https://github.com/markpat04/Tess.git
cd Tess
git switch --detach v1.1.0-rc.1
cd android-app
```

Create a branch before making changes. For community documentation changes, branch from `main`. For native candidate changes, coordinate with PR #6 and branch from its current source.

## Install build requirements

- JDK 17.
- Android SDK platform `android-37.1`, Build Tools `36.0.0`, and Platform Tools.
- An Android 12 or newer device, or an Android 15 x86_64 emulator, for instrumentation.
- Python 3 for provenance and result checks in the candidate source.

Set `JAVA_HOME` and `ANDROID_HOME`, or configure `sdk.dir` in an untracked `android-app/local.properties`. The committed Gradle wrapper downloads the pinned Gradle version. Open `android-app` in Android Studio if you prefer the IDE.

```sh
sdkmanager 'platforms;android-37.1' 'build-tools;36.0.0' 'platform-tools'
```

## Build and check

Inside `android-app` on Linux or macOS:

```sh
bash ./gradlew :app:assembleDebug :app:lintDebug :app:testDebugUnitTest
bash ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.notAnnotation=th.family.slipledger.PrivateFixtureTest
```

On Windows:

```powershell
./gradlew.bat :app:assembleDebug :app:lintDebug :app:testDebugUnitTest
./gradlew.bat :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.notAnnotation=th.family.slipledger.PrivateFixtureTest
```

Use `adb devices` to confirm the target. Use a dedicated emulator for synthetic public evidence. Never seed demo data into a personal ledger. The motion evidence harness rejects physical devices.

From the candidate repository root:

```sh
python tools/reference_provenance.py
python tools/verify_instrumentation.py android-app/app/build/outputs/androidTest-results
```

Public CI executes eighteen tests. The owner can run twenty with two private fixtures installed locally. Those fixtures are intentionally absent from Git. A Gradle success message alone is insufficient: inspect executed XML counts and failures.

## Signing and distribution

Debug builds use a development signing key. To create your own signed release on Windows, run `android-app/build-release.ps1` from the candidate source. The helper stores signing material outside the repository. Back up your key privately and reuse it for updates.

A contributor's key cannot update an installation signed by the project's release key. Never upload signing keys, passwords, personal slips, encrypted backups, or raw private-device logs. CI artifacts are development builds, not production releases.

The project publishes a signed APK, AAB, checksums, and release notes. [Release evidence](https://github.com/markpat04/Tess/tree/v1.1.0-rc.1/docs/evidence) documents the candidate's actual checks and open acceptance gates.
