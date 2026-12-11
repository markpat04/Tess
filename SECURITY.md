# Security policy

## Reporting

Report vulnerabilities privately through [GitHub private vulnerability reporting](https://github.com/markpat04/Tess/security/advisories/new) if the repository has enabled it. If that page is unavailable, open a public issue asking for a private contact channel without including the exploit, financial data or credentials. Do not upload real slips or unredacted device logs.

Include the affected app version, Android/One UI version, expected behavior, reproduction steps using synthetic data, and impact. This volunteer project does not promise a response deadline or a security audit.

## Security boundaries

The app performs OCR locally, has no application INTERNET permission, and stores ledger data and supported image evidence encrypted with Android Keystore-backed AES-GCM. Portable backups use password-based key derivation and authenticated encryption. These controls do not protect data displayed on an unlocked phone or a fully compromised operating system. Losing an unexported device key or uninstalling the app can make local encrypted data unrecoverable.

OCR extracts text from images and does not authenticate a bank transfer. A convincing image or QR code does not prove payment. Unclear extraction must remain reviewable. Local agent policies govern bookkeeping inside the app and do not authorize payments or connect to a bank.

Signing keys stay outside Git and are required to distribute compatible future updates. CI must not receive production signing credentials from untrusted pull requests. Distributors should verify the artifact checksum, signing certificate, model lock and native-library packaging before publishing a release.

Physical Samsung S22 permission behavior, OCR performance, background restrictions and installation flows need explicit device testing. Emulator results alone do not establish these properties.
