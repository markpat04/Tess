# Local processing architecture

This page describes the `v1.1.0-rc.1` candidate. Its complete implementation is in the [tagged Android source](https://github.com/markpat04/Tess/tree/v1.1.0-rc.1/android-app).

## Image to ledger

Android supplies image URIs through user-granted gallery access, the photo picker, or sharing. The app scans selected albums and caches scan metadata. SHA-256 image fingerprints and transfer-detail matching help prevent duplicate imports.

Bundled OpenThai 2.0 detector and recognizer models run through ONNX Runtime on the CPU. The MAKE parser extracts transaction fields. Quality checks keep uncertain results reviewable. Users can correct fields before confirmation. Optional automatic confirmation requires explicit user settings, account identity, and extraction quality.

## Persistence and views

Amounts use integer satang. A process-owned repository serializes changes. Android Keystore-backed AES-GCM protects the ledger and supported image evidence; atomic writes protect committed records. Password-protected portable backups cover the ledger and settings. Original photos must be kept separately.

Home, Flow, Graph, category goals, account totals, and local bookkeeping policies derive from the same confirmed entries. Local agents answer bounded spending queries and propose ledger operations. They do not authenticate to a bank, verify a transfer, or execute payments.

## Android lifecycle

Foreground and resume scans work alongside WorkManager background jobs. Android photo permissions and OEM battery restrictions control what the app can read and when it can run. The application has no Internet permission. Downloading source or an APK uses the downloader's network access, separately from app processing.

Model and font locks pin shipped assets. [Candidate provenance and verification](https://github.com/markpat04/Tess/tree/v1.1.0-rc.1/docs/evidence) records packaged checks and emulator results. See [privacy](../PRIVACY.md), [security](../SECURITY.md), and [device limitations](compatibility.md) for the boundaries of these controls.
