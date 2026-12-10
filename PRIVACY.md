# TESS privacy notice

TESS reads images you choose, including images in gallery albums you explicitly select, to extract MAKE by KBank transaction details. It can also accept an image through Android's picker or share flow. Android controls full or selected-photo access, and access can be revoked in system settings.

## Data on your phone

The app stores transaction amounts, dates, parties, masked account endings, categories, account metadata, rules and selected settings. Supported slip images are retained as encrypted evidence. The ledger and evidence are stored in the application's private storage with Android Keystore-backed encryption. Image fingerprints and scan metadata help avoid duplicate imports. Gallery originals remain in your gallery.

OCR model weights and fonts are bundled. The app has no application INTERNET permission, analytics service, advertising SDK, remote OCR endpoint or developer-operated data server. GitHub and download services used to obtain source code or an APK have their own policies; that installation activity is separate from app processing.

## Your controls

You can review, edit or delete transactions and change the albums the app scans. Background scanning is subject to Android and Samsung battery restrictions. You can export a password-protected backup of ledger data and settings to a destination you choose. Original image evidence is not included in this portable backup, so keep original slips separately when changing phones. Anyone who receives a backup and its password can read its contents.

Uninstalling TESS removes its app-private records and bundled model from the phone. Gallery photos, APK downloads and exported backup files remain until you delete them separately. Updates using the same package and signing key preserve app data.

## Public project

This project is open source. Public issues, pull requests and screenshots can be read by others. Please use synthetic examples and never post an original bank slip, backup, full account number or signing credential. Reports should describe the problem with the minimum personal information needed.

This notice describes the repository's local-processing design. It is not a claim that the app or every device configuration has undergone an independent privacy or security audit.
