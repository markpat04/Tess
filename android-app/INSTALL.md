# Install TESS on Samsung S22

## Direct APK installation

1. [Download TESS-1.1.0-S22.apk](https://github.com/markpat04/Tess/releases/download/v1.1.0-rc.1/TESS-1.1.0-S22.apk) to the phone, or scan the [permanent download QR](../docs/evidence/install-qr.png). No shared Wi-Fi or running computer is needed.
2. Open the APK in Samsung My Files or the browser's Downloads.
3. If Android asks, allow installation from the specific app used to open the APK, then choose Install.
4. If Samsung Auto Blocker blocks this installation, follow the phone's Security and privacy settings to allow your own APK installation, then restore the preferred protection setting afterwards. Menu names vary across One UI versions. [Samsung Auto Blocker guidance](https://www.samsung.com/us/support/answer/ANS10003636/)
5. If Android developer verification prevents a direct install, use Android's available installation flow or the USB method below. ADB installation is supported for personal development. [Android developer verification FAQ](https://developer.android.com/developer-verification/guides/faq)

## Free USB installation from this computer

1. On S22, open Settings → About phone → Software information. Tap Build number seven times to enable Developer options.
2. In Developer options, enable USB debugging. Connect the phone with a data-capable USB cable and accept the computer authorization on the phone.
3. Run the prepared installer from the workspace:

```powershell
./android-app/install-s22.ps1
```

The installer checks for a physical Galaxy S22 (SM-S901 model family), installs the signed arm64 release and opens TESS. If Samsung blocks USB commands, review its Auto Blocker setting on the phone.

## First launch

1. Open **TESS** and tap **Allow Gallery** on the empty Home screen (also available in **Settings**).
2. Grant full photo access, or selected-photo access if preferred. Select the MAKE album and tap **Save and scan**.
3. Tap **Review slips** on Home, or open **Transactions** in Settings. Review and confirm the first slip. Amounts are shown in THB, retaining satang.
4. In **Settings**, add your own account's last four digits. Enable **Automatically confirm complete slips matching my accounts** if desired. Unclear slips continue to appear in the review inbox.
5. Use **Home**, **Flow** and **Graph** to explore the recorded amounts. AI questions and agent rules run locally.

OpenThai 2.0 and the original reference fonts are already in the APK. The app processes images using the phone CPU and stores encrypted data on the phone. Use Settings to make an encrypted ledger backup before uninstalling or changing phones. Keep original photos separately for image recovery.

The final package is `th.family.slipledger`, separate from earlier pilot builds. Earlier pilot apps keep their own data. Updating this final package with the same release signing key preserves its ledger.
