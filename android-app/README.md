# TESS 1.0

A standalone, offline Android expense tracker for Samsung Galaxy S22, based on the owner-provided HTML prototype. Android 12 or newer, arm64-v8a. Package `th.family.slipledger`.

## Install

The signed release APK is `dist/TESS-1.1.0-S22.apk`. It includes the OCR weights and fonts. Open this file on the phone, install it, and launch **Family Slip**. See [INSTALL.md](INSTALL.md) for direct installation, USB installation and Samsung permission settings.

The release key stays outside this repository in `%LOCALAPPDATA%/FamilySlipSigning`. Keep that folder private and back it up securely. Future updates must use the same key.

## Daily workflow

1. Tap **Allow Gallery** and choose the album where MAKE by KBank saves slips. The initial scan covers images added in the preceding 30 days.
2. Open **Transactions** and review the first slip. Check the amount, recipient, date, time, fee and transaction type. You can enlarge the encrypted original image.
3. Identify your own account ending, either during review or under **Settings → My accounts**. Enable automatic confirmation if desired. Complete, supported slips matching those account endings can then enter the ledger directly. Other slips stay in the review inbox.
4. New transactions update Home, Flow, Graph, card totals, goals and agent totals from the same saved ledger.
5. Scans run on app resume, when the visible app observes Gallery changes, and through periodic WorkManager jobs. Android and One UI control background execution. **Scan now**, the photo picker and Android Sharesheet remain available.

Gallery access supports Android 12 storage permission, Android 13 image permission, and Android 14+ full or selected-photo access. With selected-photo access, allow newly added slips when needed. You select the albums to process. A Storage Access Framework folder picker is also available.

## Prototype features implemented

| Screen | Live behavior |
| --- | --- |
| Home | Three concentric rings for category, account and payer, slice selection, center Total/AI Paid toggle, related-path highlighting, swipeable detail/card-limit/goal panels and threshold alerts |
| Flow | Person → account → category → shop paths, amount-weighted links, selectable nodes and drill-down details |
| Graph | 3D force layout, depth projection, spin/pause, reset, drag rotation, tap selection, path highlights and local questions against actual transactions |
| Settings | Animated card wallet, add/edit Physical or Virtual account metadata, last four digits, credit reference and monthly cap, account users, category goals and Muse/AI Agent policies |
| Agent rules | Pause/resume, allowed accounts and categories, monthly limits, approval inbox and enforced limits when the assistant records transactions |
| Ledger | Manual entries, OCR drafts, exact satang values, fees, income, expenses, transfers, refunds, search, month filters and editable categories |

AI Agent follows the prototype's local rule and graph-query behavior. Try **Food total**, **What did Muse spend on Food?**, a shop name, or the last four digits of a saved card. Agent proposals are bookkeeping records. Policies apply inside this ledger.

The app UI is English. All original reference fonts are bundled locally: **Bitcount Single 600**, **Instrument Serif**, **Blinker 600**, and **IBM Plex Mono 500**. Original bank names and OCR evidence retain their source text. The fourteen background themes use the prototype's color stops.

## OCR and data

- iApp OpenThai 2.0 OCR Text, tag `v2.0.0`, immutable commit `0fca92b87621f063f22c8de4d91460fb79f0e207` from `iapp/OpenThai2.2-OCR-Text-20261127`.
- Detector and recognizer run through ONNX Runtime CPU on the phone. The model files total approximately 4.2 MB. Every build verifies the pinned file hashes in `model-lock.json` against the publisher's snapshot.
- The MAKE layout parser extracts amount, fee, date, time, sender, recipient, masked account endings and reference. Unclear fields remain editable. The current acceptance fixture is the owner's supplied MAKE slip.
- SHA-256 prevents re-reading identical images. Reference, amount, date and masked account endings also identify matching copies. Image metadata caching and persistent seen-image history prevent repeat scans and deleted records from silently reappearing.
- The ledger and supported slip evidence are encrypted using AES-GCM and Android Keystore. Writes use AtomicFile. One process-owned repository serializes commits while OCR work runs off the UI thread.
- Password-protected portable backups cover ledger data and settings using PBKDF2-HMAC-SHA256 and AES-GCM. Slip images remain on the original phone. Back up original photos separately before moving phones. Backup authentication is checked before replacing the ledger.
- The application declares no INTERNET or all-files permission. Models and fonts work from the first launch in airplane mode.
- Earlier saved Thai category/type/owner labels migrate to English while original financial values and bank text are preserved.

The Android OCR adapter targets upright digital slips. Its rectangular box expansion differs from the publisher's full desktop document pipeline. Reference code and upstream notices are in `reference/` and `core/ocr/src/main/assets/ocr/`.

## Build and verify

Use JDK 17 and an Android SDK. Set `ANDROID_HOME` or a local `sdk.dir` in `local.properties`.

```powershell
./gradlew.bat :app:assembleDebug :app:lintDebug
./gradlew.bat :app:connectedDebugAndroidTest
./build-release.ps1
```

The release helper creates its signing material once, outside Git, then builds a signed APK and AAB. The AAB is available for a future store submission. The APK installs directly without Play Console.

Acceptance tests cover real CPU OCR, the provided private slip, Gallery permission and album import, repeated scans, deletion history, automatic-confirmation gates, exact fee/refund arithmetic, agent filtering and policy enforcement, approval flow, encrypted persistence, authenticated backup, saved-data migration and Compose entry CRUD.

Private fixtures are excluded under `app/src/androidTest/assets/private/`. They are packaged only in the local test APK, never in the release app. A fresh clone skips private-fixture tests until the owner supplies these files.

Verification runs on an Android 15 x86_64 emulator. The release build is also installed and exercised outside the test runner. Physical S22 OCR speed, Samsung-specific battery behavior and Samsung's installation dialogs still require the owner's connected phone.

## License and distribution

The new Android source is provided under Apache-2.0. Original prototype assets belong to the project owner. Model, runtime and font notices are retained. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

The installation QR serves the signed APK from the owner's computer to a phone on the same Wi-Fi for a limited period. The phone runs independently after installation. No repository or store upload is performed by the build scripts.

## Native reference port

The current UI authority is `repo/`, not earlier pilot HTML. See [specification](../docs/specs/tess-native-parity.md), [discovery](../docs/discovery/tess-self-interview.md) and [parity checklist](../docs/reference-parity.md). Home plus opens Settings; ledger import/review tools are accessible under Settings. The launcher name is TESS, with a project-authored Blue Phoenix. The application ID and private release signing key remain stable for updates.
