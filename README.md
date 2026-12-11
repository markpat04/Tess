<p align="center"><img src="docs/media/phoenix.svg" width="88" alt="TESS Blue Phoenix"></p>
<h1 align="center">TESS</h1>
<p align="center"><strong>Your slips. Your spending. On your phone.</strong></p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-Apache--2.0-blue?style=flat-square" alt="Apache 2.0 license"></a>
  <a href="https://github.com/markpat04/Tess/releases"><img src="https://img.shields.io/github/v/release/markpat04/Tess?include_prereleases&amp;style=flat-square" alt="Latest release, including candidates"></a>
  <a href="https://github.com/markpat04/Tess/actions/workflows/community.yml"><img src="https://github.com/markpat04/Tess/actions/workflows/community.yml/badge.svg?branch=main" alt="Community documentation checks"></a>
  <a href="https://github.com/markpat04/Tess/discussions"><img src="https://img.shields.io/badge/community-Discussions-8fa4ff?style=flat-square&amp;logo=github" alt="GitHub Discussions"></a>
</p>

<p align="center">
  <a href="https://github.com/markpat04/Tess/releases/download/v1.1.0-rc.1/TESS-1.1.0-S22.apk"><strong>Download for Android</strong></a> ·
  <a href="https://github.com/markpat04/Tess/releases">Releases</a> ·
  <a href="docs/development.md">Build from source</a> ·
  <a href="README.th.md">ภาษาไทย</a>
</p>

TESS is a free, open-source Android expense tracker. Read MAKE by KBank slips from a gallery album, review the extracted details, and explore your spending through connected charts. OpenThai 2.0 OCR runs on your phone's CPU with the model bundled in the APK.

No account or API key is required. The current app has no Internet permission, advertising SDK, analytics service, or developer-operated backend. The interface is English. The Blue Phoenix is TESS's mascot.

**Release status:** [1.1.0-rc.1](https://github.com/markpat04/Tess/releases/tag/v1.1.0-rc.1) is an installation candidate for Samsung Galaxy S22, Android 12 or newer. Emulator verification is complete for the documented cases. Physical S22 acceptance, exact website parity, and Play Store review remain open. See [compatibility and evidence](docs/compatibility.md).

## See TESS in action

These are screenshots of the running native Compose app with synthetic data. Click a preview to inspect it.

| Home | Flow | Graph | Cards and rules |
| --- | --- | --- | --- |
| [<img src="docs/media/home-mist.png" width="190" alt="Home spending wheel and category totals in Mist">](docs/media/home-mist.png) | [<img src="docs/media/flow-peri.png" width="190" alt="Flow connecting payers, accounts, categories, and shops">](docs/media/flow-peri.png) | [<img src="docs/media/graph-graphite.png" width="190" alt="Interactive spending graph in Graphite">](docs/media/graph-graphite.png) | [<img src="docs/media/settings-midnight.png" width="190" alt="Cards and local agent rules in Midnight">](docs/media/settings-midnight.png) |

[Watch the actual app interaction recording](docs/media/native-motion.mp4) · [View verification evidence](https://github.com/markpat04/Tess/tree/v1.1.0-rc.1/docs/evidence)

## What you can do

| Feature | Behavior |
| --- | --- |
| Gallery OCR | Choose an album or a single image. Extract MAKE transfer fields locally and review uncertain results. |
| One ledger | Confirmed transactions drive Home, Flow, Graph, category goals, and account totals. |
| Review and corrections | Check amounts, dates, recipients, fees, categories, and account assignments. Edit or delete records. |
| Duplicate detection | Detect repeat images and matching transfer details before adding another expense. |
| Cards and budgets | Set account limits, monthly caps, and goals for Food, Home, Fashion, and Other. |
| Local agents | Ask spending questions and apply bookkeeping policies with approval controls. Agents never make bank payments. |
| Private storage | Keep the ledger and supported slip evidence encrypted on the phone. Export a password-protected ledger backup. |
| Personalization | Use the original reference typefaces and fourteen themes, including light and dark backgrounds. |

## Get started

1. [Download the signed APK](https://github.com/markpat04/Tess/releases/download/v1.1.0-rc.1/TESS-1.1.0-S22.apk) and open it on your phone.
2. Allow installation from the browser or My Files app when Android asks.
3. Open **TESS**, tap **Allow Gallery**, and choose your MAKE album.
4. Tap **Review slips**, check the first extraction, and confirm it.
5. Open **Home**, **Flow**, or **Graph** to see your recorded spending.

The APK includes OCR weights and fonts. Installation does not require Play Store access or a running computer. Read the [installation and backup guide](docs/getting-started.md) before moving phones or uninstalling.

## Built for local processing

```text
Selected gallery images
  -> OpenThai 2.0 + ONNX Runtime CPU
  -> MAKE parser, quality checks, and duplicate detection
  -> Review and confirmation
  -> Encrypted local ledger
     -> Home / Flow / Graph / budgets / account limits
     -> Local spending queries and bookkeeping rules
```

Kotlin and Jetpack Compose provide the native interface. Android Keystore and AES-GCM protect local records. WorkManager and foreground scans follow Android's scheduling and permission rules. See [architecture](docs/architecture.md), [privacy](PRIVACY.md), and [security](SECURITY.md).

## Build and contribute

Start with the [development guide](docs/development.md). The current APK's complete source is tagged [`v1.1.0-rc.1`](https://github.com/markpat04/Tess/tree/v1.1.0-rc.1). The native reference port is under review in [PR #6](https://github.com/markpat04/Tess/pull/6); `main` retains the earlier Android baseline until that work is accepted.

Contributions are welcome: synthetic OCR fixtures, reproducible bug reports, Samsung device verification, accessibility fixes, documentation, and code. Use [Discussions](https://github.com/markpat04/Tess/discussions) for questions and ideas, or [open an issue](https://github.com/markpat04/Tess/issues/new/choose) for a reproducible problem.

- [Contributing](CONTRIBUTING.md) · [Code of conduct](CODE_OF_CONDUCT.md) · [Support](SUPPORT.md)
- [Roadmap](ROADMAP.md) · [Release history](CHANGELOG.md) · [Maintainers and decisions](GOVERNANCE.md)
- [Report a vulnerability privately](https://github.com/markpat04/Tess/security/advisories/new)

## License

TESS's original project code is available under [Apache-2.0](LICENSE). You can use, study, modify, and redistribute it under that license. Bundled models, fonts, and libraries retain their own licenses and notices. See [NOTICE](NOTICE) and the [third-party license index](docs/licenses.md).

MAKE by KBank identifies the supported slip format. TESS is an independent project and is not affiliated with or endorsed by KBank. OCR reads an image; it does not authenticate a bank transfer.
