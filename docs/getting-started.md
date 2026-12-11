# Install and use TESS

The current download is a release candidate for Samsung Galaxy S22 with Android 12 or newer. Read the [compatibility status](compatibility.md) first.

## Install the signed candidate

1. Open the [1.1.0-rc.1 release](https://github.com/markpat04/Tess/releases/tag/v1.1.0-rc.1) on your phone.
2. Download `TESS-1.1.0-S22.apk` from the release assets.
3. Open the APK with your browser or Samsung My Files.
4. If Android asks, allow installation from that specific app and select **Install**.
5. Open **TESS**.

The AAB is for store distribution and does not install like an APK. The APK bundles the OCR model and fonts. You do not need an API key, OCR server, or computer after installation.

If Samsung Auto Blocker prevents installation, review its message and your Security and privacy settings. Restore your preferred protection settings after installation. Device menus vary with One UI. You can also use the [candidate USB installer instructions](https://github.com/markpat04/Tess/blob/v1.1.0-rc.1/android-app/INSTALL.md).

## Record your first slip

1. Tap **Allow Gallery** on the empty Home screen.
2. Grant photo access. Android may offer selected-photo access instead of access to all photos.
3. Select the album where MAKE saves slips, then tap **Save and scan**.
4. Tap **Review slips** and open the extracted transaction.
5. Check the amount, date, recipient, fee, category, and account assignment against the original image.
6. Select **Confirm and save**.
7. Open **Home**, **Flow**, and **Graph** to see the confirmed amount.

The initial album scan covers images added during the preceding 30 days. Future scans follow new images in the selected album. Android and Samsung may delay background work; opening the app resumes scanning.

Use **Choose a slip** for a single image. Review unclear fields before confirmation. Set your own account ending before enabling the optional automatic confirmation for complete matching slips.

## Preserve your records

Export a password-protected backup from Settings before uninstalling or moving phones. Keep the password in a safe place. The portable backup includes ledger records and settings; keep original slip photos separately for image recovery.

Uninstalling removes app-private records, device keys, and bundled model files. Gallery originals, exported backups, and downloaded APKs remain until you remove them. Updating the same package with the same signing key preserves app data.

## Check the download

The release includes `SHA256SUMS.txt`. Compare the APK hash with its entry:

```powershell
Get-FileHash .\TESS-1.1.0-S22.apk -Algorithm SHA256
```

```sh
sha256sum TESS-1.1.0-S22.apk
```

Checksums detect a changed download. Review the [recorded package certificate and model validation](https://github.com/markpat04/Tess/blob/v1.1.0-rc.1/docs/evidence/apk-validation.json) when checking the publisher's artifact. Read [security boundaries](../SECURITY.md) and [privacy controls](../PRIVACY.md).
